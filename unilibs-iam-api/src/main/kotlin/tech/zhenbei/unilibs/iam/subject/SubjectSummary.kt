package tech.zhenbei.unilibs.iam.subject

import com.fasterxml.jackson.annotation.JsonCreator
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import java.beans.ConstructorProperties

/**
 * 主体目录摘要（L0）——目录读面的列表项。
 */
@JvmSuppressWildcards
class SubjectSummary @JsonCreator @ConstructorProperties("subject", "displayName", "active", "identifiers") constructor(
    val subject: SubjectRef,
    val displayName: String,
    val active: Boolean,
    identifiers: List<Identifier>?
) {

    val identifiers: List<Identifier>? = identifiers?.let { java.util.List.copyOf(it) }


    fun subject(): SubjectRef = subject
    fun displayName(): String = displayName
    fun active(): Boolean = active
    fun identifiers(): List<Identifier>? = identifiers

    override fun equals(other: Any?): Boolean = other is SubjectSummary &&
            subject == other.subject && displayName == other.displayName && active == other.active &&
            identifiers == other.identifiers

    override fun hashCode(): Int = arrayOf<Any?>(subject, displayName, active, identifiers)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "SubjectSummary[subject=$subject, displayName=$displayName, active=$active, identifiers=$identifiers]"
}
