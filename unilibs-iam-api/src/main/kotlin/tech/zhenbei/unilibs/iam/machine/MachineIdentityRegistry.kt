package tech.zhenbei.unilibs.iam.machine

import tech.zhenbei.unilibs.iam.authn.InvalidCredentialException
import tech.zhenbei.unilibs.iam.authn.IssuedCredential
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import tech.zhenbei.unilibs.iam.ref.TenantRef

/**
 * 机器身份登记面（L0）——M2M 服务账号 + Agent 带登记变体。
 * 机器域是三方对齐度最高的域：机器 token 以
 * {@code sub=clientId} 寻址（{@code AuthenticationContext.MachinePrincipal}）。
 *
 * <p>{@code clientId} 是外部自然键，实现内部雪花主键不进本签名。
 * 非法请求（未知 uuid、终态迁出等）以业务异常拒绝（类型自定）。
 */
@JvmSuppressWildcards
interface MachineIdentityRegistry {

    /**
     * 建 M2M 服务账号：clientId 由服务端生成，secret 服务端生成，明文只在
     * {@link ServiceAccountSecret} 出现一次（服务端只存摘要，事后不可找回）。
     */
    fun createServiceAccount(tenant: TenantRef, draft: ServiceAccountDraft): ServiceAccountSecret

    /**
     * 按外部自然键读服务账号（secret 永不出现在读面）。
     */
    fun serviceAccount(clientId: String): ServiceAccountRecord

    /**
     * 吊销服务账号（终态不可逆）：吊销同批作废该账号全部机器会话（验签断流）。
     * 读面保留记录（{@code active=false}）。
     */
    fun revokeServiceAccount(uuid: String): ServiceAccountRecord

    /**
     * 轮换 secret：产出新明文（一次性出口），旧 secret 立即失效；既有机器会话
     * 不吊销（会话执法走 {@link #revokeServiceAccount}）。
     */
    fun rotateSecret(uuid: String): ServiceAccountSecret

    /**
     * 登记 Agent 身份（机器身份的带登记变体，归属 owner 主体）；登记即
     * {@link AgentLifecycleStatus#ACTIVE}（无审核态）。{@code draft} 可挂接机器载体
     * （serviceAccountUuid），挂接后该载体签发机器 token 按 Agent 状态 fail-closed，
     * 主体升级 {@code principal_type=agent}。
     */
    fun registerAgent(tenant: TenantRef, owner: SubjectRef, draft: AgentDraft): AgentRecord

    /**
     * Agent 生命周期迁移（状态机见 {@link AgentLifecycleStatus}）：非法迁出（终态
     * {@code RETIRED} → 任意态）拒绝；同值迁移 no-op 幂等。
     */
    fun updateAgentStatus(agentUuid: String, target: AgentLifecycleStatus): AgentRecord

    /**
     * 签发机器 token（M2M client_credentials 语义，{@code sub=clientId}）。
     *
     * @throws InvalidCredentialException clientId 未知、secret 不符或账号已吊销
     *                                    （401 语义，不得静默签发）
     */
    fun issueMachineToken(clientId: String, secret: String): IssuedCredential
}
