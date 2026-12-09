package tech.zhenbei.unilibs.iam.tool

/**
 * `ToolAccessPort.verify` 的裁决结果（PEP 管线第①步出口：
 * 密封二元态——要么认证通过携带 {@link ToolPrincipal} 主体快照进入第②步判权，
 * 要么携带完整 HTTP 语义的结构化拒绝）。
 *
 * <p>Java 21 消费者可用 pattern switch 解构（本密封接口对 JVM 是普通接口，
 * Java 侧 switch 需以 `default` 收尾兜底未知子类型）。
 */
@JvmSuppressWildcards
sealed interface ToolAccessResult {

    /** 认证通过：标准化主体快照（五步 Fail-Closed PEP 管线第①步产物）。 */
    data class Allowed(val principal: ToolPrincipal) : ToolAccessResult

    /**
     * 结构化拒绝（拒绝一律走本结果对象，实现不得抛业务异常表达拒绝、
     * 接口方法本身不得返回 null）。
     *
     * <p><b>语义契约（宿主实现必须钉死）</b>：
     * <ul>
     *   <li>{@code status = 401} 时 {@code wwwAuthenticateChallenge} <b>必填</b>，
     *       形如 `Bearer realm="<realm>", resource_metadata="<url>"`（RFC 9728 受保护
     *       资源元数据 URL），供 MCP OAuth 客户端自动触发发现与换票；</li>
     *   <li>{@code status = 403}（如 `tenant_mismatch` 受众/租户钉扎失败、
     *       `token_revoked` 实时吊销命中）时 challenge 可为 null；</li>
     *   <li>{@code errorCode} 词表 = `invalid_token` / `invalid_token_audience` /
     *       `tenant_mismatch` / `token_revoked`（wire 值集固定）。</li>
     * </ul>
     */
    data class Denied(
        val status: Int,
        val errorCode: String,
        val wwwAuthenticateChallenge: String?
    ) : ToolAccessResult
}
