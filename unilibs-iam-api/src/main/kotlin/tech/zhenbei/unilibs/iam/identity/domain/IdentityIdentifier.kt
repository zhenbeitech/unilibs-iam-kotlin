package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/** Normalized identifier triple; identity and tenant remain separate boundaries. */
class IdentityIdentifier @JsonCreator @ConstructorProperties("type", "value", "scopeRef") constructor(
    type: IdentityIdentifierType?,
    value: String?,
    val scopeRef: String?
) {
    val type: IdentityIdentifierType = requireNotNull(type) { "type 必填" }
    val value: String

    init {
        require(!value.isNullOrBlank()) { "value 必填" }
        val normalized = type!!.normalize(value)
        require(!normalized.isNullOrBlank()) { "normalized value 必填" }
        this.value = normalized
        require(!type.requiresScopeRef() || !scopeRef.isNullOrBlank()) { "$type 的 scopeRef 必填" }
        require(!type.forbidsScopeRef() || scopeRef == null) { "$type 不允许 scopeRef（企业即边界）" }
    }

    fun type(): IdentityIdentifierType = type
    fun value(): String = value
    fun scopeRef(): String? = scopeRef

    override fun equals(other: Any?): Boolean = other is IdentityIdentifier &&
            type == other.type && value == other.value && scopeRef == other.scopeRef

    override fun hashCode(): Int = 31 * (31 * type.hashCode() + value.hashCode()) + (scopeRef?.hashCode() ?: 0)
    override fun toString(): String = "IdentityIdentifier[type=$type, value=$value, scopeRef=$scopeRef]"
}
