package tech.zhenbei.unilibs.iam.org.service

import tech.zhenbei.unilibs.iam.org.domain.req.OrgAssignMembersReq
import tech.zhenbei.unilibs.iam.org.domain.req.OrgCreateReq
import tech.zhenbei.unilibs.iam.org.domain.req.OrgUpdateReq
import tech.zhenbei.unilibs.iam.org.domain.resp.OrgMemberSummary
import tech.zhenbei.unilibs.iam.org.domain.resp.OrgResp

/** Tenant-scoped organization tree and identity membership use cases. */
@JvmSuppressWildcards
interface OrgService {
    fun createOrg(req: OrgCreateReq): OrgResp
    fun listOrgs(enterpriseId: Long?): List<OrgResp>
    fun updateOrg(req: OrgUpdateReq): OrgResp
    fun deleteOrg(enterpriseId: Long?, orgUuid: String?)
    fun listMembers(enterpriseId: Long?, orgUuid: String?): List<OrgMemberSummary>
    fun assignMembers(req: OrgAssignMembersReq): List<OrgMemberSummary>
}
