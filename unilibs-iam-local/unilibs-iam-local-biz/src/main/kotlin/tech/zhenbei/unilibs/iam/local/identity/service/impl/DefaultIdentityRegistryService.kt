package tech.zhenbei.unilibs.iam.local.identity.service.impl

import tech.zhenbei.unilibs.iam.identity.domain.IdentityIdentifierPolicies
import tech.zhenbei.unilibs.iam.identity.persistence.IamIdentityRegistryRepository
import tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork

/** Default registry workflow with application-specific policy and transaction ports. */
class DefaultIdentityRegistryService @JvmOverloads constructor(
    repository: IamIdentityRegistryRepository,
    unitOfWork: IamUnitOfWork,
    policies: IdentityIdentifierPolicies = IdentityIdentifierPolicies.open(),
) : AbstractIdentityRegistryService(repository, unitOfWork, policies)
