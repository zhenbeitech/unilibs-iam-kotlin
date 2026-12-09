package tech.zhenbei.unilibs.iam.authz.permission

/** Permission requirement interpreted by an optional host/framework adapter. */
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class RequiresPermission(val value: String)
