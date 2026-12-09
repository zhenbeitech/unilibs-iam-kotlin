package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 述人属性字段（自定义人属性 schema 的只读投影）：uuid 对外寻址，valueType 词表
 * text/number/date/select/multiselect（小写 code）。schema 的**管理面**（建/改/删
 * 字段与选项）归 metadata 域，契约只读——述人契约面是「读写人的属性值」，
 * 不是字段管理。
 */
@JvmSuppressWildcards
class IdentityAttributeField @JsonCreator @ConstructorProperties(
    "uuid",
    "name",
    "category",
    "valueType",
    "options"
) constructor(
    uuid: String?,
    name: String?,
    category: String?,
    valueType: String?,
    options: List<IdentityAttributeOption>?
) {
    init {
        require(!uuid.isNullOrBlank() && !name.isNullOrBlank()) { "uuid/name 必填" }
    }

    val uuid: String? = uuid
    val name: String? = name
    val category: String? = category
    val valueType: String? = valueType
    val options: List<IdentityAttributeOption> = java.util.List.copyOf(options.orEmpty())

    fun uuid(): String? = uuid
    fun name(): String? = name
    fun category(): String? = category
    fun valueType(): String? = valueType
    fun options(): List<IdentityAttributeOption> = options

    override fun equals(other: Any?): Boolean = other is IdentityAttributeField &&
            uuid == other.uuid && name == other.name && category == other.category && valueType == other.valueType && options == other.options

    override fun hashCode(): Int = arrayOf<Any?>(uuid, name, category, valueType, options).fold(0) { hash, value ->
        31 * hash + (value?.hashCode() ?: 0)
    }

    override fun toString(): String =
        "IdentityAttributeField[uuid=$uuid, name=$name, category=$category, valueType=$valueType, options=$options]"
}
