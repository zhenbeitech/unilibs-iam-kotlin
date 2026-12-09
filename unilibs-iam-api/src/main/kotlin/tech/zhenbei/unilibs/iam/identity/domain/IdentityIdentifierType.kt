package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue
import java.util.function.UnaryOperator

/** Open identifier type; normalization and scope policy are instance scoped. */
class IdentityIdentifierType(
    code: String?,
    val desc: String?,
    private val scope: Scope,
    private val normalizer: UnaryOperator<String>,
    private val matchPriority: Int
) {
    enum class Scope { OPTIONAL, REQUIRED, FORBIDDEN }

    @get:JsonValue
    val code: String

    init {
        require(code != null && code.matches(Regex("[a-z][a-z0-9_.:-]*"))) { "Invalid identifier type code" }
        this.code = code
    }

    constructor(code: String?) : this(code, code, Scope.OPTIONAL, UnaryOperator.identity(), Int.MAX_VALUE)

    fun requiresScopeRef(): Boolean = scope == Scope.REQUIRED
    fun forbidsScopeRef(): Boolean = scope == Scope.FORBIDDEN
    fun priority(): Int = matchPriority
    fun normalize(value: String): String? = normalizer.apply(value)

    override fun equals(other: Any?): Boolean = other is IdentityIdentifierType && code == other.code
    override fun hashCode(): Int = code.hashCode()
    override fun toString(): String = code

    companion object {
        @JvmField
        val PHONE = IdentityIdentifierType("phone")

        @JvmField
        val EMAIL = IdentityIdentifierType("email")

        @JvmStatic
        @JsonCreator
        fun fromCode(code: String?): IdentityIdentifierType? = code?.let(::IdentityIdentifierType)
    }
}
