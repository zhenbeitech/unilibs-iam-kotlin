package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * register 结果：identity 引用 + 是否新建 + 本次新挂上的标识。
 */
@JvmSuppressWildcards
class IdentityRegistration @JsonCreator @ConstructorProperties("identity", "created", "newlyLinked") constructor(
    identity: IdentityRef,
    created: Boolean,
    newlyLinked: List<IdentityIdentifier>?
) {
    val identity: IdentityRef = identity
    val created: Boolean = created
    val newlyLinked: List<IdentityIdentifier> = java.util.List.copyOf(newlyLinked.orEmpty())

    fun identity(): IdentityRef = identity
    fun created(): Boolean = created
    fun newlyLinked(): List<IdentityIdentifier> = newlyLinked

    override fun equals(other: Any?): Boolean = other is IdentityRegistration &&
            identity == other.identity && created == other.created && newlyLinked == other.newlyLinked

    override fun hashCode(): Int =
        arrayOf<Any?>(identity, created, newlyLinked).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "IdentityRegistration[identity=$identity, created=$created, newlyLinked=$newlyLinked]"
}
