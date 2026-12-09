package tech.zhenbei.unilibs.iam.local.org.service.impl


import tech.zhenbei.unilibs.iam.identity.service.IdentityDirectoryService
import tech.zhenbei.unilibs.iam.local.org.domain.entity.OrgEntity
import tech.zhenbei.unilibs.iam.local.org.domain.entity.OrgMemberRelation
import tech.zhenbei.unilibs.iam.local.org.repository.OrgRepository
import tech.zhenbei.unilibs.iam.org.domain.req.OrgAssignMembersReq
import tech.zhenbei.unilibs.iam.org.domain.req.OrgCreateReq
import tech.zhenbei.unilibs.iam.org.domain.req.OrgUpdateReq
import tech.zhenbei.unilibs.iam.org.domain.resp.OrgMemberSummary
import tech.zhenbei.unilibs.iam.org.domain.resp.OrgResp
import tech.zhenbei.unilibs.iam.org.service.OrgService
import java.util.*
import java.util.stream.Collectors


abstract class AbstractOrgService(
    private val orgRepository: OrgRepository,
    private val identityDirectory: IdentityDirectoryService,
    private val unitOfWork: tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork,
) : OrgService {

    override fun createOrg(req: OrgCreateReq): OrgResp = unitOfWork.execute {
        orgRepository.lockTenant(req.enterpriseId())
        val name = normalizeName(req.name())
        val parentId = resolveParentId(req.enterpriseId(), req.parentUuid())
        requireUniqueName(req.enterpriseId(), parentId, name, null)
        val entity = OrgEntity()
        entity.enterpriseId = req.enterpriseId()
        entity.name = name
        entity.parentId = parentId
        entity.sortOrder = if (req.sortOrder() == null) 0 else req.sortOrder()
        entity.active = true
        entity.id = orgRepository.save(entity)
        toResp(entity, 0L)
    }

    override fun listOrgs(enterpriseId: Long?): List<OrgResp> {
        val orgs = orgRepository.listByEnterpriseId(enterpriseId)
        val memberCounts: Map<Long?, Long> = orgRepository.listRelationsByEnterpriseId(enterpriseId).stream()
            .collect(Collectors.groupingBy(OrgMemberRelation::orgId, Collectors.counting()))
        return orgs.stream()
            .map { org -> toResp(org, memberCounts.getOrDefault(org.id, 0L)) }
            .toList()
    }

    override fun updateOrg(req: OrgUpdateReq): OrgResp = unitOfWork.execute {
        orgRepository.lockTenant(req.enterpriseId())
        val entity = requireOrg(req.enterpriseId(), req.orgUuid())
        val name = if (req.name() == null) entity.name!! else normalizeName(req.name())
        val parentId =
            if (req.parentUuid() == null) entity.parentId else resolveParentId(req.enterpriseId(), req.parentUuid())

        requireNoCycle(entity, parentId)
        requireUniqueName(req.enterpriseId(), parentId, name, entity.id)
        entity.name = name
        entity.parentId = parentId

        if (req.sortOrder() != null) {
            entity.sortOrder = req.sortOrder()
        }

        orgRepository.update(entity)
        val members = orgRepository.listRelationsByOrgId(entity.id).size.toLong()

        toResp(entity, members)
    }

    override fun deleteOrg(enterpriseId: Long?, orgUuid: String?) {
        unitOfWork.execute {
            orgRepository.lockTenant(enterpriseId)
            val entity = requireOrg(enterpriseId, orgUuid)

            if (orgRepository.countChildren(entity.id) > 0) {
                throw badRequest("存在子节点，不能删除")
            }

            if (!orgRepository.listRelationsByOrgId(entity.id).isEmpty()) {
                throw badRequest("节点仍有成员，请先移出成员")
            }

            orgRepository.deleteById(entity.id)
        }
    }

    override fun listMembers(enterpriseId: Long?, orgUuid: String?): List<OrgMemberSummary> {
        val entity = requireOrg(enterpriseId, orgUuid)
        val identityIds: List<String?> = orgRepository.listRelationsByOrgId(entity.id).stream()
            .map(OrgMemberRelation::identityId)
            .toList()
        if (identityIds.isEmpty()) {
            return listOf()
        }

        val summaries = identityDirectory.listByUuids(enterpriseId, identityIds)
            .associateBy { it.uuid() }

        return identityIds.stream()
            .map { summaries[it] }
            .filter(Objects::nonNull) // 身份行缺失（异常数据）：降级跳过，不阻断列表
            .map { summary ->
                // 上游 filter(Objects::nonNull) 已保证非空；!! 仅补 Kotlin 类型收窄
                val s = summary!!
                OrgMemberSummary(s.uuid(), s.displayName())
            }
            .toList()
    }

    override fun assignMembers(req: OrgAssignMembersReq): List<OrgMemberSummary> = unitOfWork.execute {
        orgRepository.lockTenant(req.enterpriseId())
        val entity = requireOrg(req.enterpriseId(), req.orgUuid())
        val requested: List<String?> = req.identityUuids() ?: listOf()
        // 去重保序：同一 uuid 重复出现只挂一次
        val distinctUuids: Set<String?> = LinkedHashSet(requested)
        // uuid 锚（等保）：挂人的值 = 身份行 uuid，关系行 identity_id 直存 uuid
        val identityIds: MutableList<String> = ArrayList(distinctUuids.size)

        for (identityUuid in distinctUuids) {
            if (identityUuid == null || identityUuid.isBlank()) {
                throw badRequest("成员 uuid 不能为空")
            }
            val identity = identityDirectory.listByUuids(req.enterpriseId(), listOf(identityUuid.trim())).firstOrNull()
            if (identity == null) {
                throw badRequest("成员不存在: " + identityUuid)
            }

            identityIds.add(identityUuid.trim())
        }

        orgRepository.replaceRelations(entity.id, req.enterpriseId(), identityIds)

        listMembers(req.enterpriseId(), req.orgUuid())
    }

    // ==================== 校验与换算 ====================

    private fun requireOrg(enterpriseId: Long?, orgUuid: String?): OrgEntity {
        val entity = findByUuidOrNull(orgUuid)

        if (entity == null || entity.enterpriseId != enterpriseId) {
            // 跨企业探测与不存在同响应，避免节点存在性外泄
            throw NoSuchElementException("组织节点不存在")
        }

        return entity
    }


    private fun findByUuidOrNull(orgUuid: String?): OrgEntity? {
        if (orgUuid == null || orgUuid.isBlank()) {
            return null
        }

        val trimmed = orgUuid.trim()
        try {
            java.util.UUID.fromString(trimmed)
        } catch (ex: IllegalArgumentException) {
            return null
        }

        return orgRepository.findByUuid(trimmed).orElse(null)
    }

    private fun resolveParentId(enterpriseId: Long?, parentUuid: String?): Long? {
        if (parentUuid == null || parentUuid.isBlank()) {
            return null // 根节点
        }

        val parent = findByUuidOrNull(parentUuid)
        if (parent == null || parent.enterpriseId != enterpriseId) {
            throw badRequest("父节点不存在")
        }

        return parent.id
    }

    private fun requireNoCycle(entity: OrgEntity, newParentId: Long?) {
        var cursor = newParentId
        val visited: MutableSet<Long> = HashSet()

        while (cursor != null && visited.add(cursor)) {
            if (cursor == entity.id) {
                throw badRequest("不能把节点移动到自己或自己的后代下")
            }

            cursor = orgRepository.findById(cursor).map(OrgEntity::parentId).orElse(null)
        }
    }


    private fun requireUniqueName(enterpriseId: Long?, parentId: Long?, name: String, excludeOrgId: Long?) {
        val duplicated = orgRepository.listByEnterpriseId(enterpriseId).stream()
            .anyMatch { org ->
                org.id != excludeOrgId
                        && Objects.equals(org.parentId, parentId)
                        && name == org.name
            }
        if (duplicated) {
            throw badRequest("同级下已存在同名节点: " + name)
        }
    }

    private fun toResp(entity: OrgEntity, memberCount: Long): OrgResp {
        val parentUuid = if (entity.parentId == null) null
        else orgRepository.findById(entity.parentId).map(OrgEntity::uuid).orElse(null)
        return OrgResp(
            entity.uuid, entity.name, parentUuid,
            entity.sortOrder, entity.active, memberCount
        )
    }

    companion object {
        private fun normalizeName(name: String?): String {
            val normalized = name?.trim() ?: ""
            if (normalized.isEmpty()) {
                throw badRequest("节点名不能为空")
            }
            return normalized
        }

        private fun badRequest(msg: String): IllegalArgumentException {
            return IllegalArgumentException(msg)
        }
    }
}
