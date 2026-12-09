package tech.zhenbei.unilibs.iam.authz

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/** A trusted grant. Custom grants address organization UUIDs, optionally including descendants. */
@JvmSuppressWildcards
class DataScopeGrant @JsonCreator @ConstructorProperties("scope", "orgUuids", "includeDescendants") constructor(
    scope: DataScope?,
    orgUuids: Set<String>?,
    val includeDescendants: Boolean
) {

    val scope: DataScope
    val orgUuids: Set<String>


    init {
        this.scope = requireNotNull(scope) { "scope" }
        val copied = java.util.Set.copyOf(orgUuids.orEmpty())

        if (this.scope != DataScope.CUSTOM && copied.isNotEmpty()) {
            throw IllegalArgumentException("Nodes require CUSTOM")
        }

        if (copied.any { it.isBlank() }) {
            throw IllegalArgumentException("Blank organization UUID")
        }

        this.orgUuids = copied
    }


    constructor(scope: DataScope) : this(scope, emptySet(), false)


    fun scope(): DataScope = scope
    fun orgUuids(): Set<String> = orgUuids
    fun includeDescendants(): Boolean = includeDescendants

    override fun equals(other: Any?): Boolean = other is DataScopeGrant &&
            scope == other.scope && orgUuids == other.orgUuids && includeDescendants == other.includeDescendants

    override fun hashCode(): Int = arrayOf<Any?>(scope, orgUuids, includeDescendants)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "DataScopeGrant[scope=$scope, orgUuids=$orgUuids, includeDescendants=$includeDescendants]"
}
