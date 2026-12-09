package tech.zhenbei.unilibs.iam.tool

/**
 * 工具义务执行器（PEP 落地 `mask_fields` 值掩码 + `max_rows` 行数截断）。
 *
 * 无状态纯函数集，可单例复用。输入是 JSON 树（`Map<*, *>` / `List<*>` /
 * `String` / `Number` / `Boolean` / `null`），输出是同构**新**树——绝不改入参；
 * `Map` 键对象原样保留（不重命名不重写）。
 *
 * <p><b>执行顺序钉死</b>：{@link #apply} = 先 {@link #applyMaskFields} 后
 * {@link #applyMaxRows}；`_truncated*` 标记在 mask 之后写入，永不被 mask。
 *
 * <p><b>mask 规则</b>：递归全树；键命中判定 =
 * `maskFields.any { it.equals(key.toString(), ignoreCase = true) }`（大小写不敏感
 * 精确命中）；命中键的非 null 值整体替换 {@link #MASK_VALUE}（对象/数组也整体
 * 替换、不递归其内）；`null` 非非空标量（String/Number/Boolean 且非 null）→
 * 原样保留。
 *
 * <p><b>max_rows 规则</b>：标准集合包装键 {@link #COLLECTION_KEYS}（精确小写匹配）
 * 仅在深度 ≤ {@link #MAX_CHECK_DEPTH} 的对象上检查。深度规则（钉死单句）：任一键值
 * 的深度 = 持有它的 map 的深度 + 1（map→成员边界 +1），List 边界 +0，故 List 元素
 * 与其所属 List 值同层；根对象为第 0 层。例：`{"a":{"b":{"items":[{"data":[…]}]}}}`
 * 中 items 值与其元素 map 均在第 3 层（b=2，+1），故元素 map 上的 `data` 键在深度
 * 3 的对象上检查 → 超出范围、不截断（边界测试已机器钉死）。仅当
 * `array.size > maxRows` 才截断（保留前 maxRows 个元素，元素继续递归处理）；
 * 根为数组时直接截断，无包装对象 → 不写任何标记。
 *
 * <p><b>标记与同级收敛（两语言 KDoc/注释同文）</b>：标记只写入「持有被截断数组的
 * 包装对象」，不写根（除非根就是包装对象）；`has_more` 仅当同级存在布尔型
 * `has_more` 时置 `false`；`pagination.pages` 仅当同级存在含 `page` 与 `pages`
 * 的 `pagination` 对象时收敛为 `pagination.page`；`total` 等其余同级元数据不动。
 *
 * <p>行为规范 = 跨语言一致性向量表 V1–V14（conformance vectors，内部验收语料），
 * 由 {@code ToolObligationEnforcerTest} 全量钉死；TypeScript 侧实现必须对同表
 * 输入产出一致结构。
 */
class ToolObligationEnforcer {

    /**
     * 组合入口：先 mask 后 truncate（顺序钉死，不可调换）。
     * obligations 为 null → 双义务缺省（空 mask + 不限行）→ 结构相等透传，不抛异常。
     */
    fun apply(node: Any?, obligations: ToolObligations?): Any? =
        applyMaxRows(applyMaskFields(node, obligations?.maskFields ?: emptySet()), obligations?.maxRows)

    /** `mask_fields` 值掩码（递归纯函数，返回新结构）。 */
    fun applyMaskFields(node: Any?, maskFields: Collection<String>): Any? =
        maskNode(node, maskFields)

    /**
     * `max_rows` 行数截断（递归纯函数，返回新结构）。
     * maxRows 为 null → 不限行（透传）；maxRows = 0 → 范围内（深度 ≤
     * {@link #MAX_CHECK_DEPTH} 的标准包装键）非空标准集合截为空数组并在包装对象上写
     * 标记；根数组截为空数组但不写标记（根数组路径不写标记）；maxRows < 0 → 入口
     * {@code require} 立即抛错（fail-loud，TS 镜像同语义），绝不懒到 subList 负
     * 索引（其异常类型随 JDK 版本漂移）。经 `ToolObligations.fromWire` 取值时
     * 负值 / 超界已被拒绝，此为直连防御语义。
     */
    fun applyMaxRows(node: Any?, maxRows: Int?): Any? {
        require(maxRows == null || maxRows >= 0) {
            "applyMaxRows: maxRows must be non-negative (got $maxRows)"
        }
        return when (node) {
            // 根数组：直接截断，无包装对象 → 不写任何标记（V5）
            is List<*> -> {
                val kept = if (maxRows != null && node.size > maxRows) node.subList(0, maxRows) else node
                truncateList(kept, maxRows, depth = 0)
            }
            else -> truncateNode(node, maxRows, depth = 0)
        }
    }

