package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 述人词条创建草稿：parentUuid 为空 = 根节点（组）；category 词表 group/tag
 * （组可嵌套、不可绑定；仅叶可绑定——与 tag 中枢同语义）。
 */
@JvmSuppressWildcards
class IdentityTagTermDraft @JsonCreator @ConstructorProperties("parentUuid", "name", "category", "sort") constructor(
    parentUuid: String?,
    name: String?,
    category: String?,
    sort: Int?
) {
    init {
        require(!name.isNullOrBlank()) { "name 必填" }
    }

    val parentUuid: String? = parentUuid
    val name: String? = name
    val category: String? = category
    val sort: Int? = sort

    fun parentUuid(): String? = parentUuid
    fun name(): String? = name
    fun category(): String? = category
    fun sort(): Int? = sort

    companion object {
        @JvmStatic
        fun group(name: String?, sort: Int?): IdentityTagTermDraft = IdentityTagTermDraft(null, name, "group", sort)

        @JvmStatic
        fun tag(parentUuid: String?, name: String?, sort: Int?): IdentityTagTermDraft {
            require(!parentUuid.isNullOrBlank()) { "标签叶必须挂组（parentUuid）" }
            return IdentityTagTermDraft(parentUuid, name, "tag", sort)
        }
    }

    override fun equals(other: Any?): Boolean = other is IdentityTagTermDraft &&
            parentUuid == other.parentUuid && name == other.name && category == other.category && sort == other.sort

    override fun hashCode(): Int =
        arrayOf<Any?>(parentUuid, name, category, sort).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "IdentityTagTermDraft[parentUuid=$parentUuid, name=$name, category=$category, sort=$sort]"
}
