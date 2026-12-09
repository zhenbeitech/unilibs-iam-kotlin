package tech.zhenbei.unilibs.iam.org.domain.req

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 创建组织节点（部门/团队）。
 *
 * @param enterpriseId 企业 id（controller 以会话身份回填，不信任客户端）
 * @param name         节点名（企业内唯一）
 * @param parentUuid   父节点 uuid；空 = 根节点
 * @param sortOrder    同级排序（小在前；空 = 0）
 */
@JvmSuppressWildcards
class OrgCreateReq @JsonCreator @ConstructorProperties("enterpriseId", "name", "parentUuid", "sortOrder") constructor(
    enterpriseId: Long?,
    name: String?,
    parentUuid: String?,
    sortOrder: Int?
) {
    val enterpriseId: Long? = enterpriseId
    val name: String? = name
    val parentUuid: String? = parentUuid
    val sortOrder: Int? = sortOrder

    fun enterpriseId(): Long? = enterpriseId
    fun name(): String? = name
    fun parentUuid(): String? = parentUuid
    fun sortOrder(): Int? = sortOrder

    override fun equals(other: Any?): Boolean = other is OrgCreateReq &&
            enterpriseId == other.enterpriseId && name == other.name && parentUuid == other.parentUuid && sortOrder == other.sortOrder

    override fun hashCode(): Int = arrayOf<Any?>(enterpriseId, name, parentUuid, sortOrder).fold(0) { hash, value ->
        31 * hash + (value?.hashCode() ?: 0)
    }

    override fun toString(): String =
        "OrgCreateReq[enterpriseId=$enterpriseId, name=$name, parentUuid=$parentUuid, sortOrder=$sortOrder]"
}
