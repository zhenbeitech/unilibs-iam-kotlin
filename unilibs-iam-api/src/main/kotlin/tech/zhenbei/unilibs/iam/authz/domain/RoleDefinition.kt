package tech.zhenbei.unilibs.iam.authz.domain

import com.fasterxml.jackson.annotation.JsonCreator
import tech.zhenbei.unilibs.iam.authz.DataScope
import java.beans.ConstructorProperties

/** Neutral role definition; audience codes and permission catalogs are supplied by the host. */
@JvmSuppressWildcards
class RoleDefinition @JsonCreator @ConstructorProperties(
    "id",
    "uuid",
    "tenantId",
    "name",
    "audience",
    "permissionCodes",
    "dataScope"
) constructor(
    id: Long?,
    uuid: String?,
    tenantId: Long?,
    name: String?,
    audience: String?,
    permissionCodes: Set<String>?,
    dataScope: DataScope?
) {
    val id: Long? = id
    val uuid: String? = uuid
    val tenantId: Long? = tenantId
    val name: String? = name
    val audience: String? = audience
    val permissionCodes: Set<String> = java.util.Set.copyOf(permissionCodes.orEmpty())
    val dataScope: DataScope? = dataScope

    fun id(): Long? = id
    fun uuid(): String? = uuid
    fun tenantId(): Long? = tenantId
    fun name(): String? = name
    fun audience(): String? = audience
    fun permissionCodes(): Set<String> = permissionCodes
    fun dataScope(): DataScope? = dataScope

    override fun equals(other: Any?): Boolean = other is RoleDefinition &&
            id == other.id && uuid == other.uuid && tenantId == other.tenantId && name == other.name && audience == other.audience && permissionCodes == other.permissionCodes && dataScope == other.dataScope

    override fun hashCode(): Int = arrayOf<Any?>(
        id,
        uuid,
        tenantId,
        name,
        audience,
        permissionCodes,
        dataScope
    ).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "RoleDefinition[id=$id, uuid=$uuid, tenantId=$tenantId, name=$name, audience=$audience, permissionCodes=$permissionCodes, dataScope=$dataScope]"
}
