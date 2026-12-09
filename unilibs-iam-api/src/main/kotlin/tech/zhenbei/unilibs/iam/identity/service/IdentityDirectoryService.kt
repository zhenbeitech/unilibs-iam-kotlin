package tech.zhenbei.unilibs.iam.identity.service

import tech.zhenbei.unilibs.iam.capability.CapabilityNotSupportedException
import tech.zhenbei.unilibs.iam.identity.domain.IdentitySpace
import tech.zhenbei.unilibs.iam.identity.domain.IdentitySummary

/** Minimal identity read model; missing or foreign-tenant identities are omitted. */
@JvmSuppressWildcards
interface IdentityDirectoryService {
    fun supportsUuidLookup(): Boolean = false
    fun listBySpace(enterpriseId: Long?, space: IdentitySpace, activeOnly: Boolean): List<IdentitySummary>
    fun listByUuids(enterpriseId: Long?, uuids: Collection<String?>?): List<IdentitySummary> =
        throw CapabilityNotSupportedException("Identity uuid lookup is not supported")

    fun findDisplayNames(enterpriseId: Long?, uuids: Collection<String?>?): Map<String, String>
    fun isActive(enterpriseId: Long?, identityUuid: String?): Boolean
}
