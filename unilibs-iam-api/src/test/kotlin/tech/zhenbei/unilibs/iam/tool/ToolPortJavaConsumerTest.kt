package tech.zhenbei.unilibs.iam.tool

import com.fasterxml.jackson.annotation.JsonCreator
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.StringWriter
import java.net.URLClassLoader
import java.nio.file.Path
import javax.tools.ToolProvider

/**
 * Java 消费者编译测试：业务消费方只 import
 * `tech.zhenbei.unilibs.iam.tool` 中立包，用匿名类实现三个 Tool PEP 端口、
 * 构造 `ToolAccessResult.Allowed` / `Denied`，并以 Java 21 pattern switch
 * 解构密封结果——零外部 SDK / Spring 依赖即可消费。
 */
class ToolPortJavaConsumerTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `Java consumer implements three tool pep ports and pattern switches over ToolAccessResult`() {
        val source = directory.resolve("ToolJavaConsumer.java")
        source.toFile().writeText(
            """
            import java.util.List;
            import tech.zhenbei.unilibs.iam.tool.*;

            public class ToolJavaConsumer {
                public static String use() {
                    ToolAccessPort accessPort = new ToolAccessPort() {
                        @Override
                        public ToolAccessResult verify(String authorizationHeader, String requestPath) {
                            if (authorizationHeader == null) {
                                return new ToolAccessResult.Denied(
                                    401,
                                    "invalid_token",
                                    "Bearer realm=\"example\", resource_metadata=\"https://crm.example.test/.well-known/oauth-protected-resource\"");
                            }
                            return new ToolAccessResult.Allowed(
                                new ToolPrincipal(
                                    "tenant-a",
                                    "membership-1",
                                    "identity-1",
                                    null,
                                    ToolCallerType.AGENT_DELEGATED,
                                    "delegated",
                                    "L2",
                                    "client-1",
                                    "trusted",
                                    "mcp",
                                    "sha256:fingerprint",
                                    "[{\"actor\":\"agent-1\"}]",
                                    "jti-1",
                                    "key-uuid-1"));
                        }
                    };
                    ToolPolicyPort policyPort = new ToolPolicyPort() {
                        @Override
                        public ToolDecisionResult decide(ToolPrincipal principal, ToolDecisionRequest request) {
                            return new ToolDecisionResult(
                                "decision-1",
                                true,
                                ToolDecisionOutcome.ALLOW,
                                null,
                                null,
                                "L2",
                                ToolObligations.strictest(),
                                null);
                        }
                    };
                    ToolManifestPublisher publisher = new ToolManifestPublisher() {
                        @Override
                        public ToolManifestPublishResult publish(ToolManifest manifest) {
                            return new ToolManifestPublishResult("provider-1", 2, 1, 0, 3, "hash-abc");
                        }
                    };

                    ToolAccessResult denied = accessPort.verify(null, "/api/v1/agent/mcp");
                    String challenge = switch (denied) {
                        case ToolAccessResult.Denied d ->
                            d.getStatus() + ":" + d.getErrorCode() + ":" + d.getWwwAuthenticateChallenge();
                        case ToolAccessResult.Allowed a -> throw new AssertionError("expected denial");
                        default -> throw new AssertionError("unknown ToolAccessResult subtype");
                    };

                    ToolAccessResult access = accessPort.verify("Bearer jwt-token", "/api/v1/agent/mcp");
                    String verdict = switch (access) {
                        case ToolAccessResult.Allowed a -> {
                            ToolDecisionResult decision = policyPort.decide(
                                a.getPrincipal(),
                                new ToolDecisionRequest(
                                    "example.lead_list",
                                    "lead:list",
                                    "read",
                                    "business_mcp",
                                    null,
                                    null,
                                    null,
                                    null,
                                    "biz-ref-1",
                                    "call-1"));
                            yield "allowed:" + decision.getAllowed() + ":" + decision.getOutcome()
                                + ":" + decision.getObligations().getDataScope().getScope();
                        }
                        case ToolAccessResult.Denied d -> throw new AssertionError("expected allow");
                        default -> throw new AssertionError("unknown ToolAccessResult subtype");
                    };

                    ToolManifestPublishResult published = publisher.publish(
                        new ToolManifest(
                            "example",
                            ToolProviderType.NATIVE_DUAL_MODE,
                            "Example Tools",
                            "https://crm.example.test/api/v1/agent/mcp",
                            null,
                            null,
                            null,
                            "utis/1.0",
                            List.of(),
                            List.of()));
                    return verdict + "|" + challenge + "|" + published.getManifestHash();
                }

                public static String defaults() {
                    ToolDecisionRequest request = new ToolDecisionRequest("lead.search");
                    ToolManifest manifest = new ToolManifest(
                        "example",
                        ToolProviderType.NATIVE_DUAL_MODE,
                        "display",
                        "indicator");
                    ToolPrincipal shortPrincipal = new ToolPrincipal(
                        "tenant-a",
                        "membership-1",
                        "identity-1",
                        null,
                        ToolCallerType.AGENT_DELEGATED,
                        "delegated",
                        "L2",
                        "client-1",
                        "trusted",
                        "mcp",
                        "sha256:fingerprint",
                        "[{\"actor\":\"agent-1\"}]");
                    return "request:" + request.getToolName()
                        + "|requiredPermission:" + request.getRequiredPermission()
                        + "|riskLevel:" + request.getRiskLevel()
                        + "|category:" + request.getCategory()
                        + "|actionArgs:" + request.getActionArgs()
                        + "|resourceType:" + request.getResourceType()
                        + "|resourceUuid:" + request.getResourceUuid()
                        + "|mandateToken:" + request.getMandateToken()
                        + "|bizRef:" + request.getBizRef()
                        + "|callId:" + request.getCallId()
                        + "|manifest:" + manifest.getProviderCode()
                        + ":" + manifest.getProviderType()
                        + ":" + manifest.getDisplayName()
                        + ":" + manifest.getResourceIndicator()
                        + "|schemaVersion:" + manifest.getSchemaVersion()
                        + "|permissions:" + manifest.getPermissions()
                        + "|tools:" + manifest.getTools()
                        + "|principalJti:" + shortPrincipal.getCallerJti()
                        + "|principalApiKeyUuid:" + shortPrincipal.getCallerApiKeyUuid();
                }
            }
        """.trimIndent()
        )
        val classpath =
            listOf(
                ToolAccessPort::class.java,
                ToolAccessResult::class.java,
                ToolPrincipal::class.java,
                Unit::class.java,
                JsonCreator::class.java
            ).map { Path.of(it.protectionDomain.codeSource.location.toURI()).toString() }
                .distinct().joinToString(java.io.File.pathSeparator)
        val compiler = ToolProvider.getSystemJavaCompiler()
        val errors = StringWriter()
        compiler.getStandardFileManager(null, null, null).use { files ->
            val task = compiler.getTask(
                errors, files, null,
                listOf("--release", "21", "-classpath", classpath, "-d", directory.toString()),
                null, files.getJavaFileObjects(source.toFile())
            )
            assertThat(task.call()).withFailMessage(errors.toString()).isTrue()
        }
        URLClassLoader(arrayOf(directory.toUri().toURL()), javaClass.classLoader).use { loader ->
            val consumer = loader.loadClass("ToolJavaConsumer")
            val output = consumer.getMethod("use").invoke(null) as String
            assertThat(output).contains("allowed:true")
            assertThat(output).startsWith("allowed:true:ALLOW:SELF|")
            assertThat(output).contains("401:invalid_token:Bearer realm=\"example\"")
            assertThat(output).endsWith("|hash-abc")

            // @JvmOverloads 常见路径：单参构造 ToolDecisionRequest / 四参构造 ToolManifest，
            // 其余参数落到 Kotlin 默认值（五个相邻可空 String 反写会静默接错线，故逐字段断言）。
            // ToolPrincipal 走 12 参短重载（增补 callerJti / callerApiKeyUuid 前的
            // 存量位置形态）：两个尾部锚点必须落到 Kotlin 默认值 null。
            val defaults = consumer.getMethod("defaults").invoke(null) as String
            assertThat(defaults)
                .contains("request:lead.search")
                .contains("|requiredPermission:null")
                .contains("|riskLevel:null")
                .contains("|category:null")
                .contains("|actionArgs:null")
                .contains("|resourceType:null")
                .contains("|resourceUuid:null")
                .contains("|mandateToken:null")
                .contains("|bizRef:null")
                .contains("|callId:null")
                .contains("|manifest:example:NATIVE_DUAL_MODE:display:indicator")
                .contains("|schemaVersion:utis/1.0")
                .contains("|permissions:[]")
                .contains("|tools:[]")
                .contains("|principalJti:null")
                .contains("|principalApiKeyUuid:null")
        }
    }
}
