package tech.zhenbei.unilibs.iam.local

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.iam.authn.InvalidCredentialException
import tech.zhenbei.unilibs.iam.authz.DataScope
import tech.zhenbei.unilibs.iam.authz.PermissionSourceUnavailable
import tech.zhenbei.unilibs.iam.authz.domain.RoleDefinition
import tech.zhenbei.unilibs.iam.local.authz.AbstractRoleService
import tech.zhenbei.unilibs.iam.local.authz.RoleStore
import tech.zhenbei.unilibs.iam.local.machine.AbstractMachineIdentityService
import tech.zhenbei.unilibs.iam.local.machine.MachineIdentityStore
import tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork
import tech.zhenbei.unilibs.iam.machine.AgentLifecycleStatus
import java.util.*

class WorkflowInvariantTest {
    private class Roles : RoleStore {
        val rows = mutableMapOf<Long?, RoleDefinition>()
        var assignments = listOf<Long>()
        override fun save(role: RoleDefinition): RoleDefinition = role.also { rows[it.id] = it }
        override fun findById(id: Long?): Optional<RoleDefinition> = Optional.ofNullable(rows[id])
        override fun assigned(tenantId: Long?, subjectKey: Long?): List<RoleDefinition> =
            assignments.map { rows.getValue(it) }

        override fun subjectBelongsTo(tenantId: Long?, subjectKey: Long?): Boolean = tenantId == 1L && subjectKey == 10L
        override fun replaceAssignments(tenantId: Long?, subjectKey: Long?, roleKeys: List<Long>) {
            assignments = roleKeys
        }
    }

    @Test
    fun `cross tenant assignment cannot replace existing roles`() {
        val rows = Roles().apply {
            assignments = listOf(1)
            save(RoleDefinition(1, "one", 1, "A", "app", setOf("read"), DataScope.SELF))
            save(RoleDefinition(2, "two", 2, "B", "app", setOf("write"), DataScope.ALL))
        }
        val workflow = object : AbstractRoleService(rows, IamUnitOfWork.DIRECT) {}
        assertThatThrownBy { workflow.assign(1, 10, listOf(1, 2)) }.isInstanceOf(NoSuchElementException::class.java)
        assertThat(rows.assignments).containsExactly(1L)
        workflow.assign(1, 10, listOf(1, 1))
        assertThat(rows.assignments).containsExactly(1L)
        assertThat(workflow.permissions(1, 10)).containsExactly("read")
    }

    @Test
    fun `empty roles never grant all data`() {
        val workflow = object : AbstractRoleService(Roles(), IamUnitOfWork.DIRECT) {}
        assertThatThrownBy { workflow.effectiveDataScope(1, 10) }.isInstanceOf(PermissionSourceUnavailable::class.java)
    }

    @Test
    fun `custom and self cannot collapse into an ordinal`() {
        assertThatThrownBy { DataScope.mostPermissive(listOf(DataScope.CUSTOM, DataScope.SELF)) }
            .isInstanceOf(PermissionSourceUnavailable::class.java)
    }

    private class Machines : MachineIdentityStore {
        var row = MachineIdentityStore.Agent(1, "agent", 1, "owner", 2, AgentLifecycleStatus.RETIRED)
        var cas = true
        override fun account(uuid: String?): Optional<MachineIdentityStore.Account> =
            Optional.of(MachineIdentityStore.Account(2, "carrier", 1, "client", false))

        override fun agent(uuid: String?): Optional<MachineIdentityStore.Agent> = Optional.of(row)
        override fun changeAgent(id: Long?, expected: AgentLifecycleStatus, target: AgentLifecycleStatus): Boolean = cas
        override fun revokeAccount(id: Long?): Boolean = true
        override fun replaceSecret(id: Long?, digest: String?) {
            error("Revoked account cannot write a secret")
        }

        override fun revokeSessions(clientId: String?) = Unit
    }

    @Test
    fun `terminal states and CAS failures cannot become success`() {
        val rows = Machines()
        val workflow = object : AbstractMachineIdentityService(rows, IamUnitOfWork.DIRECT) {
            override fun revokeCarrierSessions(accountId: Long?) = Unit
        }
        assertThatThrownBy { workflow.transitionAgent(1, "agent", "owner", AgentLifecycleStatus.ACTIVE) }
            .isInstanceOf(IllegalArgumentException::class.java)
        rows.row = rows.row.copy(status = AgentLifecycleStatus.ACTIVE)
        rows.cas = false
        assertThatThrownBy { workflow.transitionAgent(1, "agent", "owner", AgentLifecycleStatus.RETIRED) }
            .isInstanceOf(IllegalStateException::class.java)
        assertThatThrownBy { workflow.transitionAgent(2, "agent", "owner", AgentLifecycleStatus.RETIRED) }
            .isInstanceOf(NoSuchElementException::class.java)
        assertThatThrownBy { workflow.rotateSecret(1, "carrier", { "secret" }, { "digest" }) }
            .isInstanceOf(IllegalStateException::class.java)
    }

    @Test
    fun `unknown and suspended machine states cannot authorize tokens`() {
        assertThatThrownBy {
            AbstractMachineIdentityService.authorize(
                true,
                true,
                listOf(AgentLifecycleStatus.SUSPENDED)
            )
        }
            .isInstanceOf(InvalidCredentialException::class.java)
        assertThatThrownBy { AbstractMachineIdentityService.authorize(true, true, listOf(null)) }
            .isInstanceOf(InvalidCredentialException::class.java)
        assertThat(AbstractMachineIdentityService.authorize(true, true, emptyList())).isFalse()
        assertThat(AbstractMachineIdentityService.authorize(true, true, listOf(AgentLifecycleStatus.ACTIVE))).isTrue()
    }
}
