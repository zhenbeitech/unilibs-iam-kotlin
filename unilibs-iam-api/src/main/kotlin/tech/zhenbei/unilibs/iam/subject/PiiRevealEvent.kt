package tech.zhenbei.unilibs.iam.subject

import com.fasterxml.jackson.annotation.JsonCreator
import tech.zhenbei.unilibs.iam.ref.TenantRef
import java.beans.ConstructorProperties

/**
 * PII 全号揭示留痕事件（L0，{@link PiiRevealCapability} 的事件形状；自
 * {@code identity.api.capability.PhoneRevealEvent} 中立化迁入）——
 * 等保留痕四要素中「看了谁的什么」的三段：{@code subjectType + subjectUuid} 定位被查看
 * 对象，{@code field} 标识被查看字段（如 {@code phone_number}）。
 *
 * <p>中立化（相对门面存量）：{@code subjectType} 为开放字符串——宿主对象族
 * （staff/customer/lead…）是 L1 注册值，不进 L0 枚举；归属从
 * {@code Long enterpriseId} 改 {@link TenantRef}（uuid-only + tenant 一等词）。
 *
 * <p>endpoint（http_method/path）与查看人由能力实现侧从请求/登录上下文补全，调用方
 * 不必传——契约保持最小。
 */
@JvmSuppressWildcards
class PiiRevealEvent @JsonCreator @ConstructorProperties("subjectType", "subjectUuid", "field", "tenant") constructor(
    val subjectType: String,
    val subjectUuid: String,
    val field: String,
    val tenant: TenantRef?
) {

    /**
     * 兼容三参形态：不指定租户归属（实现侧回落登录上下文；平台超管跨租户查看时
     * 必须用四参形态显式传入被查看租户，否则按租户审计检索会漏行）。
     */
    constructor(subjectType: String, subjectUuid: String, field: String) :
            this(subjectType, subjectUuid, field, null)


    fun subjectType(): String = subjectType
    fun subjectUuid(): String = subjectUuid
    fun field(): String = field
    fun tenant(): TenantRef? = tenant

    override fun equals(other: Any?): Boolean = other is PiiRevealEvent &&
            subjectType == other.subjectType && subjectUuid == other.subjectUuid && field == other.field &&
            tenant == other.tenant

    override fun hashCode(): Int = arrayOf<Any?>(subjectType, subjectUuid, field, tenant)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "PiiRevealEvent[subjectType=$subjectType, subjectUuid=$subjectUuid, field=$field, tenant=$tenant]"
}
