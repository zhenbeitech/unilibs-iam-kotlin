package tech.zhenbei.unilibs.iam.tck

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.iam.authz.PermissionSource
import tech.zhenbei.unilibs.iam.authz.PermissionSourceUnavailable
import tech.zhenbei.unilibs.iam.context.AuthenticationContext

/**
 * [PermissionSource] 契约测试基类（TCK）——
 * fail-closed：权限事实不可得 = 抛 [PermissionSourceUnavailable]（拒绝），
 * **不是**返回空集；空集只在事实可得且确无权限时合法。
 *
 * 执行位：local 引擎在 starter 内进程内实例化跑；外部 IAM 模式经适配器对真实服务端跑
 * （服务级）。
 *
 * 2026-10-28 自 Java 逐字转写 Kotlin：abstract/open 方法形态不变，Java/Kotlin 宿主
 * 子类的覆写语法与可见性（protected）保持一致。
 */
abstract class PermissionSourceContract {

    protected abstract fun source(): PermissionSource

    /**
     * 权限事实可得的上下文（fixture 已认证会话）。
     */
    protected abstract fun resolvableContext(): AuthenticationContext

    /**
     * 权限事实**不可得**的上下文（主体已删除/事实源对该主体不可达）。
     */
    protected abstract fun unresolvableContext(): AuthenticationContext

    @Test
    fun resolvableContextYieldsFacts() {
        val codes = source().permissionCodes(resolvableContext())
        assertThat(codes)
            .`as`("事实可得时 permissionCodes 必须返回集合（空集 = 合法「确无权限」判定）")
            .isNotNull()
        assertThat(source().dataScope(resolvableContext()))
            .`as`("事实可得时 dataScope 必须返回值（不可得走 fail-closed 异常）")
            .isNotNull()
    }

    @Test
    fun unresolvableSourceFailsClosed() {
        assertThatThrownBy { source().permissionCodes(unresolvableContext()) }
            .`as`(
                "fail-closed：permissionCodes 事实不可得必须抛 PermissionSourceUnavailable，" +
                    "不得返回空集冒充「无权限」"
            )
            .isInstanceOf(PermissionSourceUnavailable::class.java)
        assertThatThrownBy { source().dataScope(unresolvableContext()) }
            .`as`("fail-closed：dataScope 事实不可得同样必须抛 PermissionSourceUnavailable")
            .isInstanceOf(PermissionSourceUnavailable::class.java)
    }
}
