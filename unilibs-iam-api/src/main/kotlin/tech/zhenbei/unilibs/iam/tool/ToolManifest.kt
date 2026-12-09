package tech.zhenbei.unilibs.iam.tool

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/**
 * 工具提供方类型词表（`provider_type` 枚举固定小写
 * `native_dual_mode` | `legacy_bridge` | `outbound_gateway`）。
 *
 * <p>照 {@link tech.zhenbei.unilibs.iam.authn.PrincipalType} 形态：
 * {@code @JsonValue} 出网一律小写 code，{@code @JsonCreator} 精确命中、
 * 未知值抛错（fail-closed）。
 */
@JvmSuppressWildcards
enum class ToolProviderType(@get:JsonValue val code: String) {

    NATIVE_DUAL_MODE("native_dual_mode"),
    LEGACY_BRIDGE("legacy_bridge"),
    OUTBOUND_GATEWAY("outbound_gateway");


    companion object {

        @JvmStatic
        @JsonCreator
        fun fromCode(code: String?): ToolProviderType {
            for (value in entries) {
                if (value.code == code) {
                    return value
                }
            }
            throw IllegalArgumentException("Unknown ToolProviderType code: $code")
        }
    }
}

/**
 * 工具权限描述（manifest `permissions[]` 元素，同步时自动
 * 幂等补齐到目标 Space 的权限定义目录）。
 */
@JvmSuppressWildcards
data class ToolPermissionDescriptor(
    val code: String,
    val name: String,
    val group: String? = null
)

/**
 * 工具描述（manifest `tools[]` 元素，字段与 wire 一一对应：
 * 全局唯一名建议 `<provider_code>.<local_name>`；`outbound_provider_code`
 * 落在单工具维度，允许 outbound_gateway 提供方汇聚多个外部 SaaS 目标）。
 */
@JvmSuppressWildcards
data class ToolDescriptor(
    val name: String,
    val localName: String,
    val displayName: String? = null,
    val description: String? = null,
    val category: String? = null,
    val riskLevel: String = "read",
    val requiredPermission: String? = null,
    val dataClassification: String? = null,
    val outboundProviderCode: String? = null,
    val inputSchema: Map<String, Any?>? = null,
    val defaultObligations: Map<String, Any?>? = null
)

/**
 * 工具提供方声明式清单（Tool Provider Manifest v1 的进程内
 * 形态；幂等同步经 [ToolManifestPublisher] 注册到服务端，
 * schema_version 钉 `utis/1.0`）。
 *
 * <p>Java 消费方经 {@code @JvmOverloads} 位置重载构造（无具名参数）。
 */
@JvmSuppressWildcards
data class ToolManifest @JvmOverloads constructor(
    val providerCode: String,
    val providerType: ToolProviderType,
    val displayName: String,
    val resourceIndicator: String,
    val mcpEndpoint: String? = null,
    val restBaseUrl: String? = null,
    val spaceCode: String? = null,
    val schemaVersion: String = "utis/1.0",
    val permissions: List<ToolPermissionDescriptor> = emptyList(),
    val tools: List<ToolDescriptor> = emptyList()
)

/**
 * manifest 幂等同步结果（manifest 同步响应镜像：新增/更新/
 * stale 标记与权限补齐计数、清单哈希）。
 */
@JvmSuppressWildcards
data class ToolManifestPublishResult(
    val providerUuid: String? = null,
    val toolsCreated: Int = 0,
    val toolsUpdated: Int = 0,
    val toolsMarkedStale: Int = 0,
    val permissionsSynced: Int = 0,
    val manifestHash: String? = null
)
