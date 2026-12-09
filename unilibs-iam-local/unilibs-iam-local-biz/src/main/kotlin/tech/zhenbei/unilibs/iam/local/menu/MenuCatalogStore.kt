package tech.zhenbei.unilibs.iam.local.menu

import tech.zhenbei.unilibs.iam.menu.MenuDefinition
import tech.zhenbei.unilibs.iam.menu.MenuManagedUpdate

/**
 * 本地菜单目录存储端口：local 供应方的
 * [tech.zhenbei.unilibs.iam.menu.MenuCatalogService] 默认实现经本端口读写目录。
 *
 * <p>适配边界：tier 等存储切面（如 iam_menus 的 `tier='enterprise'` 过滤）、DO 映射与
 * SQL 属宿主适配层；[findAll] 返回全量行且行序即目录序（存储序 (order, code)），
 * [updateManaged] 返回影响行数（0 = 未命中，由服务层转
 * [tech.zhenbei.unilibs.iam.menu.MenuNotFoundException]）。
 */
interface MenuCatalogStore {

    /** 全量行快照（管理面视角：含停用行与非下发类型行）。 */
    fun findAll(): List<MenuDefinition>

    fun findByCode(code: String): MenuDefinition?

    /** 管理面更新（只动载荷给出的轴）；返回影响行数。 */
    fun updateManaged(update: MenuManagedUpdate): Int
}
