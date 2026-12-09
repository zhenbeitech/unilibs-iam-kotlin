package tech.zhenbei.unilibs.iam.org

import com.fasterxml.jackson.annotation.JsonCreator
import tech.zhenbei.unilibs.iam.ref.OrgUnitRef
import tech.zhenbei.unilibs.iam.ref.TenantRef
import java.beans.ConstructorProperties

/**
 * 组织节点读面（L0；形状对齐门面存量 {@code OrgResp}）。
 *
 * @param org         节点引用（uuid + path 树形位置）
 * @param tenant      归属租户
 * @param name        节点名
 * @param parentUuid  父节点 uuid；根为 {@code null}
 * @param sortOrder   同级排序（小在前）
 * @param active      停用节点保留在树中（{@code false}）供历史数据展示
 * @param memberCount 直接挂载成员数（不含子节点递归）
 */
@JvmSuppressWildcards
class OrgUnitRecord @JsonCreator @ConstructorProperties(
    "org", "tenant", "name", "parentUuid", "sortOrder", "active", "memberCount"
) constructor(
    val org: OrgUnitRef,
    val tenant: TenantRef,
    val name: String,
    val parentUuid: String?,
    val sortOrder: Int?,
    val active: Boolean,
    val memberCount: Long
) {

    fun org(): OrgUnitRef = org
    fun tenant(): TenantRef = tenant
    fun name(): String = name
    fun parentUuid(): String? = parentUuid
    fun sortOrder(): Int? = sortOrder
    fun active(): Boolean = active
    fun memberCount(): Long = memberCount

    override fun equals(other: Any?): Boolean = other is OrgUnitRecord &&
            org == other.org && tenant == other.tenant && name == other.name && parentUuid == other.parentUuid &&
            sortOrder == other.sortOrder && active == other.active && memberCount == other.memberCount

    override fun hashCode(): Int = arrayOf<Any?>(org, tenant, name, parentUuid, sortOrder, active, memberCount)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "OrgUnitRecord[org=$org, tenant=$tenant, name=$name, parentUuid=$parentUuid, sortOrder=$sortOrder, active=$active, memberCount=$memberCount]"
}
