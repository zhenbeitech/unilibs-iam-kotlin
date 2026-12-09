package tech.zhenbei.unilibs.iam.tck

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.iam.authn.InvalidCredentialException
import tech.zhenbei.unilibs.iam.authn.PrincipalType
import tech.zhenbei.unilibs.iam.authn.TokenValidator
import tech.zhenbei.unilibs.iam.context.AuthenticationContext
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import tech.zhenbei.unilibs.iam.ref.TenantRef

/**
 * [TokenValidator] 契约测试基类（TCK）——
 * 伪造/过期/吊销 token 的 InvalidCredential、机器 token 的 principalType、
 * 芯不变量（humanRef 与 machinePrincipal 恰一非空）。
 *
 * 执行位：local 引擎在 starter 内进程内实例化跑；外部 IAM 模式经适配器对真实服务端跑
 * （服务级，经环境变量指向真实服务端）。
 *
 * 2026-10-28 自 Java 逐字转写 Kotlin：abstract/open 方法形态不变，Java/Kotlin 宿主
 * 子类的覆写语法与可见性（protected）保持一致。
 */
abstract class TokenValidatorContract {

    protected abstract fun validator(): TokenValidator

    /**
     * 新签发的有效人类 token（fixture 须真实走签发路径取得）。
     */
    protected abstract fun validHumanToken(): String

    /**
     * 伪造 token（签名/会话句柄不成立，格式可合法）。
     */
    protected abstract fun forgedToken(): String

    /**
     * 过期 token（fixture 须能造出——local 插过期会话行，外部 IAM 模式签短时效 token）。
     */
    protected abstract fun expiredToken(): String

    /**
     * 已吊销 token（先签发再经 `CredentialIssuer.revoke` 吊销）。
     */
    protected abstract fun revokedToken(): String

    /**
     * 有效人类 token 应解析到的主体引用。
     */
    protected abstract fun expectedSubject(): SubjectRef

    /**
     * 有效人类 token 应解析到的租户引用（uuid 可为降级形态，但引用须非 null）。
     */
    protected abstract fun expectedTenant(): TenantRef

    /**
     * 新签发的有效机器 token（fixture 经 `issueMachineToken` 取得）。
     */
    protected abstract fun validMachineToken(): String

    /**
     * 机器 token 面缺席声明（引擎无机器身份域时覆写 false）；缺省全量契约。
     */
    protected open fun supportsMachineTokens(): Boolean = true

    /**
     * 「过期 token」fixture 可得性声明（声明缺席的 fixture 面）：过期且
     * 签名有效的 token 只能由引擎内会话面/签发侧造出；对真 server 跑的服务级适配器
     * 无法从外部造出（签发密钥不在手），覆写 false 声明 fixture 缺席——分支以
     * assumption 跳过（报告可见 skip，非假绿），本地/进程内实现保持全量契约。
     */
    protected open fun supportsExpiredTokenFixture(): Boolean = true

    @Test
    fun validTokenResolvesToContextCore() {
        val ctx: AuthenticationContext = validator().validate(validHumanToken())

        assertThat(ctx.principalType()).`as`("人类 token 的 principalType 必须为 HUMAN")
            .isEqualTo(PrincipalType.HUMAN)
        assertThat(ctx.humanRef()).`as`("人类会话 humanRef 必须解析到主体").isEqualTo(expectedSubject())
        assertThat(ctx.machinePrincipal())
                .`as`("人类会话 machinePrincipal 必须为空（芯不变量：恰一非空）")
            .isNull()
        assertThat(ctx.tenant()).`as`("tenant 引用必须从凭证解析").isNotNull()
    }

    @Test
    fun forgedTokenFailsClosed() {
        assertThatThrownBy { validator().validate(forgedToken()) }
            .`as`("伪造 token 必须 fail-closed 抛 InvalidCredentialException——绝不返回降级芯")
            .isInstanceOf(InvalidCredentialException::class.java)
    }

    @Test
    fun expiredTokenFailsClosed() {
        assumeTrue(
            supportsExpiredTokenFixture(),
            "过期 token fixture 被适配器声明缺席——分支跳过，非假绿"
        )
        assertThatThrownBy { validator().validate(expiredToken()) }
            .`as`("过期 token 必须 fail-closed 抛 InvalidCredentialException")
            .isInstanceOf(InvalidCredentialException::class.java)
    }

    @Test
    fun revokedTokenFailsClosed() {
        assertThatThrownBy { validator().validate(revokedToken()) }
            .`as`("已吊销 token 必须 fail-closed 抛 InvalidCredentialException")
            .isInstanceOf(InvalidCredentialException::class.java)
    }

    @Test
    fun machineTokenCarriesMachinePrincipal() {
        assumeTrue(supportsMachineTokens(), "机器 token 面被引擎声明缺席——分支跳过，非假绿")

        val ctx: AuthenticationContext = validator().validate(validMachineToken())

        assertThat(ctx.principalType().isMachine)
            .`as`("机器 token 的 principalType 必须为机器语义（MACHINE/AGENT）").isTrue()
        assertThat(ctx.machinePrincipal())
                .`as`("机器会话必须携带 machinePrincipal（sub=clientId）").isNotNull()
        assertThat(ctx.machinePrincipal()!!.clientId()).`as`("machinePrincipal.clientId 不得为空").isNotBlank()
        assertThat(ctx.humanRef())
                .`as`("机器会话 humanRef 必须为空（芯不变量：恰一非空）").isNull()
    }
}
