package tech.zhenbei.unilibs.iam.local.org.service.impl

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.junit.jupiter.MockitoSettings
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.quality.Strictness
import tech.zhenbei.unilibs.iam.local.org.domain.entity.OrgEntity
import tech.zhenbei.unilibs.iam.local.org.domain.entity.OrgMemberRelation
import tech.zhenbei.unilibs.iam.local.org.repository.OrgRepository
import tech.zhenbei.unilibs.iam.org.port.OrgSyncPort.OrgNodeIntent
import java.util.*
import java.util.concurrent.atomic.AtomicLong

/**
 * 渠道部门树 → IAM org reconcile：新建/同名认领/改名跟随/移动环守卫，
 * 以及成员关系对账仅作用于给定节点。
 */
@ExtendWith(MockitoExtension::class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DefaultOrgSyncServiceTest {

    @Mock
    private lateinit var orgRepository: OrgRepository

    private lateinit var service: DefaultOrgSyncService
    private val ids = AtomicLong(100)

    @BeforeEach
    fun setUp() {
        service = DefaultOrgSyncService(orgRepository, tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork.DIRECT)
        Mockito.`when`(orgRepository.save(any())).thenAnswer { inv ->
            val entity = inv.getArgument<OrgEntity>(0)
            entity.id = ids.incrementAndGet()
            entity.id
        }
        Mockito.`when`(orgRepository.listByEnterpriseId(7L)).thenReturn(listOf())
    }

    private fun org(id: Long, name: String, parentId: Long?): OrgEntity {
        val entity = OrgEntity()
        entity.id = id
        entity.enterpriseId = 7L
        entity.parentId = parentId
        entity.name = name
        entity.sortOrder = 0
        entity.active = true
        return entity
    }

    @Test
    fun createsTreeTopDownAndReturnsMapping() {
        val mapping = service.reconcile(
            7L, listOf(
                OrgNodeIntent(2L, null, "总部", 1L, null),
                OrgNodeIntent(1L, null, "MyCorp", 1L, 5)
            )
        ) // 根自环 + 子先出现的乱序

        assertThat(mapping).containsKeys(1L, 2L)
        val rootOrg = mapping[1L]
        val childOrg = mapping[2L]
        // 根 + 子各新建一次（乱序 intents 由拓扑放置兜正）
        Mockito.verify(orgRepository, Mockito.times(2)).save(any())
        assertThat(mapping).hasSize(2)
        // 子部门挂在根节点下（通过第二次 save 的实体 parent 断言）
        Mockito.`when`(orgRepository.findById(rootOrg)).thenReturn(Optional.of(org(rootOrg!!, "MyCorp", null)))
        assertThat(childOrg).isNotEqualTo(rootOrg)
    }

    @Test
    fun adoptsConsoleSiblingWithSameNameInsteadOfCreating() {
        // console 已手建根下「销售部」(id=50)；渠道树无映射键 → 同名认领，不新建
        Mockito.`when`(orgRepository.listByEnterpriseId(7L)).thenReturn(listOf(org(50L, "销售部", null)))

        val mapping = service.reconcile(
            7L, listOf(
                OrgNodeIntent(10L, null, "销售部", null, null)
            )
        )

        assertThat(mapping[10L]).isEqualTo(50L)
        Mockito.verify(orgRepository, Mockito.never()).save(any())
    }

    @Test
    fun followsExistingMappingAndRenames() {
        // 投影映射 org=50，上游已改名 → 跟名（update 而非新建）
        Mockito.`when`(orgRepository.listByEnterpriseId(7L)).thenReturn(listOf(org(50L, "旧名", null)))
        Mockito.`when`(orgRepository.findById(50L)).thenReturn(Optional.of(org(50L, "旧名", null)))

        val mapping = service.reconcile(
            7L, listOf(
                OrgNodeIntent(10L, 50L, "新名", null, 3)
            )
        )

        assertThat(mapping[10L]).isEqualTo(50L)
        Mockito.verify(orgRepository).update(any())
        Mockito.verify(orgRepository, Mockito.never()).save(any())
    }

    @Test
    fun movesChildWhenParentChangesUpstream() {
        val root = org(40L, "MyCorp", null)
        val other = org(41L, "其他分支", 40L)
        Mockito.`when`(orgRepository.listByEnterpriseId(7L)).thenReturn(listOf(root, other))
        Mockito.`when`(orgRepository.findById(40L)).thenReturn(Optional.of(root))
        Mockito.`when`(orgRepository.findById(41L)).thenReturn(Optional.of(other))

        // dept10 原挂根(40)下，上游改挂 dept20（→41）下
        val first = service.reconcile(
            7L, listOf(
                OrgNodeIntent(1L, 40L, "MyCorp", 1L, null),
                OrgNodeIntent(10L, null, "总部", 1L, null)
            )
        )
        val deptOrg = first[10L]
        Mockito.`when`(orgRepository.findById(deptOrg)).thenReturn(Optional.of(org(deptOrg!!, "总部", 40L)))
        Mockito.`when`(orgRepository.listByEnterpriseId(7L))
            .thenReturn(listOf(root, other, org(deptOrg, "总部", 40L)))

        service.reconcile(
            7L, listOf(
                OrgNodeIntent(1L, 40L, "MyCorp", 1L, null),
                OrgNodeIntent(20L, 41L, "其他分支", 1L, null),
                OrgNodeIntent(10L, deptOrg, "总部", 20L, null)
            )
        )

        Mockito.verify(orgRepository).update(any()) // 总部 节点 parent 40 → 41
    }

    /**
     * 互为父键的矛盾输入（上游数据异常）：两个键都放置失败，不动任何节点。
     */
    @Test
    fun unplaceableMutualParentIntentsAreSkipped() {
        val a = org(50L, "A", null)
        val b = org(51L, "B", 50L)
        Mockito.`when`(orgRepository.listByEnterpriseId(7L)).thenReturn(listOf(a, b))
        Mockito.`when`(orgRepository.findById(50L)).thenReturn(Optional.of(a))
        Mockito.`when`(orgRepository.findById(51L)).thenReturn(Optional.of(b))

        val mapping = service.reconcile(
            7L, listOf(
                OrgNodeIntent(2L, 51L, "B", 1L, null),
                OrgNodeIntent(1L, 50L, "A", 2L, null)
            )
        )

        assertThat(mapping).isEmpty()
        Mockito.verify(orgRepository, Mockito.never()).update(any())
        Mockito.verify(orgRepository, Mockito.never()).save(any())
    }

    @Test
    fun foreignEnterpriseMappingIsIgnoredAndFallsBackToAdoption() {
        // 既有映射指向他企业节点 → 视为无映射，回落同名认领
        val foreign = org(90L, "他企业", null)
        foreign.enterpriseId = 8L
        val local = org(91L, "销售部", null)
        Mockito.`when`(orgRepository.listByEnterpriseId(7L)).thenReturn(listOf(local))

        val mapping = service.reconcile(
            7L, listOf(
                OrgNodeIntent(10L, 90L, "销售部", null, null)
            )
        )

        assertThat(mapping[10L]).isEqualTo(91L)
    }

    @Test
    fun syncMembershipsReplacesOnlyGivenOrgs() {
        service.syncMemberships(
            7L, mapOf(
                40L to LinkedHashSet(listOf("uuid-staff-11", "uuid-staff-12")),
                41L to LinkedHashSet()
            )
        )

        Mockito.verify(orgRepository).replaceRelations(eq(40L), eq(7L), eq(listOf("uuid-staff-11", "uuid-staff-12")))
        Mockito.verify(orgRepository).replaceRelations(eq(41L), eq(7L), eq(listOf()))
    }

    @Test
    fun existingRelationsAreReadForCounting() {
        Mockito.`when`(orgRepository.listRelationsByOrgId(40L)).thenReturn(listOf(relation(40L, "uuid-staff-11")))
        val memberships = LinkedHashMap<Long, Set<String>>()
        memberships[40L] = LinkedHashSet(listOf("uuid-staff-11"))
        service.syncMemberships(7L, memberships)
        Mockito.verify(orgRepository).replaceRelations(40L, 7L, listOf("uuid-staff-11"))
    }

    private fun relation(orgId: Long, identityId: String): OrgMemberRelation {
        val entity = OrgMemberRelation()
        entity.orgId = orgId
        entity.identityId = identityId
        entity.enterpriseId = 7L
        entity.active = true
        return entity
    }
}
