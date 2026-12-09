package tech.zhenbei.unilibs.iam.org

import com.fasterxml.jackson.annotation.JsonCreator
import tech.zhenbei.unilibs.iam.ref.OrgUnitRef
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import java.beans.ConstructorProperties

/** Neutral organization membership snapshot; contact and staff projections belong to applications. */
@JvmSuppressWildcards
class OrgMemberRecord @JsonCreator @ConstructorProperties("subject", "org", "displayName") constructor(
    val subject: SubjectRef,
    val org: OrgUnitRef,
    val displayName: String?
) {

    fun subject(): SubjectRef = subject
    fun org(): OrgUnitRef = org
    fun displayName(): String? = displayName

    override fun equals(other: Any?): Boolean = other is OrgMemberRecord &&
            subject == other.subject && org == other.org && displayName == other.displayName

    override fun hashCode(): Int = arrayOf<Any?>(subject, org, displayName)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "OrgMemberRecord[subject=$subject, org=$org, displayName=$displayName]"
}