    // ------------------------------------------------------------------
    // mask_fields：递归全树，命中键的非 null 值整体替换，null 保留
    // ------------------------------------------------------------------

    private fun maskNode(node: Any?, maskFields: Collection<String>): Any? = when (node) {
        is Map<*, *> -> {
            val out = LinkedHashMap<Any?, Any?>(node.size)
            for ((key, value) in node) {
                val hit = maskFields.any { it.equals(key.toString(), ignoreCase = true) }
                out[key] = if (hit && value != null) MASK_VALUE else maskNode(value, maskFields)
            }
            out
        }
        is List<*> -> node.map { maskNode(it, maskFields) }
        else -> node
    }

    // ------------------------------------------------------------------
    // max_rows：标准键只在深度 ≤ MAX_CHECK_DEPTH 的对象上检查；
    // 遍历统一递归（克隆全树），只有截断发生时才写标记/收敛同级元数据
    // ------------------------------------------------------------------

    private fun truncateNode(node: Any?, maxRows: Int?, depth: Int): Any? = when (node) {
        is Map<*, *> -> truncateMap(node, maxRows, depth)
        is List<*> -> truncateList(node, maxRows, depth)
        else -> node
    }

    private fun truncateMap(map: Map<*, *>, maxRows: Int?, depth: Int): Map<Any?, Any?> {
        val out = LinkedHashMap<Any?, Any?>(map.size)
        var truncated = false
        for ((key, value) in map) {
            val limit = maxRows
            if (limit != null && depth <= MAX_CHECK_DEPTH &&
                key.toString() in COLLECTION_KEYS && value is List<*>
            ) {
                val rows = value as List<*>
                if (rows.size > limit) {
                    truncated = true
                    out[key] = truncateList(rows.subList(0, limit), limit, depth + 1)
                } else {
                    out[key] = truncateList(rows, limit, depth + 1)
                }
            } else {
                out[key] = truncateNode(value, limit, depth + 1)
            }
        }
        if (truncated) {
            out[KEY_TRUNCATED] = true
            out[KEY_TRUNCATED_MAX_ROWS] = maxRows
            convergeSiblings(out)
        }
        return out
    }

    /** List 边界 +0：元素与本 List 值同层（+1 已发生在持有本 List 的 map→成员边界）；根数组以 depth 0 调用 → 其元素为第 0 层。 */
    private fun truncateList(list: List<*>, maxRows: Int?, depth: Int): List<Any?> =
        ArrayList<Any?>(list.size).apply { for (element in list) add(truncateNode(element, maxRows, depth)) }

    /**
     * 截断发生时的同级元数据收敛（只作用于持有被截断数组的包装对象自身）：
     * 布尔型 `has_more` → false（非布尔原样，V13）；含 `page` 与 `pages` 的
     * `pagination` → `pages = page`（V7；无 page/pages 整体不动，V11）。
     * 入参 out 是本执行器新建的 map，原地改写安全。
     */
    private fun convergeSiblings(out: LinkedHashMap<Any?, Any?>) {
        if (out[KEY_HAS_MORE] is Boolean) out[KEY_HAS_MORE] = false
        val pagination = out[KEY_PAGINATION]
        if (pagination is Map<*, *> && pagination.containsKey(KEY_PAGE) && pagination.containsKey(KEY_PAGES)) {
            val page = pagination[KEY_PAGE]
            if (pagination is MutableMap<*, *>) {
                @Suppress("UNCHECKED_CAST")
                (pagination as MutableMap<Any?, Any?>)[KEY_PAGES] = page
            }
        }
    }

    companion object {

        /** 命中 mask 键的非 null 值的替换值。 */
        const val MASK_VALUE = "***"

        /** 标准集合包装键（精确小写匹配）。 */
        val COLLECTION_KEYS: Set<String> = setOf("items", "data", "rows", "list", "records")

        /** 截断标记键（写入持有被截断数组的包装对象）。 */
        const val KEY_TRUNCATED = "_truncated"

        /** 截断上限标记键（值为生效的 max_rows）。 */
        const val KEY_TRUNCATED_MAX_ROWS = "_truncated_max_rows"

        /** 标准键检查的最大对象深度（根对象 = 第 0 层）。 */
        const val MAX_CHECK_DEPTH = 2

        // 同级收敛目标键（不对外发布，行为由向量表钉死）
        private const val KEY_HAS_MORE = "has_more"
        private const val KEY_PAGINATION = "pagination"
        private const val KEY_PAGE = "page"
        private const val KEY_PAGES = "pages"
    }
}
