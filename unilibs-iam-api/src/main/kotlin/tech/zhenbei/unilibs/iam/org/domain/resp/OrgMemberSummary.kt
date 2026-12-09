package tech.zhenbei.unilibs.iam.org.domain.resp

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/** Organization member identity and display name, independent of staff or HTTP projections. */
@JvmSuppressWildcards
class OrgMemberSummary @JsonCreator @ConstructorProperties("identityUuid", "displayName") constructor(
    identityUuid: String?,
    displayName: String?
) {
    val identityUuid: String? = identityUuid
    val displayName: String? = displayName

    fun identityUuid(): String? = identityUuid
    fun displayName(): String? = displayName

    override fun equals(other: Any?): Boolean = other is OrgMemberSummary &&
            identityUuid == other.identityUuid && displayName == other.displayName

    override fun hashCode(): Int =
        arrayOf<Any?>(identityUuid, displayName).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "OrgMemberSummary[identityUuid=$identityUuid, displayName=$displayName]"
}
