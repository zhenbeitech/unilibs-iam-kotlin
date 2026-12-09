package tech.zhenbei.unilibs.iam.local.identity.service.impl


import tech.zhenbei.unilibs.iam.identity.domain.*
import tech.zhenbei.unilibs.iam.identity.service.IdentityRegistryService
import tech.zhenbei.unilibs.iam.identity.persistence.IamIdentityRegistryRepository
import tech.zhenbei.unilibs.iam.identity.persistence.IamIdentityRegistryRepository.IamIdentityRecord
import tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork
import java.util.*


abstract class AbstractIdentityRegistryService(
    private val repository: IamIdentityRegistryRepository,
    private val unitOfWork: IamUnitOfWork,
    private val policies: IdentityIdentifierPolicies = IdentityIdentifierPolicies.open()
) : IdentityRegistryService {

    override fun register(scope: EnterpriseIdentityScope, draft: IdentityDraft): IdentityRegistration {
        return register(scope, draft, null)
    }


    fun register(scope: EnterpriseIdentityScope, draft: IdentityDraft, preferredUuid: String?): IdentityRegistration {
        return unitOfWork.execute { registerInternal(scope, draft, preferredUuid) }
    }

    private fun registerInternal(
        scope: EnterpriseIdentityScope,
        draft: IdentityDraft,
        preferredUuid: String?
    ): IdentityRegistration {
        val enterpriseId = scope.enterpriseId()
        val ordered = prioritized(draft.identifiers().map(policies::apply))
        for (identifier in ordered) {
            val hit = repository.findByIdentifier(
                enterpriseId, identifier.type().code, identifier.scopeRef(), identifier.value()
            )
            if (hit.isPresent) {
                val existing = locked(scope, IdentityRef(hit.get().uuid))
                if (existing.retired) throw IllegalStateException("已退休 identity 不可复用")
                check(existing.space == scope.space().code) { "Identifier belongs to a different space" }
                if (existing.displayName == null && draft.displayName() != null) {
                    repository.updateDisplayNameIfAbsent(existing.id, draft.displayName())
                }
                if (!draft.profile().isEmpty()) {
                    repository.updateProfileIfAbsent(existing.id, draft.profile().takeIf { it.isNotEmpty() })
                }
                // 命中即并入：其余标识也补挂（仅新增不覆盖；已持有的幂等 no-op）
                val newlyLinked = ArrayList<IdentityIdentifier>()
                for (other in ordered) {
                    if (repository.insertIdentifier(
                            existing.id, enterpriseId,
                            other.type().code, other.scopeRef(), other.value()
                        )
                    ) {
                        newlyLinked.add(other)
                    }
                }
                return IdentityRegistration(toRef(existing), false, newlyLinked)
            }
        }
        val created = repository.insertIdentity(
            enterpriseId, scope.space().code,
            draft.displayName(), draft.profile().takeIf { it.isNotEmpty() }, preferredUuid
        )
        for (identifier in ordered) {
            repository.insertIdentifier(
                created.id, enterpriseId,
                identifier.type().code, identifier.scopeRef(), identifier.value()
            )
        }
        return IdentityRegistration(toRef(created), true, ordered)
    }

    override fun registerBatch(
        scope: EnterpriseIdentityScope,
        drafts: List<IdentityDraft>
    ): List<IdentityRegistration> {
        return unitOfWork.execute { drafts.map { registerInternal(scope, it, null) } }
    }

    override fun resolve(scope: EnterpriseIdentityScope, identifier: IdentityIdentifier): Optional<IdentityRef> {
        val identifier = policies.apply(identifier)
        return repository.findByIdentifier(
            scope.enterpriseId(), identifier.type().code,
            identifier.scopeRef(), identifier.value()
        )
            .filter { it.space == scope.space().code && !it.retired }
            .map { toRef(it) }
    }

    override fun resolveBatch(
        scope: EnterpriseIdentityScope,
        identifiers: List<IdentityIdentifier>
    ): IdentityResolveResults {
        val items = identifiers.stream()
            .map { id -> IdentityResolveResults.Item(id, resolve(scope, id).orElse(null)) }
            .toList()
        return IdentityResolveResults(items)
    }

    override fun linkIdentifier(scope: EnterpriseIdentityScope, identity: IdentityRef, identifier: IdentityIdentifier) {
        val identifier = policies.apply(identifier)
        unitOfWork.execute {
            val target = locked(scope, identity)
            if (target.retired) throw IllegalStateException("已退休 identity 不可挂载标识")
            repository.findByIdentifier(
                scope.enterpriseId(), identifier.type().code,
                identifier.scopeRef(), identifier.value()
            ).ifPresent { owner ->
                if (owner.uuid != identity.identityUuid()) {
                    throw IllegalStateException("标识已被 identity " + owner.uuid + " 占用: " + identifier.type())
                }
            }
            repository.insertIdentifier(
                target.id, scope.enterpriseId(),
                identifier.type().code, identifier.scopeRef(), identifier.value()
            )
            null
        }
    }

    override fun merge(scope: EnterpriseIdentityScope, intoUuid: String?, fromUuid: String?): IdentityRef {
        return unitOfWork.execute {
            val intoId = requireRowId(scope, IdentityRef(intoUuid!!))
            val fromId = requireRowId(scope, IdentityRef(fromUuid!!))
            // Read state only after acquiring both aggregate locks in the same stable order.
            val lockedRows = listOf(intoId to intoUuid, fromId to fromUuid).distinctBy { it.first }
                .sortedBy { it.first }.associate { (_, uuid) -> uuid to locked(scope, IdentityRef(uuid)) }
            val into = lockedRows.getValue(intoUuid)
            if (into.retired) throw IllegalStateException("into identity 已退休")
            if (intoUuid == fromUuid) return@execute IdentityRef(intoUuid)
            val from = lockedRows.getValue(fromUuid)
            if (from.retired) throw IllegalStateException("from identity 已退休")
            repository.moveIdentifiers(fromId, intoId)
            if (from.displayName != null) repository.updateDisplayNameIfAbsent(intoId, from.displayName)
            if (!from.profile.isNullOrEmpty()) repository.updateProfileIfAbsent(intoId, from.profile)
            repository.retireIdentity(fromId)
            repository.findIdentity(intoId).map { toRef(it) }
                .orElseThrow { NoSuchElementException("into identity 不存在: $intoUuid") }
        }
    }


    private fun requireRowId(scope: EnterpriseIdentityScope, identity: IdentityRef): Long {
        return repository.findIdentityByUuid(scope.enterpriseId(), identity.identityUuid())
            .filter { it.space == scope.space().code }
            .orElseThrow {
                NoSuchElementException("identity 不存在（企业/空间域）: " + identity.identityUuid())
            }
            .id!!
    }

    private fun locked(scope: EnterpriseIdentityScope, identity: IdentityRef): IamIdentityRecord =
        repository.lockIdentity(scope.enterpriseId(), identity.identityUuid())
            .filter { it.space == scope.space().code }
            .orElseThrow { NoSuchElementException("identity 不存在（企业/空间域）: ${identity.identityUuid()}") }


    override fun identifiersOf(scope: EnterpriseIdentityScope, identity: IdentityRef): List<IdentityIdentifier> {
        return repository.listIdentifiers(scope.enterpriseId(), requireRowId(scope, identity)).stream()
            .map { row ->
                IdentityIdentifier(
                    // 库存小写 code 反查；未知类型保持原 code，使用开放默认策略
                    policies.type(row.type!!), row.value, row.scopeRef
                )
            }
            .toList()
    }

    protected open fun prioritized(identifiers: List<IdentityIdentifier>): List<IdentityIdentifier> {
        return identifiers.sortedBy { policies.type(it.type().code).priority() }
    }

    private fun toRef(record: IamIdentityRecord): IdentityRef {
        return IdentityRef(record.uuid)
    }

    override fun updateProfile(
        scope: EnterpriseIdentityScope, identity: IdentityRef,
        displayName: String?, profile: Map<String, String>?
    ) {
        unitOfWork.execute {
            val row = repository.lockIdentity(scope.enterpriseId(), identity.identityUuid())
                .filter { it.space == scope.space().code }
                .orElseThrow { NoSuchElementException("identity 不存在（企业/空间域）: ${identity.identityUuid()}") }
            if (row.retired) throw IllegalStateException("已退休 identity 不可修改档案")
            repository.updateProfile(row.id, displayName, profile)
            null
        }
    }

    override fun retire(scope: EnterpriseIdentityScope, identity: IdentityRef) {
        unitOfWork.execute {
            val row = locked(scope, identity)
            if (!row.retired) repository.retireIdentity(row.id)
            null
        }
    }

    override fun setActive(scope: EnterpriseIdentityScope, identity: IdentityRef, active: Boolean) {
        unitOfWork.execute {
            val row = repository.lockIdentity(scope.enterpriseId(), identity.identityUuid())
                .filter { it.space == scope.space().code }
                .orElseThrow { NoSuchElementException("identity 不存在（企业/空间域）: ${identity.identityUuid()}") }
            val rowId = row.id
            if (active && row.retired) throw IllegalStateException("已退休 identity 不可重新激活")
            if (active) repository.activateIdentity(rowId) else repository.deactivateIdentity(rowId)
            null
        }
    }

    override fun supports(operation: tech.zhenbei.unilibs.iam.identity.service.IdentityOperation): Boolean =
        when (operation) {
            tech.zhenbei.unilibs.iam.identity.service.IdentityOperation.UNLINK_EXACT -> repository.supportsExactUnlink()
            tech.zhenbei.unilibs.iam.identity.service.IdentityOperation.PROFILE_PATCH -> repository.supportsProfilePatch()
            else -> true
        }

    override fun unlinkIdentifier(
        scope: EnterpriseIdentityScope,
        identity: IdentityRef,
        identifier: IdentityIdentifier
    ) {
        val normalized = policies.apply(identifier)
        unitOfWork.execute {
            val row = repository.lockIdentity(scope.enterpriseId(), identity.identityUuid())
                .filter { it.space == scope.space().code }
                .orElseThrow { NoSuchElementException("identity 不存在（企业/空间域）: ${identity.identityUuid()}") }
            if (row.retired) throw IllegalStateException("已退休 identity 不可摘除标识")
            repository.deleteIdentifier(
                scope.enterpriseId(), row.id, normalized.type().code,
                normalized.scopeRef(), normalized.value()
            )
            null
        }
    }

    override fun patchProfile(scope: EnterpriseIdentityScope, identity: IdentityRef, patch: Map<String, String>?) {
        unitOfWork.execute {
            val row = repository.lockIdentity(scope.enterpriseId(), identity.identityUuid())
                .filter { it.space == scope.space().code }
                .orElseThrow { NoSuchElementException("identity not found") }
            if (row.retired) throw IllegalStateException("已退休 identity 不可修改档案")
            val merged = LinkedHashMap(row.profile ?: emptyMap())
            val nullablePatch: Map<String, String?>? = patch
            nullablePatch?.forEach { (key, value) -> if (value == null) merged.remove(key) else merged[key] = value }
            repository.updateProfile(row.id, null, merged)
            null
        }
    }

    override fun unlinkIdentifier(scope: EnterpriseIdentityScope, identity: IdentityRef, type: IdentityIdentifierType) {
        unitOfWork.execute {
            val row = repository.lockIdentity(scope.enterpriseId(), identity.identityUuid())
                .filter { it.space == scope.space().code }
                .orElseThrow { NoSuchElementException("identity 不存在（企业/空间域）: ${identity.identityUuid()}") }
            if (row.retired) throw IllegalStateException("已退休 identity 不可摘除标识")
            repository.deleteIdentifiersOfType(scope.enterpriseId(), row.id, type.code)
            null
        }
    }

}
