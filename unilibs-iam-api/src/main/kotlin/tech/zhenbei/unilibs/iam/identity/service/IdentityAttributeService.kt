package tech.zhenbei.unilibs.iam.identity.service

import tech.zhenbei.unilibs.iam.identity.domain.IdentityAttributeField

/** Person attribute values; schema management belongs to the schema provider. */
@JvmSuppressWildcards
interface IdentityAttributeService {
    fun listFields(enterpriseId: Long): List<IdentityAttributeField>
    fun values(enterpriseId: Long, identityUuid: String): Map<String, Any?>
    fun valuesByIdentities(enterpriseId: Long, identityUuids: Collection<String>): Map<String, Map<String, Any?>> =
        identityUuids.associateWithTo(linkedMapOf()) { values(enterpriseId, it) }

    /** Missing fields stay unchanged; null or empty collections clear values. The batch is atomic. */
    fun replaceValues(enterpriseId: Long, identityUuid: String, values: Map<String, Any?>)
}
