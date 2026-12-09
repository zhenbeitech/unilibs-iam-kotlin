package tech.zhenbei.unilibs.iam.tck

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.iam.authn.InvalidCredentialException
import tech.zhenbei.unilibs.iam.authn.IssuedCredential
import tech.zhenbei.unilibs.iam.machine.AgentDraft
import tech.zhenbei.unilibs.iam.machine.AgentLifecycleStatus
import tech.zhenbei.unilibs.iam.machine.AgentRecord
import tech.zhenbei.unilibs.iam.machine.MachineIdentityRegistry
import tech.zhenbei.unilibs.iam.machine.ServiceAccountDraft
import tech.zhenbei.unilibs.iam.machine.ServiceAccountRecord
import tech.zhenbei.unilibs.iam.machine.ServiceAccountSecret
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import tech.zhenbei.unilibs.iam.ref.TenantRef
import java.util.UUID

/**
 * [tech.zhenbei.unilibs.iam.machine.MachineIdentityRegistry] 契约测试基类
 * （TCK）——secret 一次性出口、轮换、吊销终态断流、
 * 机器 token 签发 fail-closed、Agent 状态机。
 *
 * 执行位：local 引擎在 starter 内进程内实例化跑；外部 IAM 模式经适配器对真实服务端跑
 * （服务级）。
 *
 * 2026-10-28 自 Java 逐字转写 Kotlin：abstract/open 方法形态不变，Java/Kotlin 宿主
 * 子类的覆写语法与可见性（protected）保持一致。
 */
abstract class MachineIdentityContract {

    protected abstract fun registry(): MachineIdentityRegistry

    protected abstract fun tenant(): TenantRef

    /**
     * Agent 归属主体（已建档，须真实存在）。
     */
    protected abstract fun agentOwner(): SubjectRef

    /**
     * 机器身份管理面缺席声明（服务账号/agent 管理端点未进引擎客户端面时
     * 覆写 false 声明缺席——契约分支整体以 assumption 跳过，报告可见 skip，非假绿）；
     * 缺省全量契约。
     */
    protected open fun supportsMachineAdminFace(): Boolean = true

    @Test
    fun serviceAccountSecretIsOneTimeExit() {
        assumeTrue(
            supportsMachineAdminFace(),
            "服务账号建档/读面被引擎声明缺席——分支跳过，非假绿"
        )
        val secret: ServiceAccountSecret = registry().createServiceAccount(
            tenant(),
            ServiceAccountDraft("TCK SA-${suffix()}", null)
        )

        assertThat(secret.clientSecret()).`as`("创建响应是明文 secret 的唯一出口，必须非空").isNotBlank()
        assertThat(secret.uuid()).`as`("一次性出口必须携带 uuid 键").isNotBlank()

        val record: ServiceAccountRecord = registry().serviceAccount(secret.clientId())
        assertThat(record.clientId()).`as`("clientId 外部自然键回读必须命中").isEqualTo(secret.clientId())
        assertThat(record.active()).`as`("新服务账号必须 active").isTrue()
        assertThat(record.uuid()).`as`("读面必须携带 uuid 键（与一次性出口一致）").isEqualTo(secret.uuid())
    }

    @Test
    fun rotateSecretIssuesNewOneTimeSecret() {
        assumeTrue(
            supportsMachineAdminFace(),
            "secret 轮换被引擎声明缺席——分支跳过，非假绿"
        )
        val first: ServiceAccountSecret = registry().createServiceAccount(
            tenant(),
            ServiceAccountDraft("TCK 轮换-${suffix()}", null)
        )

        val second: ServiceAccountSecret = registry().rotateSecret(first.uuid())

        assertThat(second.clientSecret()).`as`("轮换必须产出新明文 secret（一次性出口）").isNotBlank()
        assertThat(second.clientSecret()).`as`("轮换后的 secret 不得与旧 secret 相同")
            .isNotEqualTo(first.clientSecret())
        assertThat(second.clientId()).`as`("轮换不改 clientId（外部自然键恒定）").isEqualTo(first.clientId())
    }

