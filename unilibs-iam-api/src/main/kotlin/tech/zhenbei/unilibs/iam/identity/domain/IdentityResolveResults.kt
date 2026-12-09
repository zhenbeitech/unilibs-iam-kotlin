package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * resolveBatch 结果：未命中时 identity 为 null（保持列表有序、不丢入参）。
 */
@JvmSuppressWildcards
class IdentityResolveResults @JsonCreator @ConstructorProperties("items") constructor(
    items: List<Item>?
) {
    val items: List<Item> = java.util.List.copyOf(items.orEmpty())

    fun items(): List<Item> = items

    override fun equals(other: Any?): Boolean = other is IdentityResolveResults &&
            items == other.items

    override fun hashCode(): Int = arrayOf<Any?>(items).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "IdentityResolveResults[items=$items]"

    @JvmSuppressWildcards
    data class Item @JsonCreator @ConstructorProperties("identifier", "identity") constructor(
        val identifier: IdentityIdentifier?,
        val identity: IdentityRef?
    ) {
        fun identifier(): IdentityIdentifier? = identifier
        fun identity(): IdentityRef? = identity
    }
}
