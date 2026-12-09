package tech.zhenbei.unilibs.iam.org

import tech.zhenbei.unilibs.iam.ref.OrgUnitRef
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import tech.zhenbei.unilibs.iam.ref.TenantRef


/**
 * 组织目录（L0）——租户内组织树（部门/团队）。节点恒属于
 * 单一租户；成员关系挂节点上。存量 {@code OrgService} 的
 * {@code Long enterpriseId + String orgUuid} → {@code TenantRef + OrgUnitRef}。
 *
 * <p>非法请求（同名节点、跨租户父节点、环、非叶删除、未知主体 uuid 等）以业务异常
 * 拒绝（类型自定）；HTTP 状态映射属 L1 门面，不进本端口。
 */
@JvmSuppressWildcards
interface OrgDirectory {

    /**
     * 创建节点（父节点须同租户；租户内同名拒绝；{@code parentUuid} 为
     * {@code null} = 根节点）。
     */
    fun createOrg(tenant: TenantRef, draft: OrgUnitDraft): OrgUnitRecord

    /**
     * 租户全量节点（平铺，{@code parentUuid} 供调用方组树；含停用节点）。
     */
    fun listOrgs(tenant: TenantRef): List<OrgUnitRecord>

    /**
     * 补丁式更新：改名 / 挂载点调整（移动子树，须同租户 + 环检测——不能移到自己或
     * 自己的后代下）/ 排序 / 停启用；patch 中 {@code null} 字段不修改。
     */
    fun updateOrg(tenant: TenantRef, org: OrgUnitRef, patch: OrgUnitPatch): OrgUnitRecord

    /**
     * 删除节点：仅允许叶子（无子节点且无成员），否则拒绝——不得静默级联删除。
     */
    fun deleteOrg(tenant: TenantRef, org: OrgUnitRef)

    /**
     * <b>整体替换</b>节点成员集合（非增量追加）：主体须属于该租户，未知 uuid 拒绝；
     * 空集合 = 清空成员。返回替换后的成员快照。
     */
    fun assignMembers(tenant: TenantRef, org: OrgUnitRef, subjects: Collection<SubjectRef>): List<OrgMemberRecord>

    /**
     * 节点直接成员（展示快照；不含子节点的递归成员）。
     */
    fun members(tenant: TenantRef, org: OrgUnitRef): List<OrgMemberRecord>
}
