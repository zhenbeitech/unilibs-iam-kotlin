package tech.zhenbei.unilibs.iam.org.domain.req

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 整体替换组织节点的成员（员工）集合——与 {@code RoleService#assignRoles} 的
 * 「整体替换」语义一致。identityUuids 中不在该企业的员工会被拒绝（拒绝）。
 *
 * @param enterpriseId 企业 id（controller 以会话身份回填）
 * @param orgUuid      目标节点 uuid
 * @param identityUuids   替换后的成员 uuid 全集（可空数组 = 清空成员）
 */
@JvmSuppressWildcards
class OrgAssignMembersReq @JsonCreator @ConstructorProperties("enterpriseId", "orgUuid", "identityUuids") constructor(
    enterpriseId: Long?,
    orgUuid: String?,
    identityUuids: List<String>?
) {
    val enterpriseId: Long? = enterpriseId
    val orgUuid: String? = orgUuid
    val identityUuids: List<String>? = identityUuids

    fun enterpriseId(): Long? = enterpriseId
    fun orgUuid(): String? = orgUuid
    fun identityUuids(): List<String>? = identityUuids

    override fun equals(other: Any?): Boolean = other is OrgAssignMembersReq &&
            enterpriseId == other.enterpriseId && orgUuid == other.orgUuid && identityUuids == other.identityUuids

    override fun hashCode(): Int = arrayOf<Any?>(enterpriseId, orgUuid, identityUuids).fold(0) { hash, value ->
        31 * hash + (value?.hashCode() ?: 0)
    }

    override fun toString(): String =
        "OrgAssignMembersReq[enterpriseId=$enterpriseId, orgUuid=$orgUuid, identityUuids=$identityUuids]"
}
