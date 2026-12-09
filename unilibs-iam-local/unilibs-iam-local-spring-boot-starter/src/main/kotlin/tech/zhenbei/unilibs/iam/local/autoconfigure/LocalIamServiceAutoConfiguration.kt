package tech.zhenbei.unilibs.iam.local.autoconfigure

import org.springframework.beans.factory.ObjectProvider
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ConditionContext
import org.springframework.context.annotation.Conditional
import org.springframework.core.type.AnnotatedTypeMetadata
import tech.zhenbei.unilibs.iam.authz.service.RoleWorkflow
import tech.zhenbei.unilibs.iam.identity.domain.IdentityIdentifierPolicies
import tech.zhenbei.unilibs.iam.identity.service.IdentityDirectoryService
import tech.zhenbei.unilibs.iam.identity.service.IdentityRegistryService
import tech.zhenbei.unilibs.iam.local.authz.DefaultRoleService
import tech.zhenbei.unilibs.iam.local.authz.LocalPermissionCatalog
import tech.zhenbei.unilibs.iam.local.authz.RoleStore
import tech.zhenbei.unilibs.iam.identity.persistence.IamIdentityRegistryRepository
import tech.zhenbei.unilibs.iam.local.identity.service.impl.DefaultIdentityDirectoryService
import tech.zhenbei.unilibs.iam.local.identity.service.impl.DefaultIdentityRegistryService
import tech.zhenbei.unilibs.iam.local.org.repository.OrgRepository
import tech.zhenbei.unilibs.iam.local.org.service.impl.DefaultOrgService
import tech.zhenbei.unilibs.iam.local.tool.LocalToolPolicyPort
import tech.zhenbei.unilibs.iam.local.tool.LocalToolSubjectResolver
import tech.zhenbei.unilibs.iam.local.tool.NoopToolManifestPublisher
import tech.zhenbei.unilibs.iam.tool.ToolManifestPublisher
import tech.zhenbei.unilibs.iam.tool.ToolPolicyPort
import tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork
import tech.zhenbei.unilibs.iam.org.service.OrgService
import org.springframework.context.annotation.Condition as SpringCondition

/**
 * Installs reusable local identity workflows over the selected persistence adapter.
 * Storage adapters supply repositories; Spring integration or the host supplies the command transaction.
 */
@AutoConfiguration
@Conditional(LocalIamModeCondition::class)
class LocalIamServiceAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean(LocalPermissionCatalog::class)
    fun localPermissionCatalog(): LocalPermissionCatalog = LocalPermissionCatalog(emptySet())

    @Bean
    @ConditionalOnMissingBean(IdentityRegistryService::class)
    fun identityRegistryService(
        repository: IamIdentityRegistryRepository,
        unitOfWork: IamUnitOfWork,
        policies: ObjectProvider<IdentityIdentifierPolicies>,
    ): IdentityRegistryService = DefaultIdentityRegistryService(
        repository,
        unitOfWork,
        policies.getIfAvailable { IdentityIdentifierPolicies.open() },
    )

    @Bean
    @ConditionalOnMissingBean(IdentityDirectoryService::class)
    fun identityDirectoryService(repository: IamIdentityRegistryRepository): IdentityDirectoryService =
        DefaultIdentityDirectoryService(repository)

    @Bean
    @ConditionalOnBean(OrgRepository::class)
    @ConditionalOnMissingBean(OrgService::class)
    fun orgService(repository: OrgRepository, directory: IdentityDirectoryService, work: IamUnitOfWork): OrgService =
        DefaultOrgService(repository, directory, work)

    @Bean
    @ConditionalOnBean(RoleStore::class)
    @ConditionalOnMissingBean(RoleWorkflow::class)
    fun roleWorkflow(
        store: RoleStore,
        work: IamUnitOfWork,
        catalogs: ObjectProvider<LocalPermissionCatalog>
    ): RoleWorkflow =
        DefaultRoleService(store, work, catalogs.getIfAvailable { LocalPermissionCatalog(emptySet()) })

    /**
     * Local tool PDP over the already-assembled {@link RoleWorkflow}: only when
     * both the workflow and a host subject resolver exist, and the host did not
     * define its own {@link ToolPolicyPort} (back off).
     */
    @Bean
    @ConditionalOnBean(RoleWorkflow::class, LocalToolSubjectResolver::class)
    @ConditionalOnMissingBean(ToolPolicyPort::class)
    fun localToolPolicyPort(
        workflow: RoleWorkflow,
        resolvers: ObjectProvider<LocalToolSubjectResolver>
    ): ToolPolicyPort = LocalToolPolicyPort(workflow, requireNotNull(resolvers.getIfAvailable()))

    /** Local mode always has a manifest publisher; the no-op keeps the port contract present. */
    @Bean
    @ConditionalOnMissingBean(ToolManifestPublisher::class)
    fun noopToolManifestPublisher(): ToolManifestPublisher = NoopToolManifestPublisher

}

/** Resolve the same local/remote mode vocabulary during configuration parsing. */
internal class LocalIamModeCondition : SpringCondition {
    override fun matches(context: ConditionContext, metadata: AnnotatedTypeMetadata): Boolean {
        val environment = context.environment
        val mode = environment.getProperty("unilibs.iam.mode", "local")
        return mode.trim().equals("local", ignoreCase = true)
    }
}
