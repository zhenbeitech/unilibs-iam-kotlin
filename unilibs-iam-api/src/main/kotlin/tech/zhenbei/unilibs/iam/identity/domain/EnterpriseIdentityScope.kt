package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

@JvmSuppressWildcards
class EnterpriseIdentityScope @JsonCreator @ConstructorProperties("enterpriseId", "space") constructor(
    enterpriseId: Long?,
    space: IdentitySpace?
) {
    init {
        require(enterpriseId != null && space != null) { "enterpriseId/space 必填" }
    }

    val enterpriseId: Long? = enterpriseId
    val space: IdentitySpace = requireNotNull(space)

    fun enterpriseId(): Long? = enterpriseId
    fun space(): IdentitySpace = space

    override fun equals(other: Any?): Boolean = other is EnterpriseIdentityScope &&
            enterpriseId == other.enterpriseId && space == other.space

    override fun hashCode(): Int =
        arrayOf<Any?>(enterpriseId, space).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "EnterpriseIdentityScope[enterpriseId=$enterpriseId, space=$space]"
}