    @Test
    fun revokeDeactivatesAccountAndBlocksTokenIssuance() {
        assumeTrue(
            supportsMachineAdminFace(),
            "吊销断流被引擎声明缺席——分支跳过，非假绿"
        )
        val secret: ServiceAccountSecret = registry().createServiceAccount(
            tenant(),
            ServiceAccountDraft("TCK 吊销-${suffix()}", null)
        )

        val revoked: ServiceAccountRecord = registry().revokeServiceAccount(secret.uuid())

        assertThat(revoked.active()).`as`("吊销返回记录必须可见 revoked 语义").isFalse()
        assertThat(registry().serviceAccount(secret.clientId()).active())
            .`as`("吊销后读面必须可见 active=false（吊销终态不可逆，记录保留）").isFalse()
        assertThatThrownBy { registry().issueMachineToken(secret.clientId(), secret.clientSecret()) }
            .`as`("吊销后签发机器 token 必须 fail-closed 抛 InvalidCredentialException（会话/签发断流）")
            .isInstanceOf(InvalidCredentialException::class.java)
    }

    @Test
    fun issueMachineTokenRejectsWrongSecret() {
        assumeTrue(
            supportsMachineAdminFace(),
            "机器 token 签发被引擎声明缺席——分支跳过，非假绿"
        )
        val secret: ServiceAccountSecret = registry().createServiceAccount(
            tenant(),
            ServiceAccountDraft("TCK 错密钥-${suffix()}", null)
        )

        assertThatThrownBy { registry().issueMachineToken(secret.clientId(), "tck-wrong-${suffix()}") }
            .`as`("secret 不符必须抛 InvalidCredentialException（401 语义，不得静默签发）")
            .isInstanceOf(InvalidCredentialException::class.java)

        val issued: IssuedCredential = registry().issueMachineToken(secret.clientId(), secret.clientSecret())
        assertThat(issued.token()).`as`("正确 secret 必须签发机器 token").isNotBlank()
    }

    @Test
    fun agentLifecycleFollowsStateMachine() {
        assumeTrue(
            supportsMachineAdminFace(),
            "Agent 状态机被引擎声明缺席——分支跳过，非假绿"
        )
        val agent: AgentRecord = registry().registerAgent(
            tenant(), agentOwner(),
            AgentDraft("TCK Agent-${suffix()}", null)
        )
        assertThat(agent.status()).`as`("登记即 active（无审核态）").isEqualTo(AgentLifecycleStatus.ACTIVE)

        assertThat(registry().updateAgentStatus(agent.uuid(), AgentLifecycleStatus.SUSPENDED).status())
            .`as`("active → suspended 必须合法").isEqualTo(AgentLifecycleStatus.SUSPENDED)
        assertThat(registry().updateAgentStatus(agent.uuid(), AgentLifecycleStatus.ACTIVE).status())
            .`as`("suspended → active 必须合法").isEqualTo(AgentLifecycleStatus.ACTIVE)
        assertThat(registry().updateAgentStatus(agent.uuid(), AgentLifecycleStatus.RETIRED).status())
            .`as`("非终态 → retired 必须合法").isEqualTo(AgentLifecycleStatus.RETIRED)

        assertThatThrownBy { registry().updateAgentStatus(agent.uuid(), AgentLifecycleStatus.ACTIVE) }
            .`as`("retired 终态不可逆：任何迁出必须拒绝——不得静默复活")
            .isInstanceOf(RuntimeException::class.java)
    }

    @Test
    fun sameValueStatusTransitionIsNoOp() {
        assumeTrue(
            supportsMachineAdminFace(),
            "同值迁移幂等被引擎声明缺席——分支跳过，非假绿"
        )
        val agent: AgentRecord = registry().registerAgent(
            tenant(), agentOwner(),
            AgentDraft("TCK 幂等态-${suffix()}", null)
        )

        assertThat(registry().updateAgentStatus(agent.uuid(), AgentLifecycleStatus.ACTIVE).status())
            .`as`("同值迁移视为 no-op（幂等，不报错）").isEqualTo(AgentLifecycleStatus.ACTIVE)
    }

    companion object {
        private fun suffix(): String = UUID.randomUUID().toString().substring(0, 8)
    }
}
