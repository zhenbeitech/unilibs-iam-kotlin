package tech.zhenbei.unilibs.iam.org

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 组织节点更新补丁（L0）——字段 {@code null} 表示不修改。
 *
 * @param name       新名称；{@code null} 不修改
 * @param parentUuid 新父节点 uuid；{@code null} 不修改（树恒有根，无「移出到根外」语义）
 * @param sortOrder  新排序；{@code null} 不修改
 * @param active     停启用；{@code null} 不修改（停用节点保留在树中供历史数据展示）
 */
@JvmSuppressWildcards
class OrgUnitPatch @JsonCreator @ConstructorProperties("name", "parentUuid", "sortOrder", "active") constructor(
    val name: String?,
    val parentUuid: String?,
    val sortOrder: Int?,
    val active: Boolean?
) {

    fun name(): String? = name
    fun parentUuid(): String? = parentUuid
    fun sortOrder(): Int? = sortOrder
    fun active(): Boolean? = active

    override fun equals(other: Any?): Boolean = other is OrgUnitPatch &&
            name == other.name && parentUuid == other.parentUuid && sortOrder == other.sortOrder &&
            active == other.active

    override fun hashCode(): Int = arrayOf<Any?>(name, parentUuid, sortOrder, active)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "OrgUnitPatch[name=$name, parentUuid=$parentUuid, sortOrder=$sortOrder, active=$active]"
}
