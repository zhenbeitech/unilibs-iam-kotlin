package tech.zhenbei.unilibs.iam.local.menu

import tech.zhenbei.unilibs.iam.menu.*
import java.util.concurrent.atomic.AtomicReference

/**
 * local 供应方的菜单目录默认服务：存储端口快照 +
 * [MenuProjection] 共享规则 + TTL 行缓存。
 *
 * <p>行为对齐消费方存量的控制台菜单目录服务（2026-10-22 前身）：目录是部署
 * 全局低频变更配置，快照带 TTL 读穿透（缺省 60s），[updateManaged] 成功后立即失效
 * 并重读，保证调整后 [visible]/[catalog] 立即可见新状态。菜单行内存共享规则与
 * 外部 IAM 供应方一致（供应方契约测试同向量锁死）。
 */
class DefaultMenuCatalogService(
    private val store: MenuCatalogStore,
    private val cacheTtlMillis: Long = DEFAULT_CACHE_TTL_MILLIS,
) : MenuCatalogService {

    private val snapshot = AtomicReference<List<MenuDefinition>?>(null)

    @Volatile
    private var loadedAt: Long = 0L

    override fun catalog(query: MenuQuery): List<MenuDefinition> {
        val rows = loadAll()

        val byType = rows.filter { query.type == null || it.type == query.type }

        return if (query.includeDisabled) byType else byType.filter { it.enabled }
    }

    override fun visible(permissionCodes: Set<String>, enabledCapabilities: Set<String>): List<MenuDefinition> =
        MenuProjection.visible(loadAll(), permissionCodes, enabledCapabilities)

    override fun updateManaged(update: MenuManagedUpdate): MenuDefinition {
        if (store.updateManaged(update) == 0) {
            throw MenuNotFoundException(update.code)
        }

        evict()

        return store.findByCode(update.code) ?: throw MenuNotFoundException(update.code)
    }

    /** 手动失效快照（写路径之外的管理操作后调用；TTL 到期自动失效）。 */
    fun evict() {
        snapshot.set(null)
        loadedAt = 0L
    }

    private fun loadAll(): List<MenuDefinition> {
        val cached = snapshot.get()

        if (cached != null && System.currentTimeMillis() - loadedAt <= cacheTtlMillis) {
            return cached
        }

        val reloaded = store.findAll()

        snapshot.set(reloaded)
        loadedAt = System.currentTimeMillis()

        return reloaded
    }

    companion object {

        /** 菜单表低频变更，60s 足够抹平管理面写后可见性。 */
        const val DEFAULT_CACHE_TTL_MILLIS: Long = 60_000L
    }
}
