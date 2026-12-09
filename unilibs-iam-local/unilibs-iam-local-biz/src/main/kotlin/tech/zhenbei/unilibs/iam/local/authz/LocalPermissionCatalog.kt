package tech.zhenbei.unilibs.iam.local.authz

/** Product-owned permission codes. Unknown codes are rejected by the default local role workflow. */
class LocalPermissionCatalog(permissionCodes: Set<String>) {
    val permissionCodes: Set<String> = java.util.Set.copyOf(permissionCodes)

    init {
        require(permissionCodes.none(String::isBlank)) { "Permission codes must not be blank" }
    }

    fun contains(code: String): Boolean = permissionCodes.contains(code)
}
