package tech.zhenbei.unilibs.iam.menu

/**
 * 目录读取查询（[MenuCatalogService.catalog]）。
 *
 * <p>缺省全量：不筛类型、含停用行——管理面视角（与 iam_menus 管理端语义一致）。
 */
class MenuQuery(
    type: MenuType?,
    includeDisabled: Boolean?,
) {
    val type: MenuType? = type

    val includeDisabled: Boolean = includeDisabled ?: true

    fun type(): MenuType? = type

    fun includeDisabled(): Boolean = includeDisabled

    override fun equals(other: Any?): Boolean = other is MenuQuery &&
            type == other.type && includeDisabled == other.includeDisabled

    override fun hashCode(): Int =
        arrayOf<Any?>(type, includeDisabled).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "MenuQuery[type=$type, includeDisabled=$includeDisabled]"

    companion object {

        /** 全量缺省（管理面）：全类型、含停用行。 */
        @JvmStatic
        fun all(): MenuQuery = MenuQuery(null, true)

        /** 按类型筛（含停用行）。 */
        @JvmStatic
        fun ofType(type: MenuType): MenuQuery = MenuQuery(type, true)
    }
}
