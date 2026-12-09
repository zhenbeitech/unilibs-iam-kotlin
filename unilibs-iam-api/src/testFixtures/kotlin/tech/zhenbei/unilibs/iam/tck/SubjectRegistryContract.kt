package tech.zhenbei.unilibs.iam.tck

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.iam.ref.SpaceRef
import tech.zhenbei.unilibs.iam.ref.TenantRef
import tech.zhenbei.unilibs.iam.subject.Identifier
import tech.zhenbei.unilibs.iam.subject.IdentifierResolveResults
import tech.zhenbei.unilibs.iam.subject.SubjectDirectory
import tech.zhenbei.unilibs.iam.subject.SubjectDraft
import tech.zhenbei.unilibs.iam.subject.SubjectRegistration
import tech.zhenbei.unilibs.iam.subject.SubjectRegistry
import java.util.UUID

/**
 * [SubjectRegistry] 契约测试基类（TCK）——
 * register/resolve 幂等、merge 跨租户拒绝、retire 后 isActive=false。
 *
 * 执行位：local 引擎在 starter 内进程内实例化跑；外部 IAM 模式经适配器对真实服务端跑
 * （服务级）。实现方继承本类并提供 fixture（双租户/双空间 + 两个端口实例）。
 *
 * 声明缺席分支：外部 IAM 适配器对尚缺端点（如 merge）可覆写
 * [supportsMerge] 返回 `false` 声明缺席——对应测试以 JUnit assumption
 * 跳过（报告可见 skip，**不是**假绿）；缺席声明是显式契约行为，未声明即按全量
 * 契约锁死。
 *
 * 2026-10-28 自 Java 逐字转写 Kotlin：abstract/open 方法形态不变，Java/Kotlin 宿主
 * 子类的覆写语法与可见性（protected）保持一致。
 */
abstract class SubjectRegistryContract {

    protected abstract fun registry(): SubjectRegistry

    protected abstract fun directory(): SubjectDirectory

    /**
     * 第一租户/空间（注册与解析主作用域）。
     */
    protected abstract fun tenantA(): TenantRef

    protected abstract fun spaceA(): SpaceRef

    /**
     * 第二租户/空间（跨租户语义验证用，须与 A 真隔离）。
     */
    protected abstract fun tenantB(): TenantRef

    protected abstract fun spaceB(): SpaceRef

    /**
     * merge 能力缺席声明；缺省全量契约。
     */
    protected open fun supportsMerge(): Boolean = true

    /**
     * 生命周期写面（`retire`）缺席声明（外部 IAM 权威侧无终态执行面
     * 时声明缺席）；缺省全量契约。
     */
    protected open fun supportsRetire(): Boolean = true

    /**
     * 契约用标识形状钩子（L0 只承诺 `type: string` 三元组形状，
     * 具体值集是实现自由）。缺省 `username/tck` 中立形状；本地引擎标识类型
     * 值集受宿主枚举约束（如 local 引擎的 `IdentityIdentifierType`），实现方
     * 覆写本钩子换用自身值集内的类型——契约语义（幂等/解析/合并/注销）不随类型值变。
     */
    protected open fun tckIdentifier(value: String): Identifier = Identifier("username", value, "tck")

    @Test
    fun registerIsIdempotentForSameIdentifier() {
        val draft = draft("TCK 幂等主体")
        val first: SubjectRegistration = registry().register(tenantA(), spaceA(), draft)
        val second: SubjectRegistration = registry().register(tenantA(), spaceA(), draft)

        assertThat(first.created()).`as`("首次建档应新建（created=true）").isTrue()
        assertThat(second.subject())
                .`as`("同标识重复建档必须命中同一主体（幂等建档）")
            .isEqualTo(first.subject())
        assertThat(second.created()).`as`("重复建档不得重复建档（created=false）").isFalse()
    }

