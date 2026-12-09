package tech.zhenbei.unilibs.iam.local.authz

import tech.zhenbei.unilibs.iam.authz.DataScope
import tech.zhenbei.unilibs.iam.authz.PermissionSourceUnavailable
import tech.zhenbei.unilibs.iam.authz.domain.RoleDefinition
import tech.zhenbei.unilibs.iam.authz.service.RoleWorkflow
import tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork

/**
 * Local role workflow.
 * */
abstract class AbstractRoleService protected constructor(
    private val store: RoleStore,
    private val work: IamUnitOfWork,
) : RoleWorkflow {
    protected open fun validatePermission(code: String) = Unit
    protected open fun validateUpdate(current: RoleDefinition) = Unit

    private fun validated(draft: RoleDefinition): RoleDefinition {
        val name = requireNotNull(draft.name) { "Role name" }.trim()
        require(name.isNotEmpty()) { "Role name is required" }
        draft.permissionCodes.forEach(::validatePermission)
        requireNotNull(draft.dataScope) { "Data scope must be explicit" }

        return RoleDefinition(
            draft.id,
            draft.uuid,
            draft.tenantId,
            name,
            draft.audience,
            draft.permissionCodes,
            draft.dataScope
        )
    }

    final override fun create(draft: RoleDefinition): RoleDefinition =
        work.execute { store.save(validated(draft)) }

    final override fun update(replacement: RoleDefinition): RoleDefinition = work.execute {
        validateUpdate(owned(replacement.tenantId, replacement.id))
        store.save(validated(replacement))
    }

    private fun owned(tenant: Long?, id: Long?): RoleDefinition = store.findById(id)
        .filter { tenant == it.tenantId }.orElseThrow { NoSuchElementException("Role not found") }

    final override fun assign(tenantId: Long?, subjectKey: Long?, roleKeys: Collection<Long>): List<RoleDefinition> =
        work.execute {
            if (!store.subjectBelongsTo(tenantId, subjectKey)) throw NoSuchElementException("Subject not found")
            val distinct = roleKeys.distinct()
            val roles = distinct.map { owned(tenantId, it) }
            store.replaceAssignments(tenantId, subjectKey, distinct)

            roles
        }

    private fun assigned(tenant: Long?, subject: Long?): List<RoleDefinition> {
        if (tenant == null || subject == null) {
            throw PermissionSourceUnavailable("Subject scope is absent")
        }

        return store.assigned(tenant, subject).also { roles ->
            if (roles.any { it.tenantId != tenant }) throw PermissionSourceUnavailable("Role tenant mismatch")
        }
    }

    final override fun permissions(tenantId: Long?, subjectKey: Long?): Set<String> =
        java.util.Set.copyOf(assigned(tenantId, subjectKey).flatMap { it.permissionCodes })

    final override fun effectiveDataScope(tenantId: Long?, subjectKey: Long?): DataScope =
        DataScope.mostPermissive(assigned(tenantId, subjectKey).map { it.dataScope })
}
