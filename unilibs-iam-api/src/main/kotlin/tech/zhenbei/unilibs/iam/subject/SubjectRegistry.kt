package tech.zhenbei.unilibs.iam.subject

import tech.zhenbei.unilibs.iam.ref.SpaceRef
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import tech.zhenbei.unilibs.iam.ref.TenantRef
import java.util.*

/**
 * 主体注册写面（L0）。语义基底：主体全局唯一、
 * 跨租户复用；{@code (tenant, space)} 维度建档成员关系（membership）。local 引擎的
 * 「identity 行即成员」是本模型的扁平化投影，适配成本 = 按行合成 membership 视图。
 *
 * <p>实现约束：uuid 键；实现内部 Long 雪花主键以 {@code internal*Id} 留在
 * 实现内，不进本签名。
 */
@JvmSuppressWildcards
interface SubjectRegistry {

    /** Optional capabilities of the actual runtime adapter; never infer support from a product name. */
    fun supports(operation: SubjectOperation): Boolean = false

    /**
     * 幂等建档：以 {@code draft.identifiers} 在
     * {@code (tenant, space)} 作用域内做幂等命中——任一标识命中即并入既有主体
     * （返回既有引用 + {@code created=false}），全不命中才新建（{@code created=true}）。
     */
    fun register(tenant: TenantRef, space: SpaceRef, draft: SubjectDraft): SubjectRegistration

    /**
     * 批量幂等建档：验证与本地持久化整批原子；远端投递失败保留已接受的持久任务并明确报告待同步。
     * 逐条套用 {@link #register} 语义，结果保持入参顺序。
     */
    fun registerBatch(tenant: TenantRef, space: SpaceRef, drafts: List<SubjectDraft>): List<SubjectRegistration>

    /**
     * 标识全局解析 + membership 过滤：命中 = 该标识的主体<b>且</b>持有该租户/空间成员关系。
     * 未命中返回 {@link Optional#empty()}（跨租户存在的同值标识不算命中）。
     */
    fun resolve(tenant: TenantRef, space: SpaceRef, identifier: Identifier): Optional<SubjectRef>

    /**
     * 批量解析：逐条套用 {@link #resolve} 语义；结果保持入参顺序，未命中项
     * {@code subject} 为 {@code null}（不丢入参）。
     */
    fun resolveBatch(tenant: TenantRef, space: SpaceRef, identifiers: List<Identifier>): IdentifierResolveResults

    /**
     * 追加标识（幂等：同 {@code (type, value, scopeRef)} 已存在即 no-op，不报错）。
     */
    fun linkIdentifier(subject: SubjectRef, identifier: Identifier)

    /**
     * 摘除标识。主体最后一个可登录标识被摘除后是否仍可存在由实现决定（可存在为
     * 纯档案主体）；标识不存在时 no-op（幂等，不报错）。
     */
    fun unlinkIdentifier(subject: SubjectRef, identifier: Identifier)

    /**
     * 主体的全部标识（无标识返回空集）。
     */
    fun identifiersOf(subject: SubjectRef): List<Identifier>

    /**
     * 同租户同空间内合并主体；<b>跨租户合并永久拒绝</b>（业务数据不跨租户
     * 合并，这是 L0 硬条款而非实现取舍）——实现必须抛异常拒绝（类型自定，TCK 仅锁
     * 「必须拒绝」）。合并语义：{@code from} 的标识与 profile 并入 {@code into}，
     * {@code from} 主体随后注销（终态，同 {@link #retire}）。
     */
    fun merge(into: SubjectRef, from: SubjectRef)

    /**
     * profile 增量补丁：键覆盖写，值为 {@code null} 删键；display 之外档案扩展的
     * 唯一写入口。
     */
    fun updateProfile(subject: SubjectRef, profilePatch: Map<String, String>)

    /**
     * 启停（可逆）：{@code false} = 禁用（会话验签可拒绝，主体可恢复）。
     * 终态注销走 {@link #retire}。
     */
    fun setActive(subject: SubjectRef, active: Boolean)

    /**
     * 终态注销（不可逆）：注销后 {@code isActive=false} 恒成立，实现必须拒绝复活
     * （{@code setActive(true)} 抛异常）。与 {@link #setActive} 的区别 = 可逆性。
     */
    fun retire(subject: SubjectRef)
}
