package tech.zhenbei.unilibs.iam.org.domain.resp

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 组织节点（树形列表项；console 按 parentUuid 自行组树）。
 *
 * @param uuid       对外标识
 * @param name       节点名
 * @param parentUuid 父节点 uuid；根为 null
 * @param sortOrder  同级排序
 * @param active     停用节点保留在树中（inactive），供历史数据展示
 * @param memberCount 直接挂载成员数（不含子节点）
 */
@JvmSuppressWildcards
class OrgResp @JsonCreator @ConstructorProperties(
    "uuid",
    "name",
    "parentUuid",
    "sortOrder",
    "active",
    "memberCount"
) constructor(
    uuid: String?,
    name: String?,
    parentUuid: String?,
    sortOrder: Int?,
    active: Boolean,
    memberCount: Long
) {
    val uuid: String? = uuid
    val name: String? = name
    val parentUuid: String? = parentUuid
    val sortOrder: Int? = sortOrder
    val active: Boolean = active
    val memberCount: Long = memberCount

    fun uuid(): String? = uuid
    fun name(): String? = name
    fun parentUuid(): String? = parentUuid
    fun sortOrder(): Int? = sortOrder
    fun active(): Boolean = active
    fun memberCount(): Long = memberCount

    override fun equals(other: Any?): Boolean = other is OrgResp &&
            uuid == other.uuid && name == other.name && parentUuid == other.parentUuid && sortOrder == other.sortOrder && active == other.active && memberCount == other.memberCount

    override fun hashCode(): Int = arrayOf<Any?>(
        uuid,
        name,
        parentUuid,
        sortOrder,
        active,
        memberCount
    ).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "OrgResp[uuid=$uuid, name=$name, parentUuid=$parentUuid, sortOrder=$sortOrder, active=$active, memberCount=$memberCount]"
}
