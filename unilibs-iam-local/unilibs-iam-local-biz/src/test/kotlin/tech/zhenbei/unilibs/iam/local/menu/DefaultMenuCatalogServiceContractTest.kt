package tech.zhenbei.unilibs.iam.local.menu

import tech.zhenbei.unilibs.iam.menu.MenuCatalogService
import tech.zhenbei.unilibs.iam.menu.MenuDefinition
import tech.zhenbei.unilibs.iam.menu.MenuManagedUpdate
import tech.zhenbei.unilibs.iam.menu.contract.MenuCatalogServiceContractTestBase

/**
 * local 供应方菜单目录达标：默认服务 + 内存存储跑供应方 TCK 同一组向量
 * （其余供应方实现可继承同一基座跑绿）。
 */
class DefaultMenuCatalogServiceContractTest : MenuCatalogServiceContractTestBase() {

    private val store = InMemoryMenuCatalogStore()

    override fun plant(rows: List<MenuDefinition>) {
        rows.forEach { store.rows[it.code] = it }
    }

    override fun newService(): MenuCatalogService = DefaultMenuCatalogService(store)
}

/** 契约台内存存储：只动载荷给出的轴，权限码三态（设码/清门/不动）。 */
private class InMemoryMenuCatalogStore : MenuCatalogStore {

    val rows = LinkedHashMap<String, MenuDefinition>()

    override fun findAll(): List<MenuDefinition> = rows.values.toList()

    override fun findByCode(code: String): MenuDefinition? = rows[code]

    override fun updateManaged(update: MenuManagedUpdate): Int {
        val current = rows[update.code] ?: return 0

        val permissionCode = when {
            update.clearPermissionCode -> null
            update.permissionCode != null -> update.permissionCode
            else -> current.permissionCode
        }

        rows[update.code] = MenuDefinition(
            current.code, current.parentCode, current.label, current.labelEn, current.router, current.icon,
            update.order ?: current.order, current.type, update.enabled ?: current.enabled,
            permissionCode, current.capabilityKey,
        )

        return 1
    }
}
