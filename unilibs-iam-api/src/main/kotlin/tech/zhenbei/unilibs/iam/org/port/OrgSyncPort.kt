package tech.zhenbei.unilibs.iam.org.port

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 渠道组织树承接端口：通讯录类同步（企微部门）把外部部门树 reconciles 进
 * IAM 组织树。IAM 不持久化任何渠道 id——外部键到节点的映射由渠道侧投影表
 * 持有（如 wecom_departments.org_id），本端口每次调用带既有映射、返回新映射。
 *
 * <p>节点语义：按外部键自上而下处理；既有节点跟名（改名/移动/排序跟随上游），
 * 无既有映射的键在目标父节点下按同名认领（console 手建的部门被渠道树收编），
 * 认领不到才新建。上游消失的键本端口不处理（节点保留，由调用方决定投影去留）。
 */
@JvmSuppressWildcards
interface OrgSyncPort {

    /**
     * 树 reconcile：intents 须可自上而下解析（父键先于子键出现或可拓扑排序）。
     *
     * @return 外部键 → iam_orgs 节点 id；单键失败（父键缺失/自环等）从结果缺席，
     * 其余键不受影响（同步逐条隔离语义）
     */
    fun reconcile(enterpriseId: Long, intents: List<OrgNodeIntent>): Map<Long, Long>

    /**
     * 成员关系全量对账：仅替换给定节点的成员集合（identity 维度），未出现在
     * memberships 里的节点不动。空集合 = 清空该节点成员。
     */
    fun syncMemberships(enterpriseId: Long, memberships: Map<Long, Set<String>>)


    /**
     * 单个外部节点的期望形状。
     *
     * @param externalKey       渠道侧部门 id（opaque，IAM 不落库）
     * @param existingOrgId     渠道投影已映射的节点 id；无映射传 null
     * @param name              部门名（非空）
     * @param parentExternalKey 父部门键；null = 根（自环键按根处理）
     * @param sortOrder         同级排序（null = 0）
     */
    @JvmSuppressWildcards
    data class OrgNodeIntent @JsonCreator @ConstructorProperties(
        "externalKey", "existingOrgId", "name", "parentExternalKey", "sortOrder"
    ) constructor(
        val externalKey: Long,
        val existingOrgId: Long?,
        val name: String,
        val parentExternalKey: Long?,
        val sortOrder: Int?
    ) {

        fun externalKey(): Long = externalKey
        fun existingOrgId(): Long? = existingOrgId
        fun name(): String = name
        fun parentExternalKey(): Long? = parentExternalKey
        fun sortOrder(): Int? = sortOrder
    }
}
