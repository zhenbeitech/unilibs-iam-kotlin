package tech.zhenbei.unilibs.iam.tck

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.iam.authn.CredentialIssuer
import tech.zhenbei.unilibs.iam.authn.InvalidCredentialException
import tech.zhenbei.unilibs.iam.authn.IssuedCredential
import tech.zhenbei.unilibs.iam.ref.TenantRef
import tech.zhenbei.unilibs.iam.subject.MembershipRef

/**
 * [CredentialIssuer] 契约测试基类（TCK）——
 * authenticate/refresh/revoke 生命周期、assumeMembership 越权拒绝。
 *
 * 执行位：local 引擎在 starter 内进程内实例化跑；外部 IAM 模式经适配器对真实服务端跑
 * （服务级）。fixture 由实现方供给：有效/无效断言（须预置密码等真实凭证）与
 * 「同主体的另一 membership」「他人 membership」两组切换目标。
 *
 * 2026-10-28 自 Java 逐字转写 Kotlin：abstract 方法形态不变，Java/Kotlin 宿主子类
 * 的覆写语法与可见性（protected）保持一致。
 */
abstract class CredentialIssuerContract {

    protected abstract fun issuer(): CredentialIssuer

    /**
     * 认证断言的解析作用域租户。
     */
    protected abstract fun tenant(): TenantRef

    /**
     * 已预置有效凭证（密码正确、主体 active）的断言。
     */
    protected abstract fun validAssertion(): CredentialIssuer.CredentialAssertion

    /**
     * 无效断言（secret 错误或 principal 不存在——须真实走一遍认证路径）。
     */
    protected abstract fun invalidAssertion(): CredentialIssuer.CredentialAssertion

    /**
     * 已认证 token 主体的**另一** membership（合法切换目标）。
     */
    protected abstract fun ownMembership(authenticatedToken: String): MembershipRef

    /**
     * 已认证 token 主体**不持有**的 membership（越权切换目标）。
     */
    protected abstract fun foreignMembership(authenticatedToken: String): MembershipRef

    @Test
    fun authenticateIssuesCredential() {
        val issued: IssuedCredential = issuer().authenticate(tenant(), validAssertion())

        assertThat(issued.token()).`as`("认证成功必须签发凭证句柄").isNotBlank()
    }

    @Test
    fun invalidAssertionFailsWithTypeedException() {
        assertThatThrownBy { issuer().authenticate(tenant(), invalidAssertion()) }
            .`as`("无效断言（错密钥/不存在主体）必须抛 InvalidCredentialException（401 语义）")
            .isInstanceOf(InvalidCredentialException::class.java)
    }

    @Test
    fun refreshIssuesUsableCredential() {
        val issued: IssuedCredential = issuer().authenticate(tenant(), validAssertion())
        val refreshToken = issued.refreshToken()
        assumeTrue(
            refreshToken != null,
            "实现未签发 refresh token（刷新面声明缺席）——分支跳过，非假绿"
        )

        val refreshed: IssuedCredential = issuer().refresh(refreshToken!!)

        assertThat(refreshed.token()).`as`("refresh 必须返回可用凭证句柄").isNotBlank()
    }

    @Test
    fun revokeIsIdempotentAndKillsSession() {
        val issued: IssuedCredential = issuer().authenticate(tenant(), validAssertion())
        issuer().revoke(issued.token())
        assertThatCode { issuer().revoke(issued.token()) }
            .`as`("重复 revoke 必须幂等（不报错，契约要求）")
            .doesNotThrowAnyException()
        val refreshToken = issued.refreshToken()
        assumeTrue(
            refreshToken != null,
            "实现未签发 refresh token（刷新面声明缺席）——分支跳过，非假绿"
        )

        assertThatThrownBy { issuer().refresh(refreshToken!!) }
            .`as`("吊销后旧 refresh token 必须失效（会话整体失效语义）并抛 InvalidCredentialException")
            .isInstanceOf(InvalidCredentialException::class.java)
    }

    @Test
    fun assumeMembershipSwapsContextToken() {
        val issued: IssuedCredential = issuer().authenticate(tenant(), validAssertion())

        val switched: IssuedCredential =
            issuer().assumeMembership(ownMembership(issued.token()), issued.token())

        assertThat(switched.token())
            .`as`("assumeMembership 必须签发目标 membership 上下文的新凭证")
            .isNotBlank()
    }

    @Test
    fun assumeMembershipRejectsForeignTarget() {
        val issued: IssuedCredential = issuer().authenticate(tenant(), validAssertion())

        assertThatThrownBy { issuer().assumeMembership(foreignMembership(issued.token()), issued.token()) }
            .`as`("assumeMembership 目标非本主体 membership 必须拒绝（越权）——不得静默签发")
            .isInstanceOf(RuntimeException::class.java)
    }
}
