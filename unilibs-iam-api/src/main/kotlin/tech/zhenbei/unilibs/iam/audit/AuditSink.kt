package tech.zhenbei.unilibs.iam.audit

/**
 * 审计出口（L0）——「谁在何时对何资源做了何事」的
 * 通用留痕。引擎的关键动作（凭证签发/吊销、主体合并/注销、PII 揭示等）应经本出口留痕；
 * 宿主业务审计仍归宿主。
 *
 * <p>契约条款：对合法事件 {@link #record} 必须正常返回（实现内部失败自行兜底——
 * 同步重试/内部缓冲由实现取舍）。审计丢行比业务报错更危险，实现不得静默丢弃事件、
 * 不得改写事件字段（尤其 {@code occurredAt}）。
 */
@JvmSuppressWildcards
interface AuditSink {

    /**
     * 落一条审计事件。入参事件不可变（record），实现落盘时的富化（endpoint、查看人
     * 等上下文补全）不得反写调用方对象。
     */
    fun record(event: AuditEvent)
}
