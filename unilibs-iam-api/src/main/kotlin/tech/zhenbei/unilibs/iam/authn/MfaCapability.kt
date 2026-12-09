package tech.zhenbei.unilibs.iam.authn

import tech.zhenbei.unilibs.iam.capability.CapabilityNotSupportedException
import tech.zhenbei.unilibs.iam.context.AuthenticationContext

/**
 * MFA 可选能力（L0）。自门面
 * {@code AuthnService} default 方法组（setupMfa/enableMfa/disableMfa/verifyMfa，
 * local 独有）迁出中立化：操作对象从 {@code LoginUserContext} 改 L0 芯
 * {@link AuthenticationContext}。TOTP/SMS/EMAIL 等值集两侧实现已一致
 * （server {@code MfaTypeEnum}）。
 *
 * <p>装配纪律：capability bean 在位缺省实现
 * （{@code supported()=false}）为统一形态，探测永远走 {@link #supported()}，
 * 不使用 bean 缺席 + {@code ObjectProvider}。核心端口零可选方法，本接口是独立
 * capability 席位。
 */
@JvmSuppressWildcards
interface MfaCapability {

    /**
     * 能力探测：调用方必须先探测后使用；{@code false} = 本引擎/形态未实现，
     * 调用方降级（登录面不出现 MFA 步骤）。
     */
    fun supported(): Boolean = false

    /**
     * 发起 MFA 登记：生成密钥（暂存但<b>未启用</b>），返回登记物料。
     *
     * @throws CapabilityNotSupportedException 未支持模式（探测与调用的竞态防御）
     */
    fun setup(ctx: AuthenticationContext): MfaEnrollment =
        throw CapabilityNotSupportedException(MfaCapability::class.java)

    /**
     * 确认启用：以认证器动态码确认密钥在位后生效（启用前 setup 物料不生效）。
     *
     * @throws CapabilityNotSupportedException 未支持模式
     * @throws InvalidCredentialException      动态码不符/登记态不存在/已启用
     */
    fun enable(code: String, ctx: AuthenticationContext) {
        throw CapabilityNotSupportedException(MfaCapability::class.java)
    }

    /**
     * 解除 MFA（需动态码确认）。
     *
     * @throws CapabilityNotSupportedException 未支持模式
     * @throws InvalidCredentialException      动态码不符/未启用
     */
    fun disable(code: String, ctx: AuthenticationContext) {
        throw CapabilityNotSupportedException(MfaCapability::class.java)
    }

    /**
     * MFA 挑战验证：登录返回挑战态后，用认证器动态码换取完整会话凭证。
     *
     * @param mfaToken 挑战句柄（{@code authenticate} 返回的挑战态凭证 token，
     *                 一次性防重放）
     *
     * @throws CapabilityNotSupportedException 未支持模式
     * @throws InvalidCredentialException      挑战句柄过期/已消费/动态码不符
     */
    fun verifyChallenge(mfaToken: String, code: String): IssuedCredential =
        throw CapabilityNotSupportedException(MfaCapability::class.java)
}
