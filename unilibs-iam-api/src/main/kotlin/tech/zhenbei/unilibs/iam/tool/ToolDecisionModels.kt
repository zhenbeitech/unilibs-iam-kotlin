package tech.zhenbei.unilibs.iam.tool

/**
 * PDP 五态裁决词表（PEP 管线步骤②：仅 ALLOW 放行，其余四态
 * （DENY / APPROVAL_REQUIRED / CONSENT_REQUIRED / BUDGET_EXCEEDED）立即
 * 阻断并原样透传 decision_id + reason_code + remediation）。
 *
 * <p>进程内词表，不挂 JSON 绑定注解；wire 侧五态一律大写枚举名，
 * {@link #fromWire} 为适配层唯一入口——精确匹配、未知即抛。
 */
@JvmSuppressWildcards
enum class ToolDecisionOutcome {

    ALLOW,
    DENY,
    APPROVAL_REQUIRED,
    CONSENT_REQUIRED,
    BUDGET_EXCEEDED;


    companion object {

        /**
         * 适配层边界：精确匹配 5 个大写 wire 值；null / 小写 / 未知值一律抛
         * {@link IllegalArgumentException}（fail-loud——宽松匹配会掩盖两端词表漂移）。
         */
        @JvmStatic
        fun fromWire(code: String?): ToolDecisionOutcome {
            for (value in entries) {
                if (value.name == code) {
                    return value
                }
            }
            throw IllegalArgumentException("Unknown ToolDecisionOutcome wire code: $code")
        }
    }
}

/**
 * PDP 判权请求快照（PEP 管线步骤② 透传面：tool{name, category,
 * risk_level}、action_args、resource、mandate_token 与 biz_ref / call_id
 * 调用溯源字段；具体透传形状由各端口实现钉扎）。
 *
 * <p>Java 消费方经 {@code @JvmOverloads} 位置重载构造（无具名参数，最短
 * 常见路径 {@code new ToolDecisionRequest("tool.name")}）。
 */
@JvmSuppressWildcards
data class ToolDecisionRequest @JvmOverloads constructor(
    val toolName: String,
    val requiredPermission: String? = null,
    val riskLevel: String? = null,
    val category: String? = null,
    val actionArgs: Map<String, Any?>? = null,
    val resourceType: String? = null,
    val resourceUuid: String? = null,
    val mandateToken: String? = null,
    val bizRef: String? = null,
    val callId: String? = null
)

/**
 * PDP 裁决结果（PEP 管线步骤②/④：ALLOW 携带 {@link ToolObligations}
 * 义务集；其余四态携带 reason_code + {@link ToolRemediation} 补救指引）。
 *
 * <p><b>不变量</b>：ALLOW 是唯一允许执行的裁决——{@code allowed} 必须严格等于
 * {@code outcome == ALLOW}（构造即 {@code require} 校验，不一致抛
 * {@link IllegalArgumentException}；其余四态一律 {@code allowed = false}）。
 */
@JvmSuppressWildcards
data class ToolDecisionResult(
    val decisionId: String,
    val allowed: Boolean,
    val outcome: ToolDecisionOutcome,
    val reasonCode: String? = null,
    val reasonMessage: String? = null,
    val effectiveAutonomyLevel: String? = null,
    val obligations: ToolObligations,
    val remediation: ToolRemediation? = null
) {
    init {
        require(allowed == (outcome == ToolDecisionOutcome.ALLOW)) {
            "ToolDecisionResult invariant violated: allowed=$allowed but outcome=$outcome " +
                "(ALLOW is the only outcome that permits execution)"
        }
    }
}

/**
 * 阻断态补救指引（错误渲染契约；wire 键名 =
 * 远端服务端 authorize 响应的 snake_case：
 * type / approval_id / approval_url / approver_routing / sod_enforced /
 * args_sha256 / consent_url / provider_code / retry_after_seconds）。
 */
@JvmSuppressWildcards
data class ToolRemediation(
    val type: String,
    val approvalId: String? = null,
    val approvalUrl: String? = null,
    val approverRouting: String? = null,
    val sodEnforced: Boolean? = null,
    val argsSha256: String? = null,
    val consentUrl: String? = null,
    val providerCode: String? = null,
    val retryAfterSeconds: Long? = null
) {

    companion object {

        /**
         * wire map → 对象：逐键显式 snake_case 映射（键名见类 KDoc）。
         * map 为 null 表示响应未携带 remediation，返回 null；非 null map
         * 缺失/空白 {@code type} 视为 wire 契约破坏，抛
         * {@link IllegalArgumentException}（fail-loud，与五态词表同口径）。
         */
        @JvmStatic
        fun fromWire(map: Map<String, Any?>?): ToolRemediation? {
            if (map == null) return null
            val type = map["type"] as? String
            if (type.isNullOrBlank()) {
                throw IllegalArgumentException("ToolRemediation wire requires non-blank 'type'")
            }
            return ToolRemediation(
                type = type,
                approvalId = map["approval_id"] as? String,
                approvalUrl = map["approval_url"] as? String,
                approverRouting = map["approver_routing"] as? String,
                sodEnforced = map["sod_enforced"] as? Boolean,
                argsSha256 = map["args_sha256"] as? String,
                consentUrl = map["consent_url"] as? String,
                providerCode = map["provider_code"] as? String,
                retryAfterSeconds = (map["retry_after_seconds"] as? Number)?.toLong()
            )
        }
    }
}
