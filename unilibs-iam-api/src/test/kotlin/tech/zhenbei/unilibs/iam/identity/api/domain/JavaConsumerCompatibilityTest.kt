package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import java.io.StringWriter
import java.net.URLClassLoader
import java.nio.file.Path
import javax.tools.ToolProvider

class JavaConsumerCompatibilityTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `Java consumer uses mode independent IAM contracts with only unified api`() {
        val source = directory.resolve("JavaIamConsumer.java")
        source.toFile().writeText(
            """
            import java.util.List;
            import tech.zhenbei.unilibs.iam.identity.domain.*;
            import tech.zhenbei.unilibs.iam.identity.capability.PiiSearchCapability;
            import tech.zhenbei.unilibs.iam.authz.permission.PermissionCatalogCodeFilter;

            public class JavaIamConsumer {
                public static String use() {
                    var type = IdentityIdentifierType.fromCode("email");
                    var draft = new IdentityDraft("A", List.of(new IdentityIdentifier(type, "a@example.test", null)));
                    var scope = new EnterpriseIdentityScope(7L, IdentitySpace.fromCode("staff"));
                    var registration = new IdentityRegistration(new IdentityRef("subject-a"), true, List.of());
                    PermissionCatalogCodeFilter filter = code -> code.equals("read");
                    if (!filter.test("read") || new PiiSearchCapability() {}.supported()) throw new AssertionError();
                    return scope.space().getCode() + ":" + registration.identity().identityUuid()
                        + ":" + draft.identifiers().get(0).type().getCode();
                }
            }
        """.trimIndent()
        )
        val classpath =
            listOf(IdentityDraft::class.java, SubjectRef::class.java, Unit::class.java, JsonCreator::class.java)
                .map { Path.of(it.protectionDomain.codeSource.location.toURI()).toString() }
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
            assertThat(loader.loadClass("JavaIamConsumer").getMethod("use").invoke(null))
                .isEqualTo("staff:subject-a:email")
        }
    }
}
