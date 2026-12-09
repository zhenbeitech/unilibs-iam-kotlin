package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * register 入参：档案显示名 + 档案属性 + 初始标识集。档案遵守「仅空缺回填、
 * 绝不覆盖」；覆盖写走 {@code IdentityRegistryService#updateProfile}。
 */
@JvmSuppressWildcards
class IdentityDraft @JsonCreator @ConstructorProperties("displayName", "identifiers", "profile") constructor(
    displayName: String?,
    identifiers: List<IdentityIdentifier>?,
    profile: Map<String, String>?
) {
    val displayName: String? = displayName
    val identifiers: List<IdentityIdentifier> = java.util.List.copyOf(identifiers.orEmpty())
    val profile: Map<String, String> = java.util.Map.copyOf(profile.orEmpty())

    fun displayName(): String? = displayName
    fun identifiers(): List<IdentityIdentifier> = identifiers
    fun profile(): Map<String, String> = profile

    constructor(displayName: String?, identifiers: List<IdentityIdentifier>?) : this(
        displayName,
        identifiers,
        emptyMap()
    )

    override fun equals(other: Any?): Boolean = other is IdentityDraft &&
            displayName == other.displayName && identifiers == other.identifiers && profile == other.profile

    override fun hashCode(): Int =
        arrayOf<Any?>(displayName, identifiers, profile).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "IdentityDraft[displayName=$displayName, identifiers=$identifiers, profile=$profile]"
}
