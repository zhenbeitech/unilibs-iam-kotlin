package tech.zhenbei.unilibs.iam.local.machine

import tech.zhenbei.unilibs.iam.authn.InvalidCredentialException
import tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork
import tech.zhenbei.unilibs.iam.machine.AgentLifecycleStatus
import java.util.function.Function
import java.util.function.Supplier

/** Local machine lifecycle. */
abstract class AbstractMachineIdentityService protected constructor(
    private val store: MachineIdentityStore,
    private val work: IamUnitOfWork,
) {
    fun transitionAgent(
        tenant: Long?,
        uuid: String?,
        owner: String?,
        target: AgentLifecycleStatus
    ): MachineIdentityStore.Agent =
        work.execute {
            val row = store.agent(uuid).filter { it.tenantId == tenant && (owner == null || owner == it.ownerUuid) }
                .orElseThrow { NoSuchElementException("Agent not found") }
            if (row.status != target) {
                require(row.status.canTransitionTo(target)) { "Agent terminal state cannot be changed" }
                check(store.changeAgent(row.id, row.status, target)) { "Agent lifecycle conflict" }
            }

            // Retry revocation even when the retirement itself has already committed.
            if (target == AgentLifecycleStatus.RETIRED && row.accountId != null) {
                revokeCarrierSessions(row.accountId)
            }

            MachineIdentityStore.Agent(row.id, row.uuid, row.tenantId, row.ownerUuid, row.accountId, target)
        }

    protected abstract fun revokeCarrierSessions(accountId: Long?)

    fun revokeAccount(tenant: Long?, uuid: String?) {
        work.execute {
            val row = ownedAccount(tenant, uuid)
            if (row.active) check(store.revokeAccount(row.id)) { "Account lifecycle conflict" }
            store.revokeSessions(row.clientId)
        }
    }

    fun rotateSecret(
        tenant: Long?,
        uuid: String?,
        secrets: Supplier<String>,
        digest: Function<String, String>
    ): String =
        work.execute {
            val row = ownedAccount(tenant, uuid)
            check(row.active) { "Revoked service account cannot rotate secret" }
            val secret = requireNotNull(secrets.get())
            store.replaceSecret(row.id, digest.apply(secret))
            secret
        }

    private fun ownedAccount(tenant: Long?, uuid: String?): MachineIdentityStore.Account =
        store.account(uuid).filter { it.tenantId == tenant }
            .orElseThrow { NoSuchElementException("Service account not found") }

    companion object {
        @JvmStatic
        fun authorize(
            secretMatches: Boolean,
            accountActive: Boolean,
            agents: Collection<AgentLifecycleStatus?>?
        ): Boolean {
            if (!secretMatches || !accountActive || agents == null || agents.any { it != AgentLifecycleStatus.ACTIVE })
                throw InvalidCredentialException("Invalid machine credentials or inactive identity")
            return agents.isNotEmpty()
        }
    }
}
