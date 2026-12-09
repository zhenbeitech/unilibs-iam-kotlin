package tech.zhenbei.unilibs.iam.identity.capability

import tech.zhenbei.unilibs.iam.identity.domain.EnterpriseIdentityScope
import tech.zhenbei.unilibs.iam.identity.domain.IdentityRef

/** Optional exact phone lookup; unsupported providers must report absence explicitly. */
interface PiiSearchCapability {

    fun supported(): Boolean = false

    fun searchByPhone(scope: EnterpriseIdentityScope?, phone: String?): List<IdentityRef> =
        throw PiiCapabilityNotSupportedException(PiiSearchCapability::class.java)
}
