package tech.zhenbei.unilibs.iam.local.org.service.impl

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.Mockito.lenient
import org.mockito.Mockito.mock
import tech.zhenbei.unilibs.iam.authz.DataScope
import tech.zhenbei.unilibs.iam.local.org.domain.entity.OrgEntity
import tech.zhenbei.unilibs.iam.local.org.domain.entity.OrgMemberRelation
import tech.zhenbei.unilibs.iam.local.org.repository.OrgRepository
import java.util.List

/**
 * 组织树驱动数据范围解析：DEPT 同节点、DEPT_AND_SUB 子树、SELF 仅本人。
 * 组织形态：7(销售) ─ 8(销售一部, viewer) ─ 9(销售二队)
 * └ 10(售后) —— 8 的子树含 9；10 与 8 同级但不在 8 的子树。
 */
class DefaultDataScopeSubjectResolverTest {

    companion object {
        private fun org(id: Long, parentId: Long?): OrgEntity {
            val entity = OrgEntity()
            entity.id = id
            entity.uuid = "org-$id"
            entity.parentId = parentId
            return entity
        }

        private fun rel(orgId: Long, staffId: String): OrgMemberRelation {
            return rel(orgId, staffId, true)
        }

        private fun rel(orgId: Long, staffId: String, active: Boolean): OrgMemberRelation {
            val entity = OrgMemberRelation()
            entity.orgId = orgId
            entity.identityId = staffId
            entity.active = active
            return entity
        }
    }

    lateinit var orgRepository: OrgRepository

    lateinit var resolver: DefaultDataScopeSubjectResolver

    @BeforeEach
    fun setUp() {
        orgRepository = mock(OrgRepository::class.java)
        resolver = DefaultDataScopeSubjectResolver(orgRepository)

        val sales = org(7L, null)
        val team1 = org(8L, 7L)
        val squad2 = org(9L, 8L)
        val afterSales = org(10L, 7L)
        lenient().`when`(orgRepository.listByEnterpriseId(70L))
            .thenReturn(List.of(sales, team1, squad2, afterSales))
        // 组织成员：viewer=uuid-staff-101@8，同事 102@8，下属 103@9，兄弟部门 104@10，老板 105@7
        lenient().`when`(orgRepository.listRelationsByEnterpriseId(70L)).thenReturn(
            List.of(
                rel(8L, "uuid-staff-101"), rel(8L, "uuid-staff-102"), rel(9L, "uuid-staff-103"),
                rel(10L, "uuid-staff-104"), rel(7L, "uuid-staff-105"),
                rel(8L, "uuid-staff-999", false)
            )
        )
    }

    @Test
    fun custom_union_preserves_self_and_only_explicit_nodes() {
        val grants = listOf(
            tech.zhenbei.unilibs.iam.authz.DataScopeGrant(DataScope.SELF),
            tech.zhenbei.unilibs.iam.authz.DataScopeGrant(DataScope.CUSTOM, setOf("org-10"), false)
        )
        assertThat(resolver.visibleSubjectsForGrants(70L, "uuid-staff-101", grants))
            .containsExactlyInAnyOrder("uuid-staff-101", "uuid-staff-104")
    }

    @Test
    fun custom_without_nodes_cannot_be_approximated_as_a_department() {
        org.assertj.core.api.Assertions.assertThatThrownBy {
            resolver.visibleSubjectUuids(
                70L,
                "uuid-staff-101",
                DataScope.CUSTOM
            )
        }
            .isInstanceOf(tech.zhenbei.unilibs.iam.capability.CapabilityNotSupportedException::class.java)
        assertThat(resolver.visibleSubjectsForGrants(70L, "uuid-staff-101", emptyList())).isEmpty()
    }

    @Test
    fun custom_rejects_a_node_not_in_the_tenant() {
        org.assertj.core.api.Assertions.assertThatThrownBy {
            resolver.visibleSubjectsForGrants(
                70L, "uuid-staff-101", listOf(
                    tech.zhenbei.unilibs.iam.authz.DataScopeGrant(DataScope.CUSTOM, setOf("foreign"), true)
                )
            )
        }
            .isInstanceOf(tech.zhenbei.unilibs.iam.authz.PermissionSourceUnavailable::class.java)
    }

    @Test
    fun all_returns_null_meaning_unfiltered() {
        assertThat(resolver.visibleSubjectUuids(70L, "uuid-staff-101", DataScope.ALL)).isNull()
    }

    @Test
    fun self_returns_only_viewer() {
        assertThat(
            resolver.visibleSubjectUuids(
                70L,
                "uuid-staff-101",
                DataScope.SELF
            )
        ).containsExactly("uuid-staff-101")
    }

    @Test
    fun dept_returns_staff_sharing_any_node_excluding_inactive() {
        assertThat(resolver.visibleSubjectUuids(70L, "uuid-staff-101", DataScope.DEPT))
            .containsExactlyInAnyOrder("uuid-staff-101", "uuid-staff-102")
    }

    @Test
    fun dept_and_sub_includes_descendants_but_not_siblings() {
        assertThat(resolver.visibleSubjectUuids(70L, "uuid-staff-101", DataScope.DEPT_AND_SUB))
            .containsExactlyInAnyOrder("uuid-staff-101", "uuid-staff-102", "uuid-staff-103")
            .doesNotContain("uuid-staff-104", "uuid-staff-105")
    }

    @Test
    fun viewer_attached_only_to_root_sees_root_peer_under_dept_scope() {
        assertThat(resolver.visibleSubjectUuids(70L, "uuid-staff-105", DataScope.DEPT))
            .containsExactly("uuid-staff-105")
    }

    @Test
    fun viewer_with_no_relations_is_empty_list() {
        Mockito.`when`(orgRepository.listRelationsByEnterpriseId(70L)).thenReturn(List.of())
        assertThat(resolver.visibleSubjectUuids(70L, "uuid-staff-101", DataScope.DEPT_AND_SUB)).isEmpty()
    }
}
