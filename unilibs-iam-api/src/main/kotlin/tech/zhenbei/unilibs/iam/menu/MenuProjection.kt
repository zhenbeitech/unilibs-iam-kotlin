package tech.zhenbei.unilibs.iam.menu

/**
 * 菜单导航投影的共享规则（供应方中立）：三段式过滤修剪，语义复刻 console 前端
 * menus.ts applyCapabilityFilter 与 iam_menus 下发投影。
 *
 * <ol>
 *   <li>逐项门：类型可下发（[MenuType.issuable]）且三轴门通过（[MenuGate.passes]）；</li>
 *   <li>空组修剪：过滤后无可见子的 Catalog 组剔除；</li>
 *   <li>连带修剪：父组不在保留集（含父不在树中）的行剔除。</li>
 * </ol>
 *
 * <p>local 与外部 IAM 两种供应方共用本规则 = 下发结果逐字节等价（供应方契约测试锁死）。
 */
object MenuProjection {

    /** 三段式投影；行序保持入参序（目录序）。 */
    @JvmStatic
    fun visible(
        rows: List<MenuDefinition>,
        permissionCodes: Set<String>?,
        enabledCapabilities: Set<String>?,
    ): List<MenuDefinition> {
        val codes = permissionCodes.orEmpty()
        val capabilities = enabledCapabilities.orEmpty()

        // ① 逐项门（类型 + 三轴）
        val afterGate = rows.filter { row -> row.type.issuable && row.gate().passes(codes, capabilities) }

        // ② 空组修剪：过滤后仍有可见子的 Catalog 组才保留
        val parentCodes = afterGate.mapNotNull { it.parentCode }.toSet()
        val afterEmptyGroups = afterGate.filter { row ->
            row.type != MenuType.CATALOG || parentCodes.contains(row.code)
        }

        // ③ 连带修剪：父组已不在保留集（含父不在树中）的行剔除
        val keptGroupCodes = afterEmptyGroups
            .filter { it.type == MenuType.CATALOG }
            .map { it.code }
            .toSet()

        return afterEmptyGroups.filter { row ->
            row.parentCode == null || keptGroupCodes.contains(row.parentCode)
        }
    }
}
