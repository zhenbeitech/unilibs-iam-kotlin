package tech.zhenbei.unilibs.iam.tool

/**
 * 标准化工具调用主体（五步 Fail-Closed PEP 管线
 * 第①步的产物，第②步判权与第③步主体适配的统一入参）。
 *
 * <p><b>不替代、不触碰</b> {@link tech.zhenbei.unilibs.iam.context.AuthenticationContext}
 * 的 {@code humanRef XOR machinePrincipal} 不变量——本对象是 PEP 管线的
 * 判权入参快照，与逐请求认证上下文各自独立。
 *
 * <p>红线：{@code credentialFingerprint} 只允许哈希指纹
 * （凭据的 SHA-256 摘要形态）；{@code callerJti} / {@code callerApiKeyUuid}
 * 只允许标识符（JWT {@code jti} / PAT uuid）；任何令牌/密钥明文禁止进入本对象
 * 与全链路日志。
 *
 * <p>Java 消费方经 {@code @JvmOverloads} 位置重载构造（无具名参数，尾部两个
 * 可空锚点带默认值——最短常见路径即增补锚点前的存量 12 参形态，尾部锚点落
 * {@code null}）。
 */
@JvmSuppressWildcards
data class ToolPrincipal @JvmOverloads constructor(
    val tenantCode: String,
    val membershipUuid: String?,
    val identityUuid: String?,
    val agentUuid: String?,
    val callerType: ToolCallerType,
    val delegationMode: String?,
    val autonomyLevel: String?,
    val callerClientId: String?,
    val clientTrustLevel: String?,
    val entryChannel: String?,
    val credentialFingerprint: String?,
    val actChainJson: String?,
    /** 调用方 JWT 的 `jti`（仅标识符，供 PDP 查吊销黑名单；禁止令牌明文）。 */
    val callerJti: String? = null,
    /** 调用方 PAT 的 uuid（仅标识符，供 PDP 查实时状态与受限角色裁切；禁止密钥明文）。 */
    val callerApiKeyUuid: String? = null
)
