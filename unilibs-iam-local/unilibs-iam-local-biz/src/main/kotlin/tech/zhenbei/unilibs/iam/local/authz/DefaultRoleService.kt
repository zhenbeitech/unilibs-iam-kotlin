package tech.zhenbei.unilibs.iam.local.authz

import tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork

/**
 * Ready-to-use role workflows with an explicitly supplied product permission catalog.
 * */
class DefaultRoleService(store: RoleStore, work: IamUnitOfWork, private val catalog: LocalPermissionCatalog) :
    AbstractRoleService(store, work) {
    override fun validatePermission(code: String) {
        require(catalog.contains(code)) { "Unknown permission code" }
    }
}
