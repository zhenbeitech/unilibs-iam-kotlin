package tech.zhenbei.unilibs.iam.local.org.service.impl

import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.iam.local.org.domain.entity.OrgEntity
import tech.zhenbei.unilibs.iam.local.org.repository.OrgRepository
import tech.zhenbei.unilibs.iam.org.port.OrgSyncPort
import tech.zhenbei.unilibs.iam.org.port.OrgSyncPort.OrgNodeIntent
import java.util.*

/**
 * {@link OrgSyncPort} 单实现：渠道部门树 → IAM 组织树的 reconcile。
 *
 * <p>处理顺序自上而下（父键先解析）；无映射键按「目标父节点下同名认领 → 新建」
 * 落位，认领语义让 console 手建部门与渠道树自然合一。改名/移动直接跟随上游；
 * 移动带环守卫（把节点移进自己的后代时放弃移动、保留其余字段，计为该键失败）。
 * 单键失败只缺席该键的返回映射，不阻断其余键（同步逐条隔离）。
 */
abstract class AbstractOrgSyncService(
    private val orgRepository: OrgRepository,
    private val work: tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork
) : OrgSyncPort {

    override fun reconcile(enterpriseId: Long, intents: List<OrgNodeIntent>): Map<Long, Long> =
        work.execute { orgRepository.lockTenant(enterpriseId); reconcileInternal(enterpriseId, intents) }

    override fun syncMemberships(enterpriseId: Long, memberships: Map<Long, Set<String>>) {
        work.execute { orgRepository.lockTenant(enterpriseId); syncMembershipsInternal(enterpriseId, memberships) }
    }

    private fun reconcileInternal(enterpriseId: Long?, intents: List<OrgNodeIntent>?): Map<Long, Long> {
        if (intents == null || intents.isEmpty()) {
            return mapOf()
        }
        val existingOrgs = orgRepository.listByEnterpriseId(enterpriseId)
        val orgById: MutableMap<Long?, OrgEntity> = LinkedHashMap()
        val childrenByParent: MutableMap<Long?, MutableList<OrgEntity>> = HashMap()
        for (org in existingOrgs) {
            orgById[org.id] = org
            childrenByParent.computeIfAbsent(org.parentId) { ArrayList() }.add(org)
        }

        val intentByKey: MutableMap<Long, OrgNodeIntent> = LinkedHashMap()
        for (intent in intents) {
            intentByKey.putIfAbsent(intent.externalKey(), intent)
        }

        val orgIdByExternalKey: MutableMap<Long, Long> = LinkedHashMap()
        val visited: MutableSet<Long> = HashSet()
        for (intent in intents) {
            place(
                intent, intentByKey, orgIdByExternalKey, visited, 0,
                enterpriseId, orgById, childrenByParent
            )
        }
        return orgIdByExternalKey
    }

    /**
     * 深度优先放置：父键先递归（深度兜底防环），再处理自身。
     */
    private fun place(
        intent: OrgNodeIntent, intentByKey: Map<Long, OrgNodeIntent>,
        orgIdByExternalKey: MutableMap<Long, Long>, visited: MutableSet<Long>, depth: Int,
        enterpriseId: Long?, orgById: MutableMap<Long?, OrgEntity>,
        childrenByParent: MutableMap<Long?, MutableList<OrgEntity>>
    ) {
        val key = intent.externalKey()
        if (!visited.add(key) || depth > 64) {
            return
        }
        val parentKey = normalizedParentKey(intent, intentByKey)
        if (parentKey != null) {
            val parent = intentByKey[parentKey]
            if (parent != null) {
                place(
                    parent, intentByKey, orgIdByExternalKey, visited, depth + 1,
                    enterpriseId, orgById, childrenByParent
                )
            }
            if (!orgIdByExternalKey.containsKey(parentKey)) {
                log.warn("[org-sync] 部门键 {} 的父键 {} 未能落位，跳过", key, parentKey)
                return
            }
        }
        val parentOrgId = if (parentKey == null) null else orgIdByExternalKey[parentKey]
        orgIdByExternalKey[key] = upsert(intent, parentOrgId, enterpriseId, orgById, childrenByParent)
    }

    private fun upsert(
        intent: OrgNodeIntent, parentOrgId: Long?, enterpriseId: Long?,
        orgById: MutableMap<Long?, OrgEntity>,
        childrenByParent: MutableMap<Long?, MutableList<OrgEntity>>
    ): Long {
        val name = intent.name().trim()
        val sortOrder = intent.sortOrder() ?: 0
        val existing = resolveExisting(intent, parentOrgId, enterpriseId, orgById)
        if (existing != null) {
            var changed = false
            if (name.isNotEmpty() && name != existing.name) {
                existing.name = name
                changed = true
            }
            if (existing.sortOrder == null || existing.sortOrder != sortOrder) {
                existing.sortOrder = sortOrder
                changed = true
            }
            val currentParent = existing.parentId
            if (currentParent != parentOrgId && !wouldCycle(existing, parentOrgId, orgById)) {
                existing.parentId = parentOrgId
                changed = true
            }
            if (changed) {
                orgRepository.update(existing)
            }
            // 既有行必有 id；原 Java 隐式装箱返回，Kotlin 以 !! 保持（此处无 null 路径）
            return existing.id!!
        }
        val created = OrgEntity()
        created.enterpriseId = enterpriseId
        created.parentId = parentOrgId
        created.name = if (name.isEmpty()) "未命名部门" else name
        created.sortOrder = sortOrder
        created.active = true
        created.id = orgRepository.save(created)
        orgById[created.id] = created
        childrenByParent.computeIfAbsent(parentOrgId) { ArrayList() }.add(created)
        // save 后主键必然回填；原 Java 隐式装箱返回，!! 无触发路径
        return created.id!!
    }

    /**
     * 既有映射可用（同企业）则跟名；否则目标父节点下同名认领。
     */
    private fun resolveExisting(
        intent: OrgNodeIntent, parentOrgId: Long?, enterpriseId: Long?,
        orgById: Map<Long?, OrgEntity>
    ): OrgEntity? {
        if (intent.existingOrgId() != null) {
            val mapped = orgById[intent.existingOrgId()]
            if (mapped != null && mapped.enterpriseId == enterpriseId) {
                return mapped
            }
        }
        val name = intent.name().trim()
        for (org in orgById.values) {
            if (enterpriseId == org.enterpriseId
                && org.parentId == parentOrgId
                && name == org.name
            ) {
                return org
            }
        }
        return null
    }

    private fun wouldCycle(entity: OrgEntity, newParentId: Long?, orgById: Map<Long?, OrgEntity>): Boolean {
        var cursor = newParentId
        val seen: MutableSet<Long?> = HashSet()
        while (cursor != null && seen.add(cursor)) {
            if (cursor == entity.id) {
                log.warn("[org-sync] 节点 {} 移动到自身后代下，放弃移动", entity.id)
                return true
            }
            val parent = orgById[cursor]
            cursor = parent?.parentId
        }
        return false
    }

    private fun syncMembershipsInternal(enterpriseId: Long?, memberships: Map<Long, Set<String>>?) {
        if (memberships == null || memberships.isEmpty()) {
            return
        }
        for (entry in memberships.entries) {
            val orgId = entry.key
            val identityIds = entry.value
            val ordered: MutableList<String> = ArrayList(LinkedHashSet(identityIds))
            ordered.removeIf(Objects::isNull)
            orgRepository.replaceRelations(orgId, enterpriseId, ordered)
        }
    }

    companion object {
        private val log = LoggerFactory.getLogger(DefaultOrgSyncService::class.java)

        /**
         * 自环父键（根部门 parent=自身）按根处理。
         */
        private fun normalizedParentKey(intent: OrgNodeIntent, intentByKey: Map<Long, OrgNodeIntent>): Long? {
            val parentKey = intent.parentExternalKey()
            if (parentKey == null || parentKey == intent.externalKey()) {
                return null
            }
            // 父键不在本次 intents 里：视为根（渠道树顶端被裁剪时保底）
            return if (intentByKey.containsKey(parentKey)) parentKey else null
        }
    }
}
