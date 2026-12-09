package tech.zhenbei.unilibs.iam.audit

import com.fasterxml.jackson.annotation.JsonCreator
import tech.zhenbei.unilibs.iam.ref.TenantRef
import java.beans.ConstructorProperties
import java.time.Instant

/**
 * 审计事件（L0）：{principalRef, tenantRef, action, targetRef,
 * occurredAt, detail}。
 *
 * @param principalRef 行为主体引用：人类会话 = 主体 uuid；机器会话 = clientId
 *                     （机器 token 的 {@code sub=client_id}——机器主体无 SubjectRef，
 *                     故用开放字符串而非 SubjectRef）
 * @param tenant       事件租户归属；平台级事件（如平台超管跨租户查看）为 {@code null}
 * @param action       动作码（开放字符串，点分层惯例：{@code pii.reveal}、
 *                     {@code subject.merge} 等；值集注册归实现/宿主）
 * @param targetRef    目标资源引用（uuid）；无明确目标资源的事件（如登录成功）为
 *                     {@code null}
 * @param occurredAt   事件发生时刻（调用方提供；实现不得静默改写——留痕纪律）
 * @param detail       自由文本补充（可空）；结构化富化由实现落盘侧自行扩展
 */
@JvmSuppressWildcards
class AuditEvent @JsonCreator @ConstructorProperties(
    "principalRef", "tenant", "action", "targetRef", "occurredAt", "detail"
) constructor(
    val principalRef: String,
    val tenant: TenantRef?,
    val action: String,
    val targetRef: String?,
    val occurredAt: Instant,
    val detail: String?
) {

    fun principalRef(): String = principalRef
    fun tenant(): TenantRef? = tenant
    fun action(): String = action
    fun targetRef(): String? = targetRef
    fun occurredAt(): Instant = occurredAt
    fun detail(): String? = detail

    override fun equals(other: Any?): Boolean = other is AuditEvent &&
            principalRef == other.principalRef && tenant == other.tenant && action == other.action &&
            targetRef == other.targetRef && occurredAt == other.occurredAt && detail == other.detail

    override fun hashCode(): Int = arrayOf<Any?>(principalRef, tenant, action, targetRef, occurredAt, detail)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "AuditEvent[principalRef=$principalRef, tenant=$tenant, action=$action, targetRef=$targetRef, occurredAt=$occurredAt, detail=$detail]"
}
