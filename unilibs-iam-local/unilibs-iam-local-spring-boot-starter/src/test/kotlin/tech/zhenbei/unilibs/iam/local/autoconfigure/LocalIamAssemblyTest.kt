package tech.zhenbei.unilibs.iam.local.autoconfigure

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.FilteredClassLoader
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import tech.zhenbei.unilibs.iam.identity.domain.*
import tech.zhenbei.unilibs.iam.identity.service.IdentityDirectoryService
import tech.zhenbei.unilibs.iam.identity.service.IdentityRegistryService
import tech.zhenbei.unilibs.iam.identity.persistence.IamIdentityRegistryRepository
import tech.zhenbei.unilibs.iam.local.tool.LocalToolPolicyPort
import tech.zhenbei.unilibs.iam.local.tool.LocalToolSubject
import tech.zhenbei.unilibs.iam.local.tool.LocalToolSubjectResolver
import tech.zhenbei.unilibs.iam.local.tool.NoopToolManifestPublisher
import tech.zhenbei.unilibs.iam.tool.ToolManifestPublisher
import tech.zhenbei.unilibs.iam.tool.ToolPolicyPort
import java.util.function.UnaryOperator

class LocalIamAssemblyTest {
    private val runner = ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(LocalIamServiceAutoConfiguration::class.java))
        .withClassLoader(FilteredClassLoader("org.springframework.web", "jakarta.servlet"))

    @Test
    fun `local assembly works without HTTP and applies host policy bean`() {
        val repository = mock(IamIdentityRegistryRepository::class.java)
        val policy = IdentityIdentifierType(
            "badge", "Badge", IdentityIdentifierType.Scope.OPTIONAL,
            UnaryOperator { it.uppercase() }, -1
        )
        runner.withBean(IamIdentityRegistryRepository::class.java, { repository })
            .withBean(
                tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork::class.java,
                { tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork.DIRECT })
            .withBean(IdentityIdentifierPolicies::class.java, { IdentityIdentifierPolicies(listOf(policy)) })
            .run { context ->
                assertThat(context).hasNotFailed().hasSingleBean(IdentityRegistryService::class.java)
                context.getBean(IdentityRegistryService::class.java).resolve(
                    EnterpriseIdentityScope(7L, IdentitySpace.fromCode("contractors")),
                    IdentityIdentifier(IdentityIdentifierType.fromCode("badge"), "aa", null)
                )
                verify(repository).findByIdentifier(7L, "badge", null, "AA")
            }
    }

    @Test
    fun `persistent assembly refuses an absent command transaction executor`() {
        runner.withBean(IamIdentityRegistryRepository::class.java, { mock(IamIdentityRegistryRepository::class.java) })
            .run { context -> assertThat(context).hasFailed() }
    }

    @Test
    fun `remote mode does not assemble a local repository workflow`() {
        runner.withPropertyValues("unilibs.iam.mode=remote").run { context ->
            assertThat(context).hasNotFailed().doesNotHaveBean(IdentityRegistryService::class.java)
        }
    }

    @Test
    fun `host service makes local assembly back off`() {
        val service = mock(IdentityRegistryService::class.java)
        runner.withBean(IdentityDirectoryService::class.java, { mock(IdentityDirectoryService::class.java) })
            .withBean(IdentityRegistryService::class.java, { service }).run { context ->
                assertThat(context).hasNotFailed().hasSingleBean(IdentityRegistryService::class.java)
                assertThat(context.getBean(IdentityRegistryService::class.java)).isSameAs(service)
            }
    }

    @Test
    fun `org and role services assemble only over their own stores`() {
        runner.withBean(IamIdentityRegistryRepository::class.java, { mock(IamIdentityRegistryRepository::class.java) })
            .withBean(
                tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork::class.java,
                { tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork.DIRECT })
            .withBean(
                tech.zhenbei.unilibs.iam.local.org.repository.OrgRepository::class.java,
                { mock(tech.zhenbei.unilibs.iam.local.org.repository.OrgRepository::class.java) })
            .withBean(
                tech.zhenbei.unilibs.iam.local.authz.RoleStore::class.java,
                { mock(tech.zhenbei.unilibs.iam.local.authz.RoleStore::class.java) })
            .run { context ->
                assertThat(context).hasNotFailed()
                    .hasSingleBean(tech.zhenbei.unilibs.iam.org.service.OrgService::class.java)
                    .hasSingleBean(tech.zhenbei.unilibs.iam.authz.service.RoleWorkflow::class.java)
                org.assertj.core.api.Assertions.assertThatThrownBy {
                    context.getBean(tech.zhenbei.unilibs.iam.authz.service.RoleWorkflow::class.java).create(
                        tech.zhenbei.unilibs.iam.authz.domain.RoleDefinition(
                            null,
                            null,
                            1,
                            "admin",
                            null,
                            setOf("unknown"),
                            tech.zhenbei.unilibs.iam.authz.DataScope.ALL
                        )
                    )
                }.hasMessageContaining("Unknown permission")
            }
    }

    @Test
    fun `tool policy port assembles over role workflow and host subject resolver`() {
        runner.withBean(IamIdentityRegistryRepository::class.java, { mock(IamIdentityRegistryRepository::class.java) })
            .withBean(
                tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork::class.java,
                { tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork.DIRECT })
            .withBean(
                tech.zhenbei.unilibs.iam.local.authz.RoleStore::class.java,
                { mock(tech.zhenbei.unilibs.iam.local.authz.RoleStore::class.java) })
            .withBean(
                LocalToolSubjectResolver::class.java,
                { LocalToolSubjectResolver { LocalToolSubject(1L, 10L) } })
            .run { context ->
                assertThat(context).hasNotFailed()
                    .hasSingleBean(tech.zhenbei.unilibs.iam.authz.service.RoleWorkflow::class.java)
                    .hasSingleBean(ToolPolicyPort::class.java)
                assertThat(context.getBean(ToolPolicyPort::class.java)).isInstanceOf(LocalToolPolicyPort::class.java)
            }
    }

    @Test
    fun `absent subject resolver leaves tool policy port to the host`() {
        runner.withBean(IamIdentityRegistryRepository::class.java, { mock(IamIdentityRegistryRepository::class.java) })
            .withBean(
                tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork::class.java,
                { tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork.DIRECT })
            .withBean(
                tech.zhenbei.unilibs.iam.local.authz.RoleStore::class.java,
                { mock(tech.zhenbei.unilibs.iam.local.authz.RoleStore::class.java) })
            .run { context ->
                assertThat(context).hasNotFailed()
                    .hasSingleBean(tech.zhenbei.unilibs.iam.authz.service.RoleWorkflow::class.java)
                    .doesNotHaveBean(ToolPolicyPort::class.java)
            }
    }

    @Test
    fun `host tool policy port makes local assembly back off`() {
        val host = mock(ToolPolicyPort::class.java)
        runner.withBean(IamIdentityRegistryRepository::class.java, { mock(IamIdentityRegistryRepository::class.java) })
            .withBean(
                tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork::class.java,
                { tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork.DIRECT })
            .withBean(
                tech.zhenbei.unilibs.iam.local.authz.RoleStore::class.java,
                { mock(tech.zhenbei.unilibs.iam.local.authz.RoleStore::class.java) })
            .withBean(
                LocalToolSubjectResolver::class.java,
                { LocalToolSubjectResolver { LocalToolSubject(1L, 10L) } })
            .withBean(ToolPolicyPort::class.java, { host })
            .run { context ->
                assertThat(context).hasNotFailed().hasSingleBean(ToolPolicyPort::class.java)
                assertThat(context.getBean(ToolPolicyPort::class.java)).isSameAs(host)
            }
    }

    @Test
    fun `local mode always assembles a manifest publisher`() {
        runner.withBean(IamIdentityRegistryRepository::class.java, { mock(IamIdentityRegistryRepository::class.java) })
            .withBean(
                tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork::class.java,
                { tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork.DIRECT })
            .run { context ->
                assertThat(context).hasNotFailed()
                    .hasSingleBean(ToolManifestPublisher::class.java)
                assertThat(context.getBean(ToolManifestPublisher::class.java)).isSameAs(NoopToolManifestPublisher)
            }
    }

}
