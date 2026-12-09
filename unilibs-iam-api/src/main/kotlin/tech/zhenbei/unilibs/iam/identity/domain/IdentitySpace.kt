package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue
import java.beans.ConstructorProperties

/** Open identity grouping code. Applications register and name their own spaces. */
@JvmSuppressWildcards
class IdentitySpace @JsonCreator @ConstructorProperties("code") constructor(
    code: String?
) {
    init {
        require(code != null && code.matches(Regex("[a-z][a-z0-9_.:-]*"))) { "Invalid identity space code" }
    }

    @get:JsonValue
    val code: String = requireNotNull(code)

    fun code(): String = code

    companion object {
        @JvmStatic
        @JsonCreator
        fun fromCode(code: String?): IdentitySpace? = code?.let(::IdentitySpace)
    }

    override fun equals(other: Any?): Boolean = other is IdentitySpace &&
            code == other.code

    override fun hashCode(): Int = arrayOf<Any?>(code).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "IdentitySpace[code=$code]"
}
