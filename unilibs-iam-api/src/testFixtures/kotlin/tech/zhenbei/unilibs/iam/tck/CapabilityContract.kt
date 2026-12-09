package tech.zhenbei.unilibs.iam.tck

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Assumptions.assumeFalse
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.iam.authn.MfaCapability
import tech.zhenbei.unilibs.iam.authn.MfaEnrollment
import tech.zhenbei.unilibs.iam.capability.CapabilityNotSupportedException
import tech.zhenbei.unilibs.iam.context.AuthenticationContext
import tech.zhenbei.unilibs.iam.subject.MembershipProvisioning
import tech.zhenbei.unilibs.iam.subject.PiiRevealCapability
import tech.zhenbei.unilibs.iam.subject.PiiRevealEvent

/**
 * capability 面契约测试基类（TCK）——
 * `supported()=false` 时类型化异常（禁止裸 UnsupportedOperationException）、
 * 探测永不抛（静默降级语义的探测入口）、已支持模式 setup 产出登记物料。
 *
 * 静默降级语义（能力缺席三分法）：探测 false → 调用方降级（掩码/跳过）；误调
 * 能力方法必须响亮失败（[CapabilityNotSupportedException]），使「漏探
 * `supported()`」可被测试捕获而非静默劣化。能力在位但无权 → 403 语义
 * （实现自定义）；请求语义不可能 → 409 语义。
 *
 * 执行位：local 引擎在 starter 内进程内实例化跑；外部 IAM 模式经适配器对真实服务端跑
 * （服务级）。
 *
 * 2026-10-28 自 Java 逐字转写 Kotlin：abstract 方法形态不变，Java/Kotlin 宿主子类
 * 的覆写语法与可见性（protected）保持一致。
 */
abstract class CapabilityContract {

    protected abstract fun mfa(): MfaCapability

    protected abstract fun piiReveal(): PiiRevealCapability

    protected abstract fun membershipProvisioning(): MembershipProvisioning

    /**
     * MFA 操作样本上下文（fixture 已认证会话）。
     */
    protected abstract fun mfaContext(): AuthenticationContext

    /**
     * PII 揭示样本事件（字段值任意，走的是「未支持」分支）。
     */
    protected abstract fun piiEvent(): PiiRevealEvent

    @Test
    fun unsupportedMfaThrowsTypedException() {
        assumeFalse(mfa().supported(), "MFA 已支持——未支持分支跳过（由实现自身行为面覆盖）")

        assertThatThrownBy { mfa().setup(mfaContext()) }
            .`as`("未支持模式 setup 必须抛类型化异常——禁止裸 UnsupportedOperationException")
            .isInstanceOf(CapabilityNotSupportedException::class.java)
        assertThatThrownBy { mfa().enable("000000", mfaContext()) }
            .`as`("未支持模式 enable 必须抛类型化异常")
            .isInstanceOf(CapabilityNotSupportedException::class.java)
        assertThatThrownBy { mfa().disable("000000", mfaContext()) }
            .`as`("未支持模式 disable 必须抛类型化异常")
            .isInstanceOf(CapabilityNotSupportedException::class.java)
        assertThatThrownBy { mfa().verifyChallenge("tck-mfa-token", "000000") }
            .`as`("未支持模式 verifyChallenge 必须抛类型化异常")
            .isInstanceOf(CapabilityNotSupportedException::class.java)
    }

    @Test
    fun supportedMfaSetupProducesEnrollment() {
        assumeTrue(mfa().supported(), "MFA 能力缺席——happy path 分支跳过，非假绿")

        val enrollment: MfaEnrollment = mfa().setup(mfaContext())

        assertThat(enrollment).`as`("已支持模式 setup 必须产出登记物料").isNotNull()
        assertThat(enrollment.secret()).`as`("TOTP secret（Base32）必须非空").isNotBlank()
    }

    @Test
    fun unsupportedPiiRevealThrowsTypedException() {
        assumeFalse(piiReveal().supported(), "PII 揭示已支持——未支持分支跳过（由实现自身行为面覆盖）")

        assertThatThrownBy { piiReveal().reveal(piiEvent(), "13800000000") }
            .`as`("未支持模式 reveal 必须抛类型化异常（掩码降级由调用方在 supported()=false 分支自做）")
            .isInstanceOf(CapabilityNotSupportedException::class.java)
    }

    @Test
    fun capabilityProbeNeverThrows() {
        assertThatCode { mfa().supported() }.doesNotThrowAnyException()
        assertThatCode { piiReveal().supported() }.doesNotThrowAnyException()
        assertThatCode { membershipProvisioning().supported() }
            .`as`("能力探测（supported()）必须永不抛异常——探测是调用方降级决策的唯一入口")
            .doesNotThrowAnyException()
    }
}
