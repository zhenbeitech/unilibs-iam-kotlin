package tech.zhenbei.unilibs.iam.tool

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.iam.authz.DataScope
import tools.jackson.databind.ObjectMapper

/**
 * `tool` 包值对象与 Tool wire 映射：
 *
 * - `data_scope.type` 双端精准映射（见下映射用例）：wire 小写五词表逐一显式
 *   映射到本仓 `DataScope`，坑点 `dept_only` → `DataScope.DEPT`（远端服务端侧
 *   `DEPT_ONLY` 序列化为 `"dept_only"`，本仓 `DEPT` 序列化为 `"dept"`），
 *   禁止裸 `valueOf`；null/空白/未知（含大写形态）一律 fail-closed 兜底 SELF。
 * - obligations/remediation wire 键名照远端服务端 authorize 响应的
 *   snake_case 逐键显式映射。
 * - `ToolDecisionOutcome.fromWire` 精确匹配 5 个大写 wire 值，未知即抛
 *   （适配层边界 fail-loud，宽松匹配会掩盖两端词表漂移）。
 * - `ToolProviderType` 出网 JSON 一律小写 code（家族「枚举小写 code」惯例）。
 */
class ToolVOWireMappingTest {

    @Test
    fun fromWire_maps_dept_only_to_DEPT() {
        val obligation = DataScopeObligation.fromWire("dept_only", "m1", "i1", listOf("org-1"))
        assertThat(obligation.scope).isEqualTo(DataScope.DEPT)
        assertThat(obligation.orgUuids).containsExactly("org-1")
    }

    @Test
    fun fromWire_maps_all_five_wire_types() {
        assertThat(DataScopeObligation.fromWire("all", null, null, null).scope).isEqualTo(DataScope.ALL)
        assertThat(DataScopeObligation.fromWire("dept_and_sub", null, null, null).scope)
            .isEqualTo(DataScope.DEPT_AND_SUB)
        assertThat(DataScopeObligation.fromWire("custom", null, null, null).scope).isEqualTo(DataScope.CUSTOM)
        assertThat(DataScopeObligation.fromWire("self", null, null, null).scope).isEqualTo(DataScope.SELF)
        assertThat(DataScopeObligation.fromWire("dept_only", null, null, null).scope).isEqualTo(DataScope.DEPT)
    }

    @Test
    fun fromWire_falls_back_to_SELF_on_null_blank_unknown() {
        for (type in listOf<String?>(null, "  ", "nope")) {
            val obligation = DataScopeObligation.fromWire(type, "m1", "i1", listOf("org-1"))
            assertThat(obligation.scope).isEqualTo(DataScope.SELF)
            assertThat(obligation.orgUuids).isEmpty()
        }
        // ALL/SELF 语义下丢弃 orgUuids
        assertThat(DataScopeObligation.fromWire("all", "m1", "i1", listOf("org-1")).orgUuids).isEmpty()
        assertThat(DataScopeObligation.fromWire("self", "m1", "i1", listOf("org-1")).orgUuids).isEmpty()
        // DEPT/DEPT_AND_SUB/CUSTOM 保留 orgUuids
        assertThat(DataScopeObligation.fromWire("dept_only", "m1", "i1", listOf("org-1")).orgUuids)
            .containsExactly("org-1")
        assertThat(DataScopeObligation.fromWire("dept_and_sub", "m1", "i1", listOf("org-1")).orgUuids)
            .containsExactly("org-1")
        assertThat(DataScopeObligation.fromWire("custom", "m1", "i1", listOf("org-1")).orgUuids)
            .containsExactly("org-1")
    }

    @Test
    fun fromWire_is_case_sensitive_on_wire_type() {
        // wire 契约只有小写；宽松匹配会掩盖两端词表漂移
        val obligation = DataScopeObligation.fromWire("DEPT_ONLY", "m1", "i1", listOf("org-1"))
        assertThat(obligation.scope).isEqualTo(DataScope.SELF)
        assertThat(obligation.orgUuids).isEmpty()
    }

