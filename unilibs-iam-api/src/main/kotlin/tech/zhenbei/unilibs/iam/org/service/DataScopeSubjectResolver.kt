package tech.zhenbei.unilibs.iam.org.service

import tech.zhenbei.unilibs.iam.authz.DataScope
import tech.zhenbei.unilibs.iam.authz.DataScopeGrant
import tech.zhenbei.unilibs.iam.capability.CapabilityNotSupportedException

/** Null means ALL, an empty result means no visible subjects. */
@JvmSuppressWildcards
interface DataScopeSubjectResolver {
    fun visibleSubjectUuids(enterpriseId: Long?, viewerIdentityId: String?, scope: DataScope?): List<String>?
    fun visibleSubjectsForGrants(
        enterpriseId: Long?,
        viewerIdentityId: String?,
        grants: Collection<DataScopeGrant>?
    ): List<String>? =
        throw CapabilityNotSupportedException("Data scope grant union is not supported")
}
