package tech.zhenbei.unilibs.iam.local.org.service.impl

import tech.zhenbei.unilibs.iam.authz.DataScope
import tech.zhenbei.unilibs.iam.authz.DataScopeGrant
import tech.zhenbei.unilibs.iam.authz.PermissionSourceUnavailable
import tech.zhenbei.unilibs.iam.capability.CapabilityNotSupportedException
import tech.zhenbei.unilibs.iam.local.org.repository.OrgRepository
import tech.zhenbei.unilibs.iam.org.service.DataScopeSubjectResolver

abstract class AbstractDataScopeSubjectResolver(private val repository: OrgRepository) : DataScopeSubjectResolver {
    override fun visibleSubjectUuids(enterpriseId: Long?, viewerIdentityId: String?, scope: DataScope?): List<String>? {
        if (scope == null) {
            throw PermissionSourceUnavailable("Data scope is absent")
        }
        if (scope == DataScope.CUSTOM) {
            throw CapabilityNotSupportedException("CUSTOM requires organization node grants")
        }

        return visibleSubjectsForGrants(enterpriseId, viewerIdentityId, listOf(DataScopeGrant(scope)))
    }

    override fun visibleSubjectsForGrants(
        enterpriseId: Long?,
        viewerIdentityId: String?,
        grants: Collection<DataScopeGrant>?
    ): List<String>? {
        if (grants.isNullOrEmpty()) return emptyList()
        if (enterpriseId == null || viewerIdentityId.isNullOrBlank()) return emptyList()
        if (grants.any { it.scope() == DataScope.ALL }) return null
        val relations = repository.listRelationsByEnterpriseId(enterpriseId).filter { it.active }
        val orgs = repository.listByEnterpriseId(enterpriseId)
        val byUuid = orgs.associateBy { it.uuid }
        val children = orgs.groupBy { it.parentId }
        val visible = linkedSetOf<String>()

        for (grant in grants) {
            if (grant.scope() == DataScope.SELF) {
                visible.add(viewerIdentityId); continue
            }

            val nodes: MutableSet<Long?> = if (grant.scope() == DataScope.CUSTOM) {
                grant.orgUuids().map<String, Long?> {
                    byUuid[it]?.id ?: throw PermissionSourceUnavailable("Custom node outside tenant")
                }.toMutableSet()
            } else {
                relations.filter { it.identityId == viewerIdentityId }.map { it.orgId }.toMutableSet()
            }

            if (grant.scope() == DataScope.DEPT_AND_SUB || grant.includeDescendants()) {
                val queue = java.util.ArrayDeque(nodes.filterNotNull())

                while (queue.isNotEmpty()) for (child in children[queue.removeFirst()].orEmpty()) {
                    if (nodes.add(child.id) && child.id != null) queue.add(child.id!!)
                }
            }

            relations.filter { it.orgId in nodes }.mapNotNullTo(visible) { it.identityId }
        }

        return visible.toList()
    }
}
