package tech.zhenbei.unilibs.iam.context

import com.fasterxml.jackson.annotation.JsonCreator
import tech.zhenbei.unilibs.iam.authn.PrincipalType
import tech.zhenbei.unilibs.iam.authz.DataScope
import tech.zhenbei.unilibs.iam.ref.SpaceRef
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import tech.zhenbei.unilibs.iam.ref.TenantRef
import java.beans.ConstructorProperties

/**
 * 逐请求认证上下文的 L0 芯。
 *
 * <p>由各引擎的验签/会话面产出（local：{@code LocalAuthnService} 签发时构造、
 * {@code LocalAuthnFilter} 随会话加载；外部 IAM：由适配层 JWT 过滤器
 * 从 claims 构造），宿主 {@code LoginUserContext} 经 {@code core()} 组合持有。
 * 下游守卫与判权切面只读本芯。
 *
 * <p>不变量：{@code humanRef} 与 {@code machinePrincipal} 恰一非空，且与
 * {@code principalType} 一致。芯只承诺 permissionCodes，不承诺角色列表。
 *
 * <p><b>uuid 可得性（现状）</b>：{@code humanRef} 携带全局
 * 主体 uuid（local 取身份行 uuid；外部 IAM 模式取 {@code identity_uuid} claim，缺失时拒绝人类认证，
 * 不以用户名替代）；tenant/space 当前为 code-anchored 降级引用（{@code TenantRef.byCode} 等工厂），
 * uuid 是否可得视服务端 claims 形状而定——消费方对 tenant/space 的 uuid 不得假设非空。
 */
@JvmSuppressWildcards
class AuthenticationContext @JsonCreator @ConstructorProperties(
    "humanRef", "machinePrincipal", "tenant", "space", "principalType", "permissionCodes", "dataScope"
) constructor(
    val humanRef: SubjectRef?,
    val machinePrincipal: MachinePrincipal?,
    val tenant: TenantRef?,
    val space: SpaceRef?,
    val principalType: PrincipalType,
    permissionCodes: Set<String>?,
    val dataScope: DataScope?
) {

    val permissionCodes: Set<String> = java.util.Set.copyOf(permissionCodes.orEmpty())


    fun humanRef(): SubjectRef? = humanRef
    fun machinePrincipal(): MachinePrincipal? = machinePrincipal
    fun tenant(): TenantRef? = tenant
    fun space(): SpaceRef? = space
    fun principalType(): PrincipalType = principalType
    fun permissionCodes(): Set<String> = permissionCodes
    fun dataScope(): DataScope? = dataScope

    override fun equals(other: Any?): Boolean = other is AuthenticationContext &&
            humanRef == other.humanRef && machinePrincipal == other.machinePrincipal && tenant == other.tenant &&
            space == other.space && principalType == other.principalType && permissionCodes == other.permissionCodes &&
            dataScope == other.dataScope

    override fun hashCode(): Int = arrayOf<Any?>(
        humanRef, machinePrincipal, tenant, space, principalType, permissionCodes, dataScope
    ).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "AuthenticationContext[humanRef=$humanRef, machinePrincipal=$machinePrincipal, tenant=$tenant, space=$space, principalType=$principalType, permissionCodes=$permissionCodes, dataScope=$dataScope]"


    /**
     * 机器主体（会话主体为 service account/agent 时）：
     * {@code clientId} = sub（机器 token 的 {@code sub=client_id}）；
     * {@code agentUuid} 为带登记变体的 agent 引用，非 agent 会话为 null。
     */
    @JvmSuppressWildcards
    data class MachinePrincipal @JsonCreator @ConstructorProperties("clientId", "agentUuid") constructor(
        val clientId: String,
        val agentUuid: String?
    ) {

        fun clientId(): String = clientId
        fun agentUuid(): String? = agentUuid
    }
}