    @Test
    fun toolObligations_fromWire_parses_nested_shape() {
        val obligations = ToolObligations.fromWire(
            mapOf(
                "data_scope" to mapOf(
                    "type" to "dept_and_sub",
                    "subject_membership_uuid" to "m",
                    "subject_identity_uuid" to "i",
                    "org_uuids" to listOf("o1")
                ),
                "mask_fields" to listOf("Phone", "phone_number"),
                "max_rows" to 100L
            )
        )
        assertThat(obligations.dataScope.scope).isEqualTo(DataScope.DEPT_AND_SUB)
        assertThat(obligations.dataScope.subjectMembershipUuid).isEqualTo("m")
        assertThat(obligations.dataScope.subjectIdentityUuid).isEqualTo("i")
        assertThat(obligations.dataScope.orgUuids).containsExactly("o1")
        assertThat(obligations.maskFields).containsExactlyInAnyOrder("Phone", "phone_number")
        assertThat(obligations.maxRows).isEqualTo(100)
    }

    @Test
    fun toolObligations_fromWire_absent_is_strictest() {
        assertThat(ToolObligations.fromWire(null)).isEqualTo(ToolObligations.strictest())
        assertThat(ToolObligations.fromWire(emptyMap())).isEqualTo(ToolObligations.strictest())
        assertThat(ToolObligations.fromWire(mapOf("mask_fields" to listOf("phone"))))
            .isEqualTo(ToolObligations.strictest())
        assertThat(ToolObligations.strictest().dataScope.scope).isEqualTo(DataScope.SELF)
        assertThat(ToolObligations.strictest().dataScope.orgUuids).isEmpty()
        assertThat(ToolObligations.strictest().maskFields).isEmpty()
        assertThat(ToolObligations.strictest().maxRows).isNull()
    }

    @Test
    fun toolObligations_fromWire_throws_on_non_list_mask_fields() {
        // 非 null 且非 List 的 mask_fields 是 wire 契约破坏 → fail-loud（降级空集会
        // 静默关闭掩码义务 + ALLOW，fail-open 不可接受）；absent / null 键仍为空集
        for (bad in listOf<Any?>("phone", 42, mapOf("phone" to true))) {
            assertThatThrownBy {
                ToolObligations.fromWire(
                    mapOf("data_scope" to mapOf("type" to "self"), "mask_fields" to bad)
                )
            }.isInstanceOf(IllegalArgumentException::class.java)
        }
        assertThat(ToolObligations.fromWire(emptyMap()).maskFields).isEmpty()
        assertThat(
            ToolObligations.fromWire(
                mapOf<String, Any?>("data_scope" to mapOf("type" to "self"), "mask_fields" to null)
            ).maskFields
        ).isEmpty()
    }

    @Test
    fun toolObligations_fromWire_validates_mask_fields_before_data_scope_fallback() {
        // mask_fields 先于 data_scope 校验（与 TS 镜像同序）：data_scope 畸形 /
        // 缺失也不得让畸形 mask_fields 被 strictest() 兜底静默吞掉
        assertThatThrownBy {
            ToolObligations.fromWire(
                mapOf("data_scope" to "not-an-object", "mask_fields" to "a,b")
            )
        }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy {
            ToolObligations.fromWire(mapOf("mask_fields" to "a,b"))
        }.isInstanceOf(IllegalArgumentException::class.java)
        // 合法 List + 缺 data_scope 仍是 strictest() 兜底（既有钉死行为不变）
        assertThat(
            ToolObligations.fromWire(mapOf("mask_fields" to listOf("phone")))
        ).isEqualTo(ToolObligations.strictest())
    }

    @Test
    fun toolObligations_fromWire_ignores_invalid_max_rows() {
        // 非法 max_rows（字符串 / 负数 / 小数 / 超 Int 上界）一律视为未下发（null）；
        // 小数不得取整、超界不得经 toInt() 回绕
        assertThat(
            ToolObligations.fromWire(
                mapOf("data_scope" to mapOf("type" to "self"), "max_rows" to "100")
            ).maxRows
        ).isNull()
        assertThat(
            ToolObligations.fromWire(
                mapOf("data_scope" to mapOf("type" to "self"), "max_rows" to -1L)
            ).maxRows
        ).isNull()
        assertThat(
            ToolObligations.fromWire(
                mapOf("data_scope" to mapOf("type" to "self"), "max_rows" to 2.5)
            ).maxRows
        ).isNull()
        assertThat(
            ToolObligations.fromWire(
                mapOf("data_scope" to mapOf("type" to "self"), "max_rows" to Int.MAX_VALUE + 1L)
            ).maxRows
        ).isNull()
    }

