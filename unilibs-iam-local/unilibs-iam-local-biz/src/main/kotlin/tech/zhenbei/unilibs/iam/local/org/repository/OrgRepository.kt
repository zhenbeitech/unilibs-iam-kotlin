package tech.zhenbei.unilibs.iam.local.org.repository

import tech.zhenbei.unilibs.iam.local.org.domain.entity.OrgEntity
import tech.zhenbei.unilibs.iam.local.org.domain.entity.OrgMemberRelation
import java.util.*

interface OrgRepository {

    /** Serialize the entire tenant tree until transaction completion, including an empty tree. */
    fun lockTenant(enterpriseId: Long?)

    fun save(entity: OrgEntity): Long?

    /**
     * 全字段更新；适配器负责刷新更新时间。
     */
    fun update(entity: OrgEntity)

    fun findById(id: Long?): Optional<OrgEntity>

    fun findByUuid(uuid: String?): Optional<OrgEntity>

    fun listByEnterpriseId(enterpriseId: Long?): List<OrgEntity>

    fun countChildren(parentId: Long?): Long

    fun deleteById(id: Long?)

    fun listRelationsByOrgId(orgId: Long?): List<OrgMemberRelation>

    fun listRelationsByEnterpriseId(enterpriseId: Long?): List<OrgMemberRelation>

    /**
     * 整体替换节点的成员集合（先删后插；量级为单部门人数，无批量必要）。
     */
    fun replaceRelations(orgId: Long?, enterpriseId: Long?, staffIds: List<String>)
}
