package tech.zhenbei.unilibs.iam.local.identity.service.impl

import tech.zhenbei.unilibs.iam.identity.domain.IdentitySpace
import tech.zhenbei.unilibs.iam.identity.domain.IdentitySummary
import tech.zhenbei.unilibs.iam.identity.service.IdentityDirectoryService
import tech.zhenbei.unilibs.iam.identity.persistence.IamIdentityRegistryRepository
import tech.zhenbei.unilibs.iam.identity.persistence.IamIdentityRegistryRepository.IamIdentityRecord

import java.util.stream.Collectors


abstract class AbstractIdentityDirectoryService(
    private val repository: IamIdentityRegistryRepository
) : IdentityDirectoryService {

    override fun listBySpace(enterpriseId: Long?, space: IdentitySpace, activeOnly: Boolean): List<IdentitySummary> {
        return repository.findBySpace(enterpriseId, space.code, activeOnly).stream()
            .map { toSummary(it) }
            .toList()
    }

    override fun supportsUuidLookup() = true

    override fun listByUuids(enterpriseId: Long?, uuids: Collection<String?>?): List<IdentitySummary> {
        if (uuids == null || uuids.isEmpty()) {
            return emptyList()
        }
        return repository.findByIdentityUuids(enterpriseId, uuids).stream()
            .map { toSummary(it) }
            .toList()
    }

    override fun findDisplayNames(enterpriseId: Long?, uuids: Collection<String?>?): Map<String, String> {
        if (uuids == null || uuids.isEmpty()) {
            return emptyMap()
        }
        return repository.findByIdentityUuids(enterpriseId, uuids).stream()
            .collect(
                Collectors.toMap(
                    { record: IamIdentityRecord -> record.uuid!! },
                    { record: IamIdentityRecord -> record.displayName ?: "" }
                ) { a, _ -> a }
            )
    }

    override fun isActive(enterpriseId: Long?, identityUuid: String?): Boolean {
        if (identityUuid == null || identityUuid.isBlank()) {
            return false
        }

        return repository.findIdentityByUuid(enterpriseId, identityUuid)
            .map { it.active }
            .orElse(false)
    }

    private fun toSummary(record: IamIdentityRecord): IdentitySummary = IdentitySummary(
        record.uuid, IdentitySpace.fromCode(record.space), record.displayName,
        (record.profile ?: emptyMap())["avatarUrl"], record.active,
    )
}