    @Test
    fun toolObligations_fromWire_honors_zero_and_boundary_max_rows() {
        // 0 是合法上限（PDP 明示「返回空」，不再降级为未下发）；整数值 Double
        //（wire 2.0 形态）与 Int 上界仍接受——与 TS 镜像 Number.isInteger +
        // 0..Int.MAX_VALUE 同规则
        assertThat(
            ToolObligations.fromWire(
                mapOf("data_scope" to mapOf("type" to "self"), "max_rows" to 0)
            ).maxRows
        ).isEqualTo(0)
        assertThat(
            ToolObligations.fromWire(
                mapOf("data_scope" to mapOf("type" to "self"), "max_rows" to 2.0)
            ).maxRows
        ).isEqualTo(2)
        assertThat(
            ToolObligations.fromWire(
                mapOf("data_scope" to mapOf("type" to "self"), "max_rows" to Int.MAX_VALUE)
            ).maxRows
        ).isEqualTo(Int.MAX_VALUE)
    }

    @Test
    fun toolDecisionResult_allowed_must_match_outcome() {
        // 不变量：ALLOW 是唯一允许执行的裁决——allowed 必须严格等于
        // outcome == ALLOW，其余四态一律 allowed = false（构造即 fail-loud）
        assertThatThrownBy {
            ToolDecisionResult(
                decisionId = "decision-1",
                allowed = true,
                outcome = ToolDecisionOutcome.DENY,
                obligations = ToolObligations.strictest()
            )
        }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy {
            ToolDecisionResult(
                decisionId = "decision-2",
                allowed = false,
                outcome = ToolDecisionOutcome.ALLOW,
                obligations = ToolObligations.strictest()
            )
        }.isInstanceOf(IllegalArgumentException::class.java)
        // 合法组合：ALLOW ↔ true、DENY ↔ false
        assertThat(
            ToolDecisionResult(
                decisionId = "decision-3",
                allowed = true,
                outcome = ToolDecisionOutcome.ALLOW,
                obligations = ToolObligations.strictest()
            ).allowed
        ).isTrue()
        assertThat(
            ToolDecisionResult(
                decisionId = "decision-4",
                allowed = false,
                outcome = ToolDecisionOutcome.DENY,
                reasonCode = "TOOL_PERMISSION_DENIED",
                obligations = ToolObligations.strictest()
            ).allowed
        ).isFalse()
    }

    @Test
    fun toolRemediation_fromWire_maps_full_consent_and_approval() {
        // 远端服务端 authorize 响应的 remediation 对象全字段样例
        val remediation = ToolRemediation.fromWire(
            mapOf(
                "type" to "APPROVAL_REQUIRED",
                "approval_id" to "019b-approval-1",
                "approval_url" to "https://iam.example.com/approvals/019b-approval-1",
                "approver_routing" to "DEPT_LEADER",
                "sod_enforced" to true,
                "args_sha256" to "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                "consent_url" to "https://iam.example.com/consent/feishu",
                "provider_code" to "feishu",
                "retry_after_seconds" to 30
            )
        )
        assertThat(remediation).isNotNull
        assertThat(remediation?.type).isEqualTo("APPROVAL_REQUIRED")
        assertThat(remediation?.approvalId).isEqualTo("019b-approval-1")
        assertThat(remediation?.approvalUrl).isEqualTo("https://iam.example.com/approvals/019b-approval-1")
        assertThat(remediation?.approverRouting).isEqualTo("DEPT_LEADER")
        assertThat(remediation?.sodEnforced).isTrue
        assertThat(remediation?.argsSha256)
            .isEqualTo("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")
        assertThat(remediation?.consentUrl).isEqualTo("https://iam.example.com/consent/feishu")
        assertThat(remediation?.providerCode).isEqualTo("feishu")
        assertThat(remediation?.retryAfterSeconds).isEqualTo(30L)
        assertThat(ToolRemediation.fromWire(null)).isNull()
    }

