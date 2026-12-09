package tech.zhenbei.unilibs.iam.local.identity.service.impl

import tech.zhenbei.unilibs.iam.identity.persistence.IamIdentityRegistryRepository

class DefaultIdentityDirectoryService(repository: IamIdentityRegistryRepository) :
    AbstractIdentityDirectoryService(repository)
