package tech.zhenbei.unilibs.iam.local.org.service.impl

import tech.zhenbei.unilibs.iam.identity.service.IdentityDirectoryService
import tech.zhenbei.unilibs.iam.local.org.repository.OrgRepository

/** Default organization tree and membership workflow. */
class DefaultOrgService(
    repository: OrgRepository,
    directory: IdentityDirectoryService,
    work: tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork
) :
    AbstractOrgService(repository, directory, work)