    @Test
    fun toolDecisionOutcome_fromWire_maps_five_and_rejects_unknown() {
        assertThat(ToolDecisionOutcome.fromWire("ALLOW")).isEqualTo(ToolDecisionOutcome.ALLOW)
        assertThat(ToolDecisionOutcome.fromWire("DENY")).isEqualTo(ToolDecisionOutcome.DENY)
        assertThat(ToolDecisionOutcome.fromWire("APPROVAL_REQUIRED"))
            .isEqualTo(ToolDecisionOutcome.APPROVAL_REQUIRED)
        assertThat(ToolDecisionOutcome.fromWire("CONSENT_REQUIRED"))
            .isEqualTo(ToolDecisionOutcome.CONSENT_REQUIRED)
        assertThat(ToolDecisionOutcome.fromWire("BUDGET_EXCEEDED")).isEqualTo(ToolDecisionOutcome.BUDGET_EXCEEDED)
        assertThatThrownBy { ToolDecisionOutcome.fromWire("allow") }
            .isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { ToolDecisionOutcome.fromWire(null) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun toolProviderType_json_roundtrip_is_lowercase() {
        val mapper = ObjectMapper()

        assertThat(mapper.writeValueAsString(ToolProviderType.NATIVE_DUAL_MODE)).isEqualTo("\"native_dual_mode\"")

        assertThat(mapper.readValue("\"legacy_bridge\"", ToolProviderType::class.java))
            .isEqualTo(ToolProviderType.LEGACY_BRIDGE)
    }

    @Test
    fun dataScopeObligation_copies_and_defends_collections() {
        // 构造内 Set.copyOf 防御：入参集合传入后外部变更不影响内值
        val orgUuids = mutableSetOf("org-1")
        val obligation = DataScopeObligation(DataScope.DEPT, "m1", "i1", orgUuids)
        orgUuids.add("org-2")
        assertThat(obligation.orgUuids).containsExactly("org-1")
    }

    @Test
    fun toolPrincipal_callerAnchors_defaultNull_andTwelveFieldConstructionStillCompiles() {
        // 既有 12 字段位置形态零改动即可编译（追加字段带 = null 默认值的向后兼容证据）；
        // 两个新锚点缺省 null（不含调用方凭据锚点的存量构造方无需任何改动）
        val principal = ToolPrincipal(
            "tenant-1",
            "membership-1",
            "identity-1",
            null,
            ToolCallerType.HUMAN,
            null,
            null,
            "client-1",
            "trusted",
            "mcp",
            "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
            "[{\"act_as\":\"identity-1\"}]"
        )
        assertThat(principal.callerJti).isNull()
        assertThat(principal.callerApiKeyUuid).isNull()
    }

    @Test
    fun toolPrincipal_callerAnchors_equality_hashCode_toString() {
        val base = toolPrincipalFixture(callerJti = "jti-1", callerApiKeyUuid = "key-uuid-1")
        val same = toolPrincipalFixture(callerJti = "jti-1", callerApiKeyUuid = "key-uuid-1")
        val differentJti = toolPrincipalFixture(callerJti = "jti-2", callerApiKeyUuid = "key-uuid-1")
        val differentKeyUuid = toolPrincipalFixture(callerJti = "jti-1", callerApiKeyUuid = "key-uuid-2")

        // 同值相等 + hashCode 一致（data class 两新字段纳入相等语义）
        assertThat(base).isEqualTo(same)
        assertThat(base.hashCode()).isEqualTo(same.hashCode())
        // 仅一锚点不同即不等
        assertThat(base).isNotEqualTo(differentJti)
        assertThat(base).isNotEqualTo(differentKeyUuid)
        assertThat(base.hashCode()).isNotEqualTo(differentJti.hashCode())
        // toString 含两锚点值（仅标识符，无明文凭据）
        assertThat(base.toString()).contains("jti-1").contains("key-uuid-1")
    }

    /**
     * 14 字段全参命名构造 fixture（与 TS 镜像 tool-pep.ts 的 14 字段 ToolPrincipal 对齐）：
     * 既有 12 字段 + ruling 增补的 callerJti / callerApiKeyUuid 两个可空锚点。
     */
    private fun toolPrincipalFixture(callerJti: String? = null, callerApiKeyUuid: String? = null): ToolPrincipal =
        ToolPrincipal(
            tenantCode = "tenant-1",
            membershipUuid = "membership-1",
            identityUuid = "identity-1",
            agentUuid = null,
            callerType = ToolCallerType.AGENT_DELEGATED,
            delegationMode = "delegated",
            autonomyLevel = "suggest",
            callerClientId = "client-1",
            clientTrustLevel = "trusted",
            entryChannel = "mcp",
            // 只放哈希指纹（SHA-256 形态），不放令牌/密钥明文
            credentialFingerprint = "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
            actChainJson = "[{\"step\":1,\"act_as\":\"identity-1\"}]",
            callerJti = callerJti,
            callerApiKeyUuid = callerApiKeyUuid
        )
}
