package tech.zhenbei.unilibs.iam.authz

/**
 * 权限事实源不可得（L0，fail-closed 的类型化载体）——
 * 权限事实无法判定（事实源不可达、主体已删除、缓存失效且回源失败等）时
 * {@code PermissionSource} 抛出的契约异常。
 *
 * <p>调用方（宿主守卫/判权切面）捕获本异常后必须按<b>拒绝</b>处理（401/403 语义），
 * 不得吞掉异常后放行或当作空权限集继续——「无法判定」不是「无权限」，fail-closed
 * 的意义即在此。
 */
open class PermissionSourceUnavailable : RuntimeException {

    constructor(message: String) : super(message)

    constructor(message: String, cause: Throwable?) : super(message, cause)
}
