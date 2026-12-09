package tech.zhenbei.unilibs.iam.local.machine

import tech.zhenbei.unilibs.iam.machine.AgentLifecycleStatus
import java.util.*

/** Storage port. Compare-and-set operations must report lifecycle conflicts. */
interface MachineIdentityStore {
    @JvmRecord
    data class Account(
        val id: Long?,
        val uuid: String?,
        val tenantId: Long?,
        val clientId: String?,
        val active: Boolean
    )

    @JvmRecord
    data class Agent(
        val id: Long?,
        val uuid: String?,
        val tenantId: Long?,
        val ownerUuid: String?,
        val accountId: Long?,
        val status: AgentLifecycleStatus
    )

    fun account(uuid: String?): Optional<Account>

    fun agent(uuid: String?): Optional<Agent>

    fun changeAgent(id: Long?, expected: AgentLifecycleStatus, target: AgentLifecycleStatus): Boolean

    fun revokeAccount(id: Long?): Boolean

    fun replaceSecret(id: Long?, digest: String?)

    fun revokeSessions(clientId: String?)
}
