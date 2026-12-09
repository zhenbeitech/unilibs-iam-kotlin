package tech.zhenbei.unilibs.iam.subject

import tech.zhenbei.unilibs.iam.capability.CapabilityNotSupportedException

/**
 * PII 全号揭示可选能力（L0）。自门面包
 * {@code identity.api.capability.PhoneRevealCapability} 迁移升格，语义中立化：
 * 被查看对象族从宿主枚举（{@code PiiSubjectType}：STAFF/CUSTOMER/LEAD…）改为开放字符串，
 * 留痕归属从 {@code Long enterpriseId} 改 {@code TenantRef}；
 * 契约纪律原文保留（见下）。等保语义：两模式装配 local = 判权 + 留痕执行体、
 * 外部 IAM = 缺省实现（not-supported，调用方降级掩码展示）。
 *
 * <p>可选能力契约纪律：核心端口（{@code SubjectRegistry} 等）零新增方法——「缺省未实现」
 * 不污染核心契约；能力探测 = 本接口 {@link #supported()}，调用方必须先探测后使用。
 *
 * <p>异常契约（能力缺席三分法）：
 * <ul>
 *   <li>未支持模式抛 {@link CapabilityNotSupportedException}（类型化契约异常，禁止裸
 *       UnsupportedOperationException）——正常调用方经 {@link #supported()} 探测不会触达；</li>
 *   <li>能力在位但无权限抛 403 语义异常（实现自定义）——伪装成掩码会让调用方误判成功，
 *       必须显式报错。</li>
 * </ul>
 */
@JvmSuppressWildcards
interface PiiRevealCapability {

    /**
     * 能力探测：调用方必须先探测后使用；{@code false} = 本引擎/形态未实现，调用方降级
     * 掩码展示（静默降级是调用方义务，能力侧不代做）。
     */
    fun supported(): Boolean = false

    /**
     * 全号揭示：校权 + 留痕 + 回传原值（明文由调用方持有，能力不查询业务数据）。
     */
    fun reveal(event: PiiRevealEvent, plaintext: String): String =
        throw CapabilityNotSupportedException(PiiRevealCapability::class.java)
}
