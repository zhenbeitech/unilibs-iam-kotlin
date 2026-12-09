package tech.zhenbei.unilibs.iam.tck

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.iam.audit.AuditEvent
import tech.zhenbei.unilibs.iam.audit.AuditSink
import tech.zhenbei.unilibs.iam.ref.TenantRef
import java.time.Instant
import java.util.UUID

/**
 * [AuditSink] 契约测试基类（TCK）——
 * 合法事件必须被接受（正常返回）、最小事件（可空字段缺省）必须被接受、写入顺序保持。
 *
 * 执行位：local 引擎在 starter 内进程内实例化跑；外部 IAM 模式经适配器对真实服务端跑
 * （服务级）。适配器须暴露已落盘事件的只读视图（[captured]）。
 *
 * 2026-10-28 自 Java 逐字转写 Kotlin：abstract 方法形态不变，Java/Kotlin 宿主子类
 * 的覆写语法与可见性（protected）保持一致。
 */
abstract class AuditSinkContract {

    protected abstract fun sink(): AuditSink

    /**
     * 已落盘事件视图（顺序 = 写入序；测试间可能共享，断言只做包含/相对序）。
     */
    protected abstract fun captured(): List<AuditEvent>

    /**
     * 事件租户归属 fixture（无租户态的引擎可返回 null——平台级语义）。
     */
    protected abstract fun auditTenant(): TenantRef?

    @Test
    fun recordAcceptsWellFormedEvent() {
        val principal = "tck-principal-${suffix()}"
        val action = "tck.full-${suffix()}"
        val event = AuditEvent(
            principal, auditTenant(), action,
            "tck-target-${suffix()}", Instant.now(), "TCK 全量事件"
        )

        sink().record(event)

        assertThat(captured())
            .`as`("record 后事件必须落盘（captured 视图），principal 与 action 保真")
            .anySatisfy { e ->
                assertThat(e.principalRef()).isEqualTo(principal)
                assertThat(e.action()).isEqualTo(action)
            }
    }

    @Test
    fun recordToleratesMinimalEvent() {
        val minimal = AuditEvent(
            "tck-minimal-${suffix()}", null,
            "tck.minimal-${suffix()}", null, Instant.now(), null
        )

        assertThatCode { sink().record(minimal) }
            .`as`("最小事件（tenant/target/detail 缺省）必须被接受——审计不可因信息少而拒绝留痕")
            .doesNotThrowAnyException()
    }

    @Test
    fun recordPreservesOrder() {
        val firstAction = "tck.first-${suffix()}"
        val secondAction = "tck.second-${suffix()}"

        sink().record(AuditEvent("tck-p1-${suffix()}", auditTenant(), firstAction, null, Instant.now(), null))
        sink().record(AuditEvent("tck-p2-${suffix()}", auditTenant(), secondAction, null, Instant.now(), null))

        val actions = captured().map { it.action() }
        val firstIdx = actions.indexOf(firstAction)
        val secondIdx = actions.indexOf(secondAction)
        assertThat(firstIdx).`as`("事件 1 必须落盘").isGreaterThanOrEqualTo(0)
        assertThat(secondIdx).`as`("事件 2 必须落盘").isGreaterThanOrEqualTo(0)
        assertThat(firstIdx).`as`("写入顺序必须保持（先 1 后 2，留痕纪律）").isLessThan(secondIdx)
    }

    companion object {
        private fun suffix(): String = UUID.randomUUID().toString().substring(0, 8)
    }
}
