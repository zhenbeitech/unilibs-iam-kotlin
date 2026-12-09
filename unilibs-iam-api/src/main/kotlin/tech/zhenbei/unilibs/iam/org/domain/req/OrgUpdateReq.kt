package tech.zhenbei.unilibs.iam.org.domain.req

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 更新组织节点：改名 / 挂载点调整（移动子树）/ 排序 / 停启用。
 * 字段为 null 表示不修改；parentUuid 移动会做同企业 + 环检测（不能移到自己或自己的后代下）。
 *
 * @param enterpriseId 企业 id（controller 以会话身份回填）
 * @param orgUuid      目标节点 uuid
 * @param name         新名称；null 不修改
 * @param parentUuid   新父节点 uuid；null 不修改（移动到根传空串语义不做——树恒有根）
 * @param sortOrder    新排序；null 不修改
 */
@JvmSuppressWildcards
class OrgUpdateReq @JsonCreator @ConstructorProperties(
    "enterpriseId",
    "orgUuid",
    "name",
    "parentUuid",
    "sortOrder"
) constructor(
    enterpriseId: Long?,
    orgUuid: String?,
    name: String?,
    parentUuid: String?,
    sortOrder: Int?
) {
    val enterpriseId: Long? = enterpriseId
    val orgUuid: String? = orgUuid
    val name: String? = name
    val parentUuid: String? = parentUuid
    val sortOrder: Int? = sortOrder

    fun enterpriseId(): Long? = enterpriseId
    fun orgUuid(): String? = orgUuid
    fun name(): String? = name
    fun parentUuid(): String? = parentUuid
    fun sortOrder(): Int? = sortOrder

    override fun equals(other: Any?): Boolean = other is OrgUpdateReq &&
            enterpriseId == other.enterpriseId && orgUuid == other.orgUuid && name == other.name && parentUuid == other.parentUuid && sortOrder == other.sortOrder

    override fun hashCode(): Int = arrayOf<Any?>(
        enterpriseId,
        orgUuid,
        name,
        parentUuid,
        sortOrder
    ).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "OrgUpdateReq[enterpriseId=$enterpriseId, orgUuid=$orgUuid, name=$name, parentUuid=$parentUuid, sortOrder=$sortOrder]"
}
