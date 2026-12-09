package tech.zhenbei.unilibs.iam.local.tool

import tech.zhenbei.unilibs.iam.authz.service.RoleWorkflow
import tech.zhenbei.unilibs.iam.tool.DataScopeObligation
import tech.zhenbei.unilibs.iam.tool.ToolDecisionOutcome
import tech.zhenbei.unilibs.iam.tool.ToolDecisionRequest
import tech.zhenbei.unilibs.iam.tool.ToolDecisionResult
import tech.zhenbei.unilibs.iam.tool.ToolObligations
import tech.zhenbei.unilibs.iam.tool.ToolPolicyPort
import tech.zhenbei.unilibs.iam.tool.ToolPrincipal
import java.util.UUID

/**
 * 本地模式下 {@link ToolPrincipal} → {@code RoleWorkflow} 事实源的主体锚点：
 * `tenantId` / `subjectKey` 是既有 local 权限事实 API（{@code RoleWorkflow
 * .permissions(tenantId, subjectKey)} 等）的内部键（雪花 Long，只在本仓与
 * 宿主适配层内部流转，不出网）。
 *
 * <p>宿主实现 {@link LocalToolSubjectResolver} 时负责 uuid → subjectKey 的
 * 同型解析（宿主侧参考桥 {@code findIdentityIdByUuid}）。
 */
data class LocalToolSubject(
    val tenantId: Long?,
    val subjectKey: Long?
)

/**
 * 宿主扩展点：把 PEP 管线第①步产出的 {@link ToolPrincipal} 解析成本地
 * 权限事实的主体锚点。返回 {@code null} 表示主体不可解析（uuid 未落库、
 * 主体已删除等）——本地端口按<b>业务拒绝</b>处理
 *（DENY / {@code SUBJECT_UNRESOLVED}），绝不放行也绝不抛错。
 *
 * <p><b>两种失败必须分清（宿主实现 resolver 时）</b>：本接口只管「主体身份
 * 锚点」解析——<b>身份不可解析（uuid 未落库、主体已删除等）→ 返回
 * {@code null}</b>（→ DENY / {@code SUBJECT_UNRESOLVED}，可读业务拒绝，
 * 不是异常）；<b>权限/数据范围事实缺失</b>（事实源不可达等）属于
 * {@code RoleWorkflow} / {@code PermissionSource} 的 fail-closed 异常路径
 *（→ {@code PermissionSourceUnavailable} 原样上抛）——resolver 自身不得返回
 * {@code null} 冒充、也不得吞掉或代抛该异常语义。
 */
@JvmSuppressWildcards
fun interface LocalToolSubjectResolver {

    fun resolve(principal: ToolPrincipal): LocalToolSubject?
}

/**
 * `local` 模式的 PDP 判权端口实现：在进程内直接复用
 * 既有 {@link RoleWorkflow} 权限事实源，零新增事实通道、零行为退化。
 *
 * <p><b>decide 语义（fail-closed 钉死）</b>：
 * <ol>
 *   <li>{@link LocalToolSubjectResolver#resolve} 返回 {@code null} → 结构化
 *       业务拒绝：DENY / {@code SUBJECT_UNRESOLVED} / 最严兜底 obligations，
 *       {@link RoleWorkflow} 从未被触达；</li>
 *   <li>{@link RoleWorkflow#permissions} / {@link RoleWorkflow#effectiveDataScope}
 *       抛 {@link tech.zhenbei.unilibs.iam.authz.PermissionSourceUnavailable} →
 *       原样上抛，绝不吞掉后返回空权限集冒充「无权限」（事实源失效不是
 *       无权限——注意：正常的<b>空权限集</b>返回仍是合法的 DENY）；</li>
 *   <li>{@code request.requiredPermission != null} 且不在权限码集合 →
 *       DENY / {@code TOOL_PERMISSION_DENIED}——{@code null} 即「未要求权限」；
 *       非 null 的空白串是<b>无效权限码</b>（家族惯例：{@code LocalPermissionCatalog}
 *       拒收空白码，absence 一律用 null 表达），必然不在目录校验过的权限集合
 *       内 → 自然 DENY，绝不 fail-open；</li>
 *   <li>否则 ALLOW，obligations 按 {@link RoleWorkflow#effectiveDataScope}
 *       产出 data_scope 义务，subject 锚点取 {@link ToolPrincipal} 原值。</li>
 * </ol>
 *
 * <p><b>org 行级展开不在本端口做</b>：DEPT / DEPT_AND_SUB / CUSTOM 的
 * visible-subjects 展开归宿主经 {@code DataScopeSubjectResolver
 * .visibleSubjectUuids(...)} 完成（宿主侧即此用法），本义务只携带
 * scope + subject 锚点，{@code orgUuids} 恒为空集。
 *
 * <p><b>decisionId</b>：本地自生成 {@link UUID#randomUUID()}（随机 UUIDv4
 * 字符串）。家族 {@code unilibs-common} 有 {@code UuidUtils.generateV7()}，
 * 但本模块（unilibs-iam）不依赖 unilibs-common，故用 JDK 自带的随机 UUID，
 * 绝不产出雪花 Long；宿主要求 UUIDv7 时自行装配自定义 {@link ToolPolicyPort}，
 * starter 装配即 back-off 覆写。
 */
class LocalToolPolicyPort(
    private val workflow: RoleWorkflow,
    private val subjectKeys: LocalToolSubjectResolver
) : ToolPolicyPort {

    override fun decide(principal: ToolPrincipal, request: ToolDecisionRequest): ToolDecisionResult {
        val subject = subjectKeys.resolve(principal)
            ?: return deny("SUBJECT_UNRESOLVED", "Tool subject could not be resolved to a local identity")

        val permissions = workflow.permissions(subject.tenantId, subject.subjectKey)
        val required = request.requiredPermission
        // null 即「未要求权限」；非 null（含空白串）必须命中权限码集合——空白是
        // 无效码而非缺省，必然不在集合内 → DENY（fail-closed，与目录惯例一致）
        if (required != null && required !in permissions) {
            return deny("TOOL_PERMISSION_DENIED", "Required permission '$required' is not granted to the subject")
        }

        val scope = workflow.effectiveDataScope(subject.tenantId, subject.subjectKey)
        return ToolDecisionResult(
            decisionId = newDecisionId(),
            allowed = true,
            outcome = ToolDecisionOutcome.ALLOW,
            obligations = ToolObligations(
                DataScopeObligation(
                    scope,
                    principal.membershipUuid,
                    principal.identityUuid,
                    orgUuids = emptySet()
                ),
                maskFields = emptySet(),
                maxRows = null
            )
        )
    }

    private fun deny(reasonCode: String, reasonMessage: String): ToolDecisionResult = ToolDecisionResult(
        decisionId = newDecisionId(),
        allowed = false,
        outcome = ToolDecisionOutcome.DENY,
        reasonCode = reasonCode,
        reasonMessage = reasonMessage,
        obligations = ToolObligations.strictest()
    )

    private fun newDecisionId(): String = UUID.randomUUID().toString()
}
