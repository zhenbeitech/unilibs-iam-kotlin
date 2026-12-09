package tech.zhenbei.unilibs.iam.authz

import tech.zhenbei.unilibs.iam.context.AuthenticationContext


/**
 * 权限事实源（L0）——主体在当前上下文内的权限事实。
 * 外部 IAM 实现 = JWT {@code permissions} claim + 权限查询端点缓存；
 * local 实现 = 本地 RBAC 表查询。
 *
 * <p>L0 只有 permission code 字符串与判定语义；{@code PermissionScope} 九值目录
 * 与 {@code @RequiresPermission} 切面留在 L1。只承诺判定结果（permissionCodes），
 * 不承诺角色列表。
 *
 * <p><b>fail-closed</b>：权限事实不可得 = 拒绝，不是放行。事实源不可达/
 * 主体已不存在时抛 {@link PermissionSourceUnavailable}，禁止返回空集冒充「无权限」
 * （空集是合法判定结果「确无任何权限」，与「无法判定」是两回事）。
 */
@JvmSuppressWildcards
interface PermissionSource {

    /**
     * 当前上下文的权限码集合。可空集 = 合法的「确无权限」判定，可正常放行无权限
     * 端点；事实不可得必须抛 {@link PermissionSourceUnavailable}（拒绝语义在宿主
     * 异常映射层落 401/403）。
     */
    fun permissionCodes(ctx: AuthenticationContext): Set<String>

    /**
     * 当前上下文的数据范围（{@link DataScope#CUSTOM} 的范围形状 = 组织节点 uuid 集合，
     * 2026-10-07 裁决；承载类型随 resolver 端口后续落地）。
     *
     * @throws PermissionSourceUnavailable 事实不可得（fail-closed）
     */
    fun dataScope(ctx: AuthenticationContext): DataScope
}