    @Test
    fun resolveHitsOnlyWithinMembershipScope() {
        val draft = draft("TCK 解析主体")
        val identifier = draft.identifiers()[0]
        val registration: SubjectRegistration = registry().register(tenantA(), spaceA(), draft)

        assertThat(registry().resolve(tenantA(), spaceA(), identifier))
            .`as`("注册租户/空间内解析应命中（主体存在且持该 membership）")
            .contains(registration.subject())
        assertThat(registry().resolve(tenantB(), spaceB(), identifier))
                .`as`("跨租户解析不得命中（resolve = 全局标识解析 + membership 过滤）")
            .isEmpty()
    }

    @Test
    fun resolveBatchKeepsOrderAndNullForMisses() {
        val hitDraft = draft("TCK 批量主体")
        val hit = hitDraft.identifiers()[0]
        val miss = tckIdentifier("tck-miss-${uniqueSuffix()}")
        val registration: SubjectRegistration = registry().register(tenantA(), spaceA(), hitDraft)

        val results: IdentifierResolveResults =
            registry().resolveBatch(tenantA(), spaceA(), listOf(hit, miss))

        assertThat(results.items()).`as`("resolveBatch 必须保持入参顺序且不丢条目").hasSize(2)
        assertThat(results.items()[0].subject()).`as`("命中项解析到注册主体")
            .isEqualTo(registration.subject())
        assertThat(results.items()[1].subject()).`as`("未命中项 subject 必须为 null（不丢入参）").isNull()
    }

    @Test
    fun mergeMustRejectCrossTenant() {
        assumeTrue(supportsMerge(), "merge 能力被适配器声明缺席——分支跳过，非假绿")
        val inA: SubjectRegistration = registry().register(tenantA(), spaceA(), draft("TCK 跨租户A"))
        val inB: SubjectRegistration = registry().register(tenantB(), spaceB(), draft("TCK 跨租户B"))

        assertThatThrownBy { registry().merge(inA.subject(), inB.subject()) }
            .`as`("跨租户 merge 必须永久拒绝（业务数据不跨租户合并）——不得静默成功")
            .isInstanceOf(RuntimeException::class.java)
    }

    @Test
    fun retireMarksSubjectInactive() {
        assumeTrue(supportsRetire(), "retire（生命周期写面）被适配器声明缺席——分支跳过，非假绿")
        val registration: SubjectRegistration = registry().register(tenantA(), spaceA(), draft("TCK 注销主体"))
        assertThat(directory().isActive(registration.subject()))
            .`as`("刚注册主体应处于 active").isTrue()

        registry().retire(registration.subject())

        assertThat(directory().isActive(registration.subject()))
                .`as`("retire（终态注销）后 isActive 必须为 false").isFalse()
    }

    @Test
    fun resolveMustFilterSpaceWithinSameTenant() {
        val draft = draft("space isolation")
        registry().register(tenantA(), spaceA(), draft)
        assertThat(registry().resolve(tenantA(), spaceB(), draft.identifiers().first())).isEmpty()
    }

    @Test
    fun mergedSourceCannotBeReactivated() {
        assumeTrue(supportsMerge() && supportsRetire())
        val into = registry().register(tenantA(), spaceA(), draft("merge into"))
        val from = registry().register(tenantA(), spaceA(), draft("merge from"))
        registry().merge(into.subject(), from.subject())
        assertThatThrownBy { registry().setActive(from.subject(), true) }
            .isInstanceOf(RuntimeException::class.java)
    }

    @Test
    fun retiredSubjectCannotBeReactivated() {
        assumeTrue(supportsRetire())
        val subject = registry().register(tenantA(), spaceA(), draft("retire terminal")).subject()
        registry().retire(subject)
        assertThatThrownBy { registry().setActive(subject, true) }
            .isInstanceOf(RuntimeException::class.java)
    }

    private fun draft(displayName: String): SubjectDraft =
        SubjectDraft(
            displayName,
            listOf(tckIdentifier("tck-${uniqueSuffix()}")),
            emptyMap()
        )

    companion object {
        private fun uniqueSuffix(): String = UUID.randomUUID().toString().substring(0, 8)
    }
}
