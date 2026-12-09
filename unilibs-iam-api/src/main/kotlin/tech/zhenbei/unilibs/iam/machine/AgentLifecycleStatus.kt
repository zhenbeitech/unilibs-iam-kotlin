package tech.zhenbei.unilibs.iam.machine

/**
 * Agent 身份生命周期状态（L0）。与门面存量
 * {@code machine.api.domain.enums.AgentLifecycleStatus}（L1/L2 门面层）
 * 同值集——L0 端口不得 import 门面包（会破坏 L0 纯度），故在本域包落
 * 中立副本；两处值集若分叉以本类型为准（L0 是标准）。
 *
 * <p>状态机（动词 suspend/activate/retire）：
 * <ul>
 *   <li>active → suspended | retired；</li>
 *   <li>suspended → active | retired；</li>
 *   <li>retired 终态不可逆——任何迁出转换非法（拒绝）；同名登记行不复用。</li>
 * </ul>
 * 同值迁移视为 no-op（幂等，不报错）。登记即 active（无 pending 审核态）。
 */
@JvmSuppressWildcards
enum class AgentLifecycleStatus {

    ACTIVE,
    SUSPENDED,
    RETIRED;


    /**
     * 终态判定：retired 不可再迁出（「retire 终态不可逆」，与 Go kit
     * {@code MachineStatusRetired} 语义对齐）。
     */
    val isTerminal: Boolean
        get() = this == RETIRED


    /**
     * 状态机迁移合法性（active ⇄ suspended；任一非终态 → retired；终态恒不可迁）。
     * 同值迁移合法（no-op 语义由实现层短路）。
     */
    fun canTransitionTo(target: AgentLifecycleStatus): Boolean {
        if (isTerminal) {
            return false
        }
        return target == ACTIVE || target == SUSPENDED || target == RETIRED
    }
}
