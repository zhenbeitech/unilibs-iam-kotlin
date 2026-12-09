package tech.zhenbei.unilibs.iam.org

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 组织节点建档草稿（L0）。
 *
 * @param name       节点名（租户内唯一）
 * @param parentUuid 父节点 uuid；{@code null} = 根节点
 * @param sortOrder  同级排序（小在前）；{@code null} = 0
 */
@JvmSuppressWildcards
class OrgUnitDraft @JsonCreator @ConstructorProperties("name", "parentUuid", "sortOrder") constructor(
    val name: String,
    val parentUuid: String?,
    val sortOrder: Int?
) {

    fun name(): String = name
    fun parentUuid(): String? = parentUuid
    fun sortOrder(): Int? = sortOrder

    override fun equals(other: Any?): Boolean = other is OrgUnitDraft &&
            name == other.name && parentUuid == other.parentUuid && sortOrder == other.sortOrder

    override fun hashCode(): Int = arrayOf<Any?>(name, parentUuid, sortOrder)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "OrgUnitDraft[name=$name, parentUuid=$parentUuid, sortOrder=$sortOrder]"
}
