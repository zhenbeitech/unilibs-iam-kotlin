package tech.zhenbei.unilibs.iam.local.tool

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.kotlin.any
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.whenever
import tech.zhenbei.unilibs.iam.authz.DataScope
import tech.zhenbei.unilibs.iam.authz.PermissionSourceUnavailable
import tech.zhenbei.unilibs.iam.authz.service.RoleWorkflow
import tech.zhenbei.unilibs.iam.tool.ToolCallerType
import tech.zhenbei.unilibs.iam.tool.ToolDecisionOutcome
import tech.zhenbei.unilibs.iam.tool.ToolDecisionRequest
import tech.zhenbei.unilibs.iam.tool.ToolManifest
import tech.zhenbei.unilibs.iam.tool.ToolManifestPublishResult
import tech.zhenbei.unilibs.iam.tool.ToolObligations
import tech.zhenbei.unilibs.iam.tool.ToolPrincipal
import tech.zhenbei.unilibs.iam.tool.ToolProviderType
import java.util.UUID

/**
 * 本地 PDP 判权端口契约：subject 解析失败与事实源失效两条 fail-closed 路径
 * 各自钉死，其余按权限码集合与 effectiveDataScope 常规裁决。
 */
class LocalToolPolicyPortTest {

    companion object {

        private fun principal(
            membershipUuid: String? = "membership-1",
            identityUuid: String? = "identity-1"
        ): ToolPrincipal = ToolPrincipal(
            tenantCode = "tenant-1",
            membershipUuid = membershipUuid,
            identityUuid = identityUuid,
            agentUuid = null,
            callerType = ToolCallerType.HUMAN,
            delegationMode = null,
            autonomyLevel = null,
            callerClientId = null,
            clientTrustLevel = null,
            entryChannel = null,
            credentialFingerprint = "fingerprint-sha256",
            actChainJson = null
        )

        private fun workflow(
            permissions: Set<String> = emptySet(),
            dataScope: DataScope = DataScope.SELF
        ): RoleWorkflow = mock(RoleWorkflow::class.java).apply {
            whenever(permissions(any(), any())).thenReturn(permissions)
            whenever(effectiveDataScope(any(), any())).thenReturn(dataScope)
        }
    }

    @Test
    fun `unresolvable subject denies with subject unresolved`() {
        val source = workflow()
        val port = LocalToolPolicyPort(source, LocalToolSubjectResolver { null })

        val result = port.decide(principal(), ToolDecisionRequest("tool.lead.read"))

        assertThat(result.allowed).isFalse()
        assertThat(result.outcome).isEqualTo(ToolDecisionOutcome.DENY)
        assertThat(result.reasonCode).isEqualTo("SUBJECT_UNRESOLVED")
        assertThat(result.obligations).isEqualTo(ToolObligations.strictest())
        // decisionId 本地自生成，必须是可解析 UUID（绝不出现雪花 Long 形态）
        assertThat(UUID.fromString(result.decisionId)).isNotNull()
        // workflow 从未被触达：解析失败即结构化拒绝，不走事实源
        verifyNoInteractions(source)
    }

    @Test
    fun `facts unavailable propagates permission source unavailable`() {
        val source = mock(RoleWorkflow::class.java)
        doThrow(PermissionSourceUnavailable("facts are gone"))
            .whenever(source).permissions(any(), any())
        val port = LocalToolPolicyPort(
            source,
            LocalToolSubjectResolver { LocalToolSubject(1L, 10L) }
        )

        assertThatThrownBy { port.decide(principal(), ToolDecisionRequest("tool.lead.read")) }
            .isInstanceOf(PermissionSourceUnavailable::class.java)
    }

