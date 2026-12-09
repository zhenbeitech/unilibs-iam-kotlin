package tech.zhenbei.unilibs.iam.authz.permission

/** Host filter over declared permission codes; it does not grant permissions. */
fun interface PermissionCatalogCodeFilter : java.util.function.Predicate<String> {
    override fun test(code: String): Boolean
}
