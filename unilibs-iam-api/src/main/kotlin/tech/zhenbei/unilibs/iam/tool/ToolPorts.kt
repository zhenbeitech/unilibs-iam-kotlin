package tech.zhenbei.unilibs.iam.tool

/**
 * 双模 Tool PEP 三端口（端口 1/2/3；
 * 端口 4 `ToolObligationEnforcer` 是默认通用工具类，已在本包单独落文件）。
 *
 * <p><b>消费方式</b>：业务消费方只 import 本包的
 * `ToolAccessPort` / `ToolPolicyPort` / `ToolObligationEnforcer`——`local`
 * 与外部 IAM 模式由宿主（业务适配层 / `unilibs-iam-local`）各自
 * 装配端口实现，业务侧零模式判定硬编码分支。
 *
 * <p><b>fail-closed 契约（所有端口实现必须钉死）</b>：
 * <ul>
 *   <li>策略/权限事实不可得（PDP 不可达、事实源失效、缓存失效且回源失败等）
 *       → 抛 {@link tech.zhenbei.unilibs.iam.authz.PermissionSourceUnavailable}
 *       （fail-closed），由调用方按拒绝处理——「无法判定」
 *       不是「无权限」，不得吞掉异常后放行；</li>
 *   <li>一切拒绝一律以结构化结果返回（{@link ToolAccessResult.Denied} /
 *       非 ALLOW 的 {@link ToolDecisionResult} + remediation），不以抛业务
 *       异常的方式表达常规拒绝；</li>
 *   <li>本文件接口方法本身<b>不得返回 null</b>（返回类型即契约）。</li>
 * </ul>
 */

/**
 * 端口 1：传输层令牌校验。`authorizationHeader` 为
 * 原样 `Authorization` 请求头（含 `Bearer ` 前缀，缺失传 null）；实现负责
 * JWT/PAT 解析、验签、受众与租户钉扎，产出 {@link ToolPrincipal} 或
 * {@link ToolAccessResult.Denied}（401 必带
 * `Bearer realm="<realm>", resource_metadata="<url>"` 挑战，见其 KDoc 契约）。
 */
@JvmSuppressWildcards
interface ToolAccessPort {

    fun verify(authorizationHeader: String?, requestPath: String): ToolAccessResult
}

/**
 * 端口 2：PDP 判权。实现向策略决策点透传主体快照与
 * {@link ToolDecisionRequest}（tool{name, category, risk_level}、action_args、
 * resource、mandate_token、biz_ref/call_id 溯源），返回五态
 * {@link ToolDecisionResult}：仅 ALLOW 放行并落地 obligations，其余四态
 * 立即阻断并原样透传 decision_id + reason_code + remediation。
 */
@JvmSuppressWildcards
interface ToolPolicyPort {

    fun decide(principal: ToolPrincipal, request: ToolDecisionRequest): ToolDecisionResult
}

/**
 * 端口 3：工具清单幂等同步。`local` 实现为 no-op；
 * 外部 IAM 实现启动期/按需向服务端注册工具清单（Tool Provider Manifest v1），
 * 失败记录告警支持补偿、不卡死启动。
 */
@JvmSuppressWildcards
interface ToolManifestPublisher {

    fun publish(manifest: ToolManifest): ToolManifestPublishResult
}
