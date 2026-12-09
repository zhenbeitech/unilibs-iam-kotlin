package tech.zhenbei.unilibs.iam.authz.service

import tech.zhenbei.unilibs.iam.authz.DataScope
import tech.zhenbei.unilibs.iam.authz.domain.RoleDefinition

/** Role lifecycle, assignment and effective authorization use cases. */
@JvmSuppressWildcards
interface RoleWorkflow {

    fun create(draft: RoleDefinition): RoleDefinition
    fun update(replacement: RoleDefinition): RoleDefinition
    fun assign(tenantId: Long?, subjectKey: Long?, roleKeys: Collection<Long>): List<RoleDefinition>
    fun permissions(tenantId: Long?, subjectKey: Long?): Set<String>
    fun effectiveDataScope(tenantId: Long?, subjectKey: Long?): DataScope
}
