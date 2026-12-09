package tech.zhenbei.unilibs.iam.local.org.domain.entity

class OrgEntity {
    var id: Long? = null

    /**
     * 对外不透明唯一标识；具体生成策略由持久化适配决定，数值 id 仅内部使用
     */
    var uuid: String? = null
    var enterpriseId: Long? = null
    var parentId: Long? = null
    var name: String? = null
    var sortOrder: Int? = null
    var active: Boolean = false
}
