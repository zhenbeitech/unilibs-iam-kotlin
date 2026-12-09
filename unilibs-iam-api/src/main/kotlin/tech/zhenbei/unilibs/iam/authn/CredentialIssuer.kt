package tech.zhenbei.unilibs.iam.authn

import com.fasterxml.jackson.annotation.JsonCreator
import tech.zhenbei.unilibs.iam.ref.TenantRef
import tech.zhenbei.unilibs.iam.subject.MembershipRef
import java.beans.ConstructorProperties

/**
 * 凭证签发面（L0，「一发一验」的「发」）。标准只描述
 * 签发/刷新/吊销/切换语义，不透明会话、JWT、Redis 均为实现细节不进本端口。
 *
 * <p>L0 <b>不含</b>：login 的 tier 路由、多租户选择态（selectionToken）、渠道免密流程、
 * 会话列表/踢出——这些留在 L1 门面；存量
 * {@code AuthnService.selectEnterprise/switchEnterprise} 与 {@link #assumeMembership}
 * <b>同芯实现</b>：换发语义每引擎只实现一次，
 * 端口与门面入口都委托同一引擎芯（门面调用链字面穿过端口会被构造环与
 * {@link IssuedCredential} 贫形状挡死）。
 */
@JvmSuppressWildcards
interface CredentialIssuer {

    /**
     * 认证并签发凭证。
     *
     * @param tenantHint 租户提示（密码/SMS 等宿内断言的解析作用域）；
     *                   平台级无租户断言（如平台管理员登录）传 {@code null}
     * @param assertion  认证断言（密码/OTP/渠道 code 等，见 {@link CredentialAssertion}）
     *
     * @return 签发凭证；MFA 挑战态时本返回的 {@code token} 即挑战句柄，
     * 以 {@link MfaCapability#verifyChallenge} 换取完整凭证
     *
     * @throws InvalidCredentialException 断言无效（principal 不存在、secret 不符、
     *                                    主体已禁用等）——401 语义
     */
    fun authenticate(tenantHint: TenantRef?, assertion: CredentialAssertion): IssuedCredential

    /**
     * 刷新凭证。
     *
     * @throws InvalidCredentialException refresh token 无效/过期/已消费/会话已吊销
     */
    fun refresh(refreshToken: String): IssuedCredential

    /**
     * 凭当前凭证换取目标 membership 上下文的新凭证——「切换企业/空间」的本体
     * 操作，任何多租户引擎都有此能力（消灭 L1 各自发明的 switch 语义）。
     *
     * @param target       目标成员关系；必须是<b>当前 token 主体自己的</b> membership
     * @param currentToken 当前有效凭证句柄
     *
     * @return 目标 membership 上下文的新凭证
     *
     * @throws InvalidCredentialException currentToken 无效/已吊销
     * @throws RuntimeException           目标 membership 非当前主体所有（越权拒绝，
     *                                    不得静默签发；异常类型由实现自定）
     */
    fun assumeMembership(target: MembershipRef, currentToken: String): IssuedCredential

    /**
     * 吊销凭证：以 token 句柄定位其会话，会话内 access/refresh 一并失效（「登出」语义）。
     * 幂等：对已吊销句柄重复调用不报错。
     */
    fun revoke(tokenHandle: String)


    /**
     * 密码/OTP 等断言的中立形状；渠道断言（OAuth code 等）经 {@code connectorId} 携带
     * （渠道名不进 L0，连接器由 L1 注册）。
     *
     * @param method      认证手段
     * @param principal   主体断言键（登录标识值；具体 type 由实现的标识作用域解释）
     * @param secret      凭证值（密码/OTP 动态码）；无 secret 断言（QR_CONFIRM、
     *                    PASSWORDLESS 扫码等）为 {@code null}
     * @param connectorId 渠道连接器引用（SOCIAL 等渠道断言必传，其余 {@code null}）
     */
    @JvmSuppressWildcards
    data class CredentialAssertion @JsonCreator @ConstructorProperties(
        "method",
        "principal",
        "secret",
        "connectorId"
    ) constructor(
        val method: AuthenticationMethod,
        val principal: String,
        val secret: String?,
        val connectorId: String?
    ) {

        fun method(): AuthenticationMethod = method
        fun principal(): String = principal
        fun secret(): String? = secret
        fun connectorId(): String? = connectorId
    }
}
