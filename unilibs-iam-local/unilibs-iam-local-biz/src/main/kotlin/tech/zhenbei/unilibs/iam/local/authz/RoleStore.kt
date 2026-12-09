package tech.zhenbei.unilibs.iam.local.authz

import tech.zhenbei.unilibs.iam.authz.domain.RoleDefinition
import java.util.*

/**
 * Storage port; the command transaction owns assignment replacement and tenant locking.
 * */
@JvmSuppressWildcards
interface RoleStore {

    fun save(role: RoleDefinition): RoleDefinition

    fun findById(id: Long?): Optional<RoleDefinition>

    fun assigned(tenantId: Long?, subjectKey: Long?): List<RoleDefinition>

    fun subjectBelongsTo(tenantId: Long?, subjectKey: Long?): Boolean

    fun replaceAssignments(tenantId: Long?, subjectKey: Long?, roleKeys: List<Long>)
}
