package tech.zhenbei.unilibs.iam.subject

import com.fasterxml.jackson.annotation.JsonCreator
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import java.beans.ConstructorProperties

/**
 * resolveBatch 结果（L0）——未命中时 subject 为 null
 * （保持列表有序、不丢入参）。形状对齐存量 {@code IdentityResolveResults}，
 * 端口签名落地后由本类型接替。
 */
@JvmSuppressWildcards
class IdentifierResolveResults @JsonCreator @ConstructorProperties("items") constructor(
    items: List<Item>?
) {

    val items: List<Item> = java.util.List.copyOf(items.orEmpty())


    fun items(): List<Item> = items

    override fun equals(other: Any?): Boolean = other is IdentifierResolveResults &&
            items == other.items

    override fun hashCode(): Int = arrayOf<Any?>(items).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "IdentifierResolveResults[items=$items]"


    @JvmSuppressWildcards
    data class Item @JsonCreator @ConstructorProperties("identifier", "subject") constructor(
        val identifier: Identifier,
        val subject: SubjectRef?
    ) {

        fun identifier(): Identifier = identifier
        fun subject(): SubjectRef? = subject
    }
}
