package tech.zhenbei.unilibs.iam.identity.domain

/** Immutable policy registry; unknown codes remain usable without normalization. */
class IdentityIdentifierPolicies(policies: Collection<IdentityIdentifierType>) {
    private val types: Map<String, IdentityIdentifierType>

    init {
        val registered = linkedMapOf<String, IdentityIdentifierType>()
        policies.forEach { type ->
            require(registered.putIfAbsent(type.code, type) == null) { "Duplicate identifier policy: ${type.code}" }
        }
        types = java.util.Map.copyOf(registered)
    }

    fun type(code: String): IdentityIdentifierType = types[code] ?: IdentityIdentifierType(code)
    fun apply(identifier: IdentityIdentifier): IdentityIdentifier =
        IdentityIdentifier(type(identifier.type().code), identifier.value(), identifier.scopeRef())

    companion object {
        @JvmStatic
        fun open(): IdentityIdentifierPolicies = IdentityIdentifierPolicies(emptyList())
    }
}
