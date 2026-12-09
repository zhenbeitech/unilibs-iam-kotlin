package tech.zhenbei.unilibs.iam.identity.service

import tech.zhenbei.unilibs.iam.identity.domain.IdentityTagBinding
import tech.zhenbei.unilibs.iam.identity.domain.IdentityTagTerm
import tech.zhenbei.unilibs.iam.identity.domain.IdentityTagTermDraft

/** Person tags with tenant isolation and independent source buckets. */
@JvmSuppressWildcards
interface IdentityTagService {
    fun createTerm(enterpriseId: Long, draft: IdentityTagTermDraft): String
    fun listTerms(enterpriseId: Long): List<IdentityTagTerm>
    fun resolveTermId(enterpriseId: Long, termUuid: String): Long
    fun bind(enterpriseId: Long, identityUuid: String, source: String, termIds: Collection<Long>)
    fun unbind(enterpriseId: Long, identityUuid: String, termIds: Collection<Long>)
    fun replaceBySource(enterpriseId: Long, identityUuid: String, source: String, termIds: Collection<Long>)
    fun listActiveBindings(enterpriseId: Long, identityUuid: String): List<IdentityTagBinding>
    fun listActiveBindingsByTerms(enterpriseId: Long, termIds: Collection<Long>): List<IdentityTagBinding>
}
