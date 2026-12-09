package tech.zhenbei.unilibs.iam.tck

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.iam.org.OrgDirectory
import tech.zhenbei.unilibs.iam.org.OrgMemberRecord
import tech.zhenbei.unilibs.iam.org.OrgUnitDraft
import tech.zhenbei.unilibs.iam.org.OrgUnitPatch
import tech.zhenbei.unilibs.iam.org.OrgUnitRecord
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import tech.zhenbei.unilibs.iam.ref.TenantRef
import java.util.UUID

/**
 * [OrgDirectory] 契约测试基类（TCK）——
 * 建档/列表往返、补丁更新不碰未指定字段、assignMembers 整体替换语义、非叶删除拒绝。
 *
 * 执行位：local 引擎在 starter 内进程内实例化跑；外部 IAM 模式经适配器对真实服务端跑
 * （服务级）。
 *
 * 2026-10-28 自 Java 逐字转写 Kotlin：abstract 方法形态不变，Java/Kotlin 宿主子类
 * 的覆写语法与可见性（protected）保持一致。
 */
abstract class OrgDirectoryContract {

    protected abstract fun directory(): OrgDirectory

    protected abstract fun tenant(): TenantRef

    /**
     * 已建档的主体 A（成员挂载用，须真实存在）。
     */
    protected abstract fun existingSubjectA(): SubjectRef

    /**
     * 已建档的主体 B（成员挂载用，须真实存在且异于 A）。
     */
    protected abstract fun existingSubjectB(): SubjectRef

    @Test
    fun createThenListRoundTrip() {
        val created: OrgUnitRecord = directory().createOrg(tenant(), OrgUnitDraft("TCK 根-${suffix()}", null, null))

        assertThat(directory().listOrgs(tenant()))
            .`as`("创建后的节点必须出现在租户组织列表中且字段保真")
            .anySatisfy { r ->
                assertThat(r.org().uuid()).`as`("列表项 uuid 必须等于创建返回").isEqualTo(created.org().uuid())
                assertThat(r.name()).`as`("列表项名称必须等于创建返回").isEqualTo(created.name())
                assertThat(r.parentUuid()).`as`("根节点 parentUuid 必须为 null").isNull()
            }
    }

    @Test
    fun updateAppliesPatchWithoutTouchingOtherFields() {
        val parent: OrgUnitRecord = directory().createOrg(tenant(), OrgUnitDraft("TCK 父-${suffix()}", null, null))
        val child: OrgUnitRecord = directory().createOrg(
            tenant(),
            OrgUnitDraft("TCK 子-${suffix()}", parent.org().uuid(), null)
        )

        val updated: OrgUnitRecord = directory().updateOrg(
            tenant(), child.org(),
            OrgUnitPatch("TCK 子-改名", null, null, null)
        )

        assertThat(updated.name()).`as`("patch 指定的 name 必须生效").isEqualTo("TCK 子-改名")
        assertThat(updated.parentUuid())
            .`as`("patch 未指定的 parentUuid 必须保持不变（null = 不修改）")
            .isEqualTo(parent.org().uuid())
    }

    @Test
    fun assignMembersReplacesWholeSet() {
        val node: OrgUnitRecord = directory().createOrg(tenant(), OrgUnitDraft("TCK 成员-${suffix()}", null, null))

        directory().assignMembers(tenant(), node.org(), listOf(existingSubjectA()))
        assertThat(directory().members(tenant(), node.org()))
            .`as`("挂载后 members 必须含主体 A")
            .anySatisfy { m -> assertThat(m.subject()).isEqualTo(existingSubjectA()) }

        val after: List<OrgMemberRecord> =
            directory().assignMembers(tenant(), node.org(), listOf(existingSubjectB()))
        assertThat(after)
                .`as`("assignMembers 是整体替换语义：返回结果不得残留旧成员 A")
            .noneMatch { m -> m.subject() == existingSubjectA() }
        assertThat(after)
            .`as`("整体替换后仅剩主体 B")
            .anySatisfy { m -> assertThat(m.subject()).isEqualTo(existingSubjectB()) }
        assertThat(directory().members(tenant(), node.org()))
            .`as`("替换后的读面必须与 assignMembers 返回一致")
            .noneMatch { m -> m.subject() == existingSubjectA() }
    }

    @Test
    fun deleteRequiresLeafNode() {
        val parent: OrgUnitRecord = directory().createOrg(tenant(), OrgUnitDraft("TCK 删父-${suffix()}", null, null))
        val child: OrgUnitRecord = directory().createOrg(
            tenant(),
            OrgUnitDraft("TCK 删子-${suffix()}", parent.org().uuid(), null)
        )

        assertThatThrownBy { directory().deleteOrg(tenant(), parent.org()) }
            .`as`("非叶子节点必须拒绝删除——不得静默级联删除")
            .isInstanceOf(RuntimeException::class.java)

        directory().deleteOrg(tenant(), child.org())
        directory().deleteOrg(tenant(), parent.org())
        assertThat(directory().listOrgs(tenant()))
            .`as`("删除后的节点必须从列表消失（父子均叶子后可删）")
            .noneMatch { r -> r.org().uuid() == parent.org().uuid() }
    }

    companion object {
        private fun suffix(): String = UUID.randomUUID().toString().substring(0, 8)
    }
}
