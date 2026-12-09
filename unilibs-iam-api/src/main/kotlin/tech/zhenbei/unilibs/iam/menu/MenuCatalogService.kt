package tech.zhenbei.unilibs.iam.menu

/**
 * 菜单目录能力契约（供应方职责划分）：读完整目录、按已解析的主体权限集
 * 与企业能力集生成导航投影、调整可管理菜单。
 *
 * <p>主体边界：本契约不做主体解析——「主体持有哪些权限码 / 企业启用哪些能力」由调用方
 * 按模式解析完毕后传入（local = 会话回填，外部 IAM = 远端权威结果），[visible] 只做组合过滤
 * （规则在 [MenuProjection]，两供应方共用）。
 *
 * <p>供应方分工：
 * <ul>
 *   <li>local：实现读本地菜单存储（unilibs-iam-local 的 [tech.zhenbei.unilibs.iam.local.menu.MenuCatalogStore]
 *       端口 + Default 服务）；</li>
 *   <li>外部 IAM：调外部 IAM 菜单端口或读本地投影，更新回远端；远端目录只读时
 *       [updateManaged] 抛 [MenuUpdateNotSupportedException]；</li>
 *   <li>任一供应方未命中目标行抛 [MenuNotFoundException]。</li>
 * </ul>
 *
 * <p>HTTP 线模型（Resp/Req）与菜单种子是宿主产物，不属本契约。
 */
interface MenuCatalogService {

    /** 目录全量读（缺省管理面视角：全类型、含停用行，行序即存储序）。 */
    fun catalog(): List<MenuDefinition> = catalog(MenuQuery.all())

    /** 目录按查询读。 */
    fun catalog(query: MenuQuery): List<MenuDefinition>

    /**
     * 导航投影：catalog × 权限码集 × 能力集（三段式过滤修剪见 [MenuProjection]）。
     * 需要树形时可对结果 [MenuTree.build]。
     */
    fun visible(permissionCodes: Set<String>, enabledCapabilities: Set<String>): List<MenuDefinition>

    /** 管理面调整（只动给出的轴）；供应方须保证调整后 [visible]/[catalog] 立即可见新状态。 */
    fun updateManaged(update: MenuManagedUpdate): MenuDefinition
}
