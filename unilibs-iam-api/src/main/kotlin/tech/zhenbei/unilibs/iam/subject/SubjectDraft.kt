package tech.zhenbei.unilibs.iam.subject

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 主体建档草稿（L0）——注册面的中立写模型。
 *
 * <p>profile 为开放键值（display 之外的档案扩展），形状由实现约束。
 */
@JvmSuppressWildcards
class SubjectDraft @JsonCreator @ConstructorProperties("displayName", "identifiers", "profile") constructor(
    displayName: String?,
    identifiers: List<Identifier>?,
    profile: Map<String, String>?
) {

    val displayName: String? = displayName
    val identifiers: List<Identifier> = java.util.List.copyOf(identifiers.orEmpty())
    val profile: Map<String, String> = java.util.Map.copyOf(profile.orEmpty())


    fun displayName(): String? = displayName
    fun identifiers(): List<Identifier> = identifiers
    fun profile(): Map<String, String> = profile

    constructor(displayName: String?, identifiers: List<Identifier>?) : this(displayName, identifiers, emptyMap())

    override fun equals(other: Any?): Boolean = other is SubjectDraft &&
            displayName == other.displayName && identifiers == other.identifiers && profile == other.profile

    override fun hashCode(): Int = arrayOf<Any?>(displayName, identifiers, profile)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "SubjectDraft[displayName=$displayName, identifiers=$identifiers, profile=$profile]"
}
