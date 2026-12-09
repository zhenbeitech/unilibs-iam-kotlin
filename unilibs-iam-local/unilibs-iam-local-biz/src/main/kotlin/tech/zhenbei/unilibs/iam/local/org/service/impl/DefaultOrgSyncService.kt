package tech.zhenbei.unilibs.iam.local.org.service.impl

import tech.zhenbei.unilibs.iam.local.org.repository.OrgRepository

/** Default local workflow; hosts may extend AbstractOrgSyncService for explicit policy hooks. */
class DefaultOrgSyncService(
    orgRepository: OrgRepository, work: tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork
) : AbstractOrgSyncService(orgRepository, work)
