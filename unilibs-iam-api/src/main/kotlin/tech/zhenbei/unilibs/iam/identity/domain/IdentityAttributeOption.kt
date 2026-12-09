package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 述人属性选项（select/multiselect 字段的成员）：uuid 对外寻址（值的公共形态），
 * label 展示名；内部存储值（optionValue）不进契约。
 */
@JvmSuppressWildcards
class IdentityAttributeOption @JsonCreator @ConstructorProperties("uuid", "label") constructor(
    uuid: String?,
    label: String?
) {
    init {
        require(!uuid.isNullOrBlank() && !label.isNullOrBlank()) { "uuid/label 必填" }
    }

    val uuid: String? = uuid
    val label: String? = label

    fun uuid(): String? = uuid
    fun label(): String? = label

    override fun equals(other: Any?): Boolean = other is IdentityAttributeOption &&
            uuid == other.uuid && label == other.label

    override fun hashCode(): Int =
        arrayOf<Any?>(uuid, label).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "IdentityAttributeOption[uuid=$uuid, label=$label]"
}