    @Test
    fun `data scope facts unavailable propagates permission source unavailable`() {
        val source = mock(RoleWorkflow::class.java)
        whenever(source.permissions(any(), any())).thenReturn(setOf("lead:read"))
        doThrow(PermissionSourceUnavailable("data scope facts are gone"))
            .whenever(source).effectiveDataScope(any(), any())
        val port = LocalToolPolicyPort(
            source,
            LocalToolSubjectResolver { LocalToolSubject(1L, 10L) }
        )

        assertThatThrownBy { port.decide(principal(), ToolDecisionRequest("tool.lead.read", "lead:read")) }
            .isInstanceOf(PermissionSourceUnavailable::class.java)
    }

    @Test
    fun `missing permission denies with tool permission denied`() {
        val port = LocalToolPolicyPort(
            workflow(permissions = setOf("lead:read")),
            LocalToolSubjectResolver { LocalToolSubject(1L, 10L) }
        )

        val result = port.decide(principal(), ToolDecisionRequest("tool.lead.write", "lead:write"))

        assertThat(result.allowed).isFalse()
        assertThat(result.outcome).isEqualTo(ToolDecisionOutcome.DENY)
        assertThat(result.reasonCode).isEqualTo("TOOL_PERMISSION_DENIED")
    }

    @Test
    fun `blank required permission is denied`() {
        val port = LocalToolPolicyPort(
            workflow(permissions = setOf("lead:read")),
            LocalToolSubjectResolver { LocalToolSubject(1L, 10L) }
        )

        val result = port.decide(principal(), ToolDecisionRequest("tool.lead.write", "   "))

        assertThat(result.allowed).isFalse()
        assertThat(result.outcome).isEqualTo(ToolDecisionOutcome.DENY)
        assertThat(result.reasonCode).isEqualTo("TOOL_PERMISSION_DENIED")
    }

    @Test
    fun `null required permission allows with data scope obligation`() {
        val port = LocalToolPolicyPort(
            workflow(permissions = setOf("lead:read"), dataScope = DataScope.DEPT_AND_SUB),
            LocalToolSubjectResolver { LocalToolSubject(1L, 10L) }
        )

        val result = port.decide(principal(), ToolDecisionRequest("tool.lead.list"))

        assertThat(result.allowed).isTrue()
        assertThat(result.outcome).isEqualTo(ToolDecisionOutcome.ALLOW)
        assertThat(result.reasonCode).isNull()
        assertThat(result.obligations.dataScope.scope).isEqualTo(DataScope.DEPT_AND_SUB)
        assertThat(result.obligations.dataScope.subjectMembershipUuid).isEqualTo("membership-1")
        assertThat(result.obligations.dataScope.subjectIdentityUuid).isEqualTo("identity-1")
        assertThat(result.obligations.dataScope.orgUuids).isEmpty()
        assertThat(result.obligations.maskFields).isEmpty()
        assertThat(result.obligations.maxRows).isNull()
    }

    @Test
    fun `self scope carries subject identity uuid`() {
        val port = LocalToolPolicyPort(
            workflow(dataScope = DataScope.SELF),
            LocalToolSubjectResolver { LocalToolSubject(1L, 10L) }
        )

        val result = port.decide(principal(), ToolDecisionRequest("tool.self.profile"))

        assertThat(result.allowed).isTrue()
        assertThat(result.obligations.dataScope.scope).isEqualTo(DataScope.SELF)
        assertThat(result.obligations.dataScope.subjectIdentityUuid).isNotBlank()
    }

    @Test
    fun `noop publisher returns default result`() {
        val manifest = ToolManifest(
            "provider",
            ToolProviderType.NATIVE_DUAL_MODE,
            "Provider",
            "https://provider.example"
        )

        val result = NoopToolManifestPublisher.publish(manifest)

        assertThat(result).isEqualTo(ToolManifestPublishResult())
        assertThat(result.providerUuid).isNull()
        assertThat(result.toolsCreated).isZero()
        assertThat(result.toolsUpdated).isZero()
        assertThat(result.toolsMarkedStale).isZero()
        assertThat(result.permissionsSynced).isZero()
        assertThat(result.manifestHash).isNull()
    }
}
