package tech.zhenbei.unilibs.iam.subject

import tech.zhenbei.unilibs.iam.ref.SpaceRef
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import tech.zhenbei.unilibs.iam.ref.TenantRef


/**
 * 主体目录读面（L0）。存量 {@code StaffProfile/listStaffProfiles}
 * 族判 L1 富化，不进本端口。
 *
 * <p>分页裁决（2026-10-07 收口）：目录读面只签 {@code limit} 上限参数，
 * 不引入完整分页抽象；翻页与游标属 L1 门面/实现自由。
 */
@JvmSuppressWildcards
interface SubjectDirectory {

    /**
     * 列出租户/空间内主体摘要。
     *
     * @param limit      返回条数上限；{@code <= 0} = 不限量（2026-10-07 裁决）。
     *                   引擎可对超大值自行设内部上限（目录读面非取数契约）。
     * @param activeOnly {@code true} = 仅返回 active 主体
     */
    fun listBySpace(tenant: TenantRef, space: SpaceRef, activeOnly: Boolean, limit: Int): List<SubjectSummary>

    /**
     * 按引用批量取摘要；未命中的引用不在结果中（保持稀疏，不做占位）。
     */
    fun listByRefs(subjects: Collection<SubjectRef>): List<SubjectSummary>

    /**
     * 显示名投影（列表打标等轻量面）；未命中的引用不在结果 map 中。
     */
    fun displayNames(subjects: Collection<SubjectRef>): Map<SubjectRef, String>

    /**
     * 主体当前是否 active（禁用与终态注销均返回 {@code false}）。
     */
    fun isActive(subject: SubjectRef): Boolean

    /**
     * 主体的全部成员关系（跨租户，含禁用空间；无成员关系返回空集）——
     * 2026-10-07 收口裁决加入读面：芯不含 identifier 自然键投影，
     * L1 企业切换器据此列出同主体的全部可切换上下文并自行组装。
     */
    fun membershipsOf(subject: SubjectRef): List<MembershipRef>
}
