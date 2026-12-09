package tech.zhenbei.unilibs.iam.identity.service

import tech.zhenbei.unilibs.iam.capability.CapabilityNotSupportedException
import tech.zhenbei.unilibs.iam.identity.domain.*
import java.util.*

/** Tenant/space-scoped identity use cases, independent of a local or remote implementation. */
@JvmSuppressWildcards
interface IdentityRegistryService {
    fun supports(operation: IdentityOperation): Boolean = false

    /** Idempotent registration; only missing profile values are backfilled. */
    fun register(scope: EnterpriseIdentityScope, draft: IdentityDraft): IdentityRegistration

    /** Local acceptance is atomic for the whole batch; remote delivery may remain durably pending. */
    fun registerBatch(scope: EnterpriseIdentityScope, drafts: List<IdentityDraft>): List<IdentityRegistration>
    fun resolve(scope: EnterpriseIdentityScope, identifier: IdentityIdentifier): Optional<IdentityRef>
    fun resolveBatch(scope: EnterpriseIdentityScope, identifiers: List<IdentityIdentifier>): IdentityResolveResults
    fun linkIdentifier(scope: EnterpriseIdentityScope, identity: IdentityRef, identifier: IdentityIdentifier)
    fun merge(scope: EnterpriseIdentityScope, intoUuid: String?, fromUuid: String?): IdentityRef

    fun identifiersOf(scope: EnterpriseIdentityScope, identity: IdentityRef): List<IdentityIdentifier> =
        throw CapabilityNotSupportedException("Identity identifier lookup is not supported")

    /** Null fields stay unchanged; registration uses the separate backfill policy. */
    fun updateProfile(
        scope: EnterpriseIdentityScope,
        identity: IdentityRef,
        displayName: String?,
        profile: Map<String, String>?
    )

    fun retire(scope: EnterpriseIdentityScope, identity: IdentityRef)

    fun setActive(scope: EnterpriseIdentityScope, identity: IdentityRef, active: Boolean) {
        throw CapabilityNotSupportedException("Identity activation is not supported")
    }

    fun unlinkIdentifier(scope: EnterpriseIdentityScope, identity: IdentityRef, type: IdentityIdentifierType) {
        throw CapabilityNotSupportedException("Identity identifier unlink is not supported")
    }

    /** Remove exactly this normalized triple, preserving other values and scopes. */
    fun unlinkIdentifier(scope: EnterpriseIdentityScope, identity: IdentityRef, identifier: IdentityIdentifier) {
        throw CapabilityNotSupportedException("Exact identifier unlink")
    }

    /** Missing keys stay unchanged; null values remove keys. */
    fun patchProfile(scope: EnterpriseIdentityScope, identity: IdentityRef, patch: Map<String, String>?) {
        throw CapabilityNotSupportedException("Profile patch")
    }
}
