package tech.zhenbei.unilibs.iam.local.org.service.impl

import tech.zhenbei.unilibs.iam.local.org.repository.OrgRepository

/** Default local workflow; hosts may extend AbstractDataScopeSubjectResolver for explicit policy hooks. */
class DefaultDataScopeSubjectResolver(
    orgRepository: OrgRepository
) : AbstractDataScopeSubjectResolver(orgRepository)
