package tech.zhenbei.unilibs.iam.tool

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/**
 * `ToolObligationEnforcer` 跨语言一致性向量表 V1–V14 全量测试。
 *
 * 绑定规范：Kotlin（本文件）与 TypeScript 实现使用完全相同的输入/期望，
 * 两端实现必须对同表输入产出结构一致的结果。
 *
 * 表级约定：除非向量注明，`maskFields = ["phone", "mobile"]`、`maxRows = 2`；
 * 标准集合包装键 `{items, data, rows, list, records}` 精确小写匹配；`mask_fields`
 * 键名大小写不敏感精确命中；执行顺序固定 = 先 mask 后 truncate（`_truncated*`
 * 标记在 mask 之后写入，永不被 mask）；执行器必须返回新结构、不改入参。
 *
 * 补充钉死语义（两语言 KDoc/注释同文）：`has_more` 仅当同级存在布尔型 `has_more`
 * 时置 `false`；`pagination.pages` 仅当同级存在含 `page` 与 `pages` 的 `pagination`
 * 对象时收敛为 `pagination.page`；标记只写入「持有被截断数组的包装对象」，不写根
 * （除非根就是包装对象）。
 */
class ToolObligationEnforcerTest {

    /** 向量表条目（结构与一致性向量表逐字对应）。 */
    private data class Vector(
        val id: String,
        val input: Any?,
        val maskFields: Set<String>,
        val maxRows: Int?,
        val expected: Any?,
    )

    private val enforcer = ToolObligationEnforcer()

    private val defaultMask: Set<String> = setOf("phone", "mobile")

    private fun obligations(maskFields: Set<String>, maxRows: Int?): ToolObligations =
        ToolObligations(DataScopeObligation.fromWire("self", null, null, null), maskFields, maxRows)

    /** 深拷贝：防变异断言的对照副本（向量输入树只含 Map/List/标量/null）。 */
    private fun deepCopy(node: Any?): Any? = when (node) {
        is Map<*, *> -> LinkedHashMap<Any?, Any?>(node.size).apply {
            for ((k, v) in node) put(k, deepCopy(v))
        }
        is List<*> -> node.map { deepCopy(it) }
        else -> node
    }

    // V8–V10 输入（期望 = 输入的独立深拷贝，二者结构逐字同表）
    private val v8Input: Map<String, Any?> =
        mapOf("a" to mapOf("b" to mapOf("c" to mapOf("items" to listOf(1, 2, 3)))))
    private val v9Input: Map<String, Any?> = mapOf("entries" to listOf(1, 2, 3), "note" to "items")
    private val v10Input: Map<String, Any?> = mapOf("items" to listOf(1, 2))

    private val vectors: List<Vector> = listOf(
        // V1：大小写不敏感命中；键名原样保留；非目标标量不动；嵌套递归生效
        Vector(
            "V1",
            mapOf(
                "user" to mapOf("Phone" to "13800000000", "name" to "alice", "tags" to listOf("a")),
                "MOBILE" to 12345,
            ),
            defaultMask, 2,
            mapOf(
                "user" to mapOf("Phone" to "***", "name" to "alice", "tags" to listOf("a")),
                "MOBILE" to "***",
            ),
        ),
        // V2：对象/数组值整体替换 "***"
        Vector(
            "V2",
            mapOf("phone" to mapOf("hidden" to 1), "mobile" to listOf(1, 2), "keep" to 3),
            defaultMask, 2,
            mapOf("phone" to "***", "mobile" to "***", "keep" to 3),
        ),
        // V3：null 非非空标量 → 不动；Boolean 是非空标量 → 掩码
        Vector(
            "V3",
            mapOf<String, Any?>("phone" to null, "mobile" to false),
            defaultMask, 2,
            mapOf<String, Any?>("phone" to null, "mobile" to "***"),
        ),
        // V4：数组内递归生效（items 长度 == maxRows，不截断、无标记）
        Vector(
            "V4",
            mapOf("items" to listOf(mapOf("phone" to "1", "n" to "a"), mapOf("data" to "x", "phone" to "2"))),
            defaultMask, 2,
            mapOf("items" to listOf(mapOf("phone" to "***", "n" to "a"), mapOf("data" to "x", "phone" to "***"))),
        ),
        // V5：根数组直接截断，无包装对象 → 不写任何 _truncated 标记
        Vector("V5", listOf(1, 2, 3, 4, 5), defaultMask, 2, listOf(1, 2)),
        // V6：包装对象写双标记；布尔 has_more 置 false；total 保留原值
        Vector(
            "V6",
            mapOf("items" to listOf(1, 2, 3), "total" to 3, "has_more" to true),
            defaultMask, 2,
            mapOf(
                "items" to listOf(1, 2),
                "total" to 3,
                "has_more" to false,
                "_truncated" to true,
                "_truncated_max_rows" to 2,
            ),
        ),
        // V7：深度 2 在检查范围内；list 截断 + result 双标记；pagination.pages 收敛为 page。
        // 表内该行 prose「list→1 条」与同列 maxRows=2、同行标记 _truncated_max_rows=2
        // 以及 V6/V11/V12/V13 的字面 JSON（[1,2,3]→[1,2]）互斥，属笔误；
        // 钉死为截断保留 maxRows 条（唯一可实现的一般规则，详见 task-2-report）。
        Vector(
            "V7",
            mapOf(
                "result" to mapOf(
                    "list" to listOf(mapOf("k" to 1), mapOf("k" to 2), mapOf("k" to 3)),
                    "pagination" to mapOf("page" to 1, "pages" to 2, "total" to 3),
                ),
            ),
            defaultMask, 2,
            mapOf(
                "result" to mapOf(
                    "list" to listOf(mapOf("k" to 1), mapOf("k" to 2)),
                    "pagination" to mapOf("page" to 1, "pages" to 1, "total" to 3),
                    "_truncated" to true,
                    "_truncated_max_rows" to 2,
                ),
            ),
        ),
        // V8：深度 3 > 2 → 标准键不检查，完全不变
        Vector("V8", v8Input, defaultMask, 2, deepCopy(v8Input)),
        // V9：entries 非标准键；字符串值 "items" 不参与截断 → 完全不变
        Vector("V9", v9Input, defaultMask, 2, deepCopy(v9Input)),
        // V10：长度 == maxRows 不截断，且不得出现 _truncated 键
        Vector("V10", v10Input, defaultMask, 2, deepCopy(v10Input)),
        // V11：data 截断 + 双标记；pagination 无 page/pages → 整体不动
        Vector(
            "V11",
            mapOf("data" to listOf(1, 2, 3), "pagination" to mapOf<String, Any?>("total" to 3)),
            defaultMask, 2,
            mapOf(
                "data" to listOf(1, 2),
                "pagination" to mapOf<String, Any?>("total" to 3),
                "_truncated" to true,
                "_truncated_max_rows" to 2,
            ),
        ),
        // V12：mask + truncate 叠加（先 mask 后 truncate）
        Vector(
            "V12",
            mapOf("records" to listOf(mapOf("phone" to "p1"), mapOf("phone" to "p2"), mapOf("phone" to "p3"))),
            setOf("phone"), 2,
            mapOf(
                "records" to listOf(mapOf("phone" to "***"), mapOf("phone" to "***")),
                "_truncated" to true,
                "_truncated_max_rows" to 2,
            ),
        ),
        // V13：非布尔 has_more 保持 "yes"；items 截断 + 双标记
        Vector(
            "V13",
            mapOf("items" to listOf(1, 2, 3), "has_more" to "yes"),
            defaultMask, 2,
            mapOf(
                "items" to listOf(1, 2),
                "has_more" to "yes",
                "_truncated" to true,
                "_truncated_max_rows" to 2,
            ),
        ),
        // V14：maskFields 空 且 maxRows=null → 结构相等透传（代表性条目；
        // 全量 V1–V12 输入透传由 v14_emptyObligations_pass_through_all_V1_to_V12_inputs 循环钉死）
        Vector(
            "V14",
            mapOf(
                "user" to mapOf("Phone" to "13800000000", "name" to "alice", "tags" to listOf("a")),
                "MOBILE" to 12345,
            ),
            emptySet(), null,
            mapOf(
                "user" to mapOf("Phone" to "13800000000", "name" to "alice", "tags" to listOf("a")),
                "MOBILE" to 12345,
            ),
        ),
    )

    private fun vector(id: String): Vector = vectors.first { it.id == id }

    /** 单向量执行：深比较输出 + 返回新结构 + 入参不可变三连断言。 */
    private fun runVector(v: Vector) {
        val pristine = deepCopy(v.input)
        val out = enforcer.apply(v.input, obligations(v.maskFields, v.maxRows))
        assertThat(out).`as`(v.id).isEqualTo(v.expected)
        if (v.input is Map<*, *> || v.input is List<*>) {
            assertThat(out).`as`("${v.id} returns new structure").isNotSameAs(v.input)
        }
        assertThat(v.input).`as`("${v.id} input unmutated").isEqualTo(pristine)
    }

    // ---- V1–V14 全量（每向量一条 @Test，数据驱动自 vectors 表）----

    @Test
    fun v1_masks_case_insensitively_and_preserves_key_names() = runVector(vector("V1"))

    @Test
    fun v2_replaces_object_and_array_values_wholly() = runVector(vector("V2"))

    @Test
    fun v3_null_stays_and_boolean_is_masked() = runVector(vector("V3"))

    @Test
    fun v4_mask_recurses_into_arrays() = runVector(vector("V4"))

    @Test
    fun v5_truncates_root_array_without_any_marker() = runVector(vector("V5"))

    @Test
    fun v6_writes_markers_and_falses_boolean_has_more_keeps_total() = runVector(vector("V6"))

    @Test
    fun v7_truncates_at_depth_2_and_converges_pagination_pages() = runVector(vector("V7"))

    @Test
    fun v8_ignores_standard_keys_deeper_than_max_depth() = runVector(vector("V8"))

    @Test
    fun v9_ignores_non_standard_keys_and_string_values() = runVector(vector("V9"))

    @Test
    fun v10_no_truncation_when_size_equals_max_rows() = runVector(vector("V10"))

    @Test
    fun v11_pagination_without_page_and_pages_is_untouched() = runVector(vector("V11"))

    @Test
    fun v12_composes_mask_then_truncate() = runVector(vector("V12"))

    @Test
    fun v13_keeps_non_boolean_has_more() = runVector(vector("V13"))

    @Test
    fun v14_representative_empty_obligations_is_transparent_noop() = runVector(vector("V14"))

    @Test
    fun v14_empty_obligations_pass_through_all_V1_to_V12_inputs() {
        for (v in vectors.take(12)) { // 「任意 V1–V12 输入」：空 mask + maxRows=null
            val pristine = deepCopy(v.input)
            val out = enforcer.apply(v.input, obligations(emptySet(), null))
            assertThat(out).`as`("${v.id} pass-through").isEqualTo(pristine)
            assertThat(out).`as`("${v.id} returns new structure").isNotSameAs(v.input)
            assertThat(v.input).`as`("${v.id} input unmutated").isEqualTo(pristine)
        }
    }

    // ---- 深度规则边界（map→成员边界 +1；List 边界 +0）与标记语义（fix round 1 钉死）----

    @Test
    fun depth_rule_standard_key_inside_list_element_beyond_depth_2_is_not_checked() {
        // 深度核算：root=0 → a=1 → b=2 → items 值=3（b+1，map→成员边界）→ 元素 map=3（List 边界 +0）。
        // data 键在深度 3 的对象上检查，3 > MAX_CHECK_DEPTH(2) → 不截断、无任何标记。
        val input = mapOf("a" to mapOf("b" to mapOf("items" to listOf(mapOf("data" to listOf(1, 2, 3, 4, 5))))))
        val pristine = deepCopy(input)
        val out = enforcer.applyMaxRows(input, 2)
        assertThat(out).isEqualTo(pristine)
        assertThat(out.toString()).doesNotContain("_truncated")
        assertThat(input).isEqualTo(pristine)
    }

    @Test
    fun depth_rule_list_value_at_depth_2_is_checked_and_element_shares_list_depth() {
        // 深度核算：root=0 → result=1 → list 值=2（result+1，map→成员边界）→ 元素 map=2（List 边界 +0）。
        // data 键因此在深度 2 的对象上检查（2 ≤ 2）→ 截为 [1,2]，标记写在持有 data 的元素 map 上。
        val input = mapOf("result" to mapOf("list" to listOf(mapOf("data" to listOf(1, 2, 3, 4, 5)))))
        val pristine = deepCopy(input)
        val out = enforcer.applyMaxRows(input, 2)
        assertThat(out).isEqualTo(
            mapOf(
                "result" to mapOf(
                    "list" to listOf(
                        mapOf("data" to listOf(1, 2), "_truncated" to true, "_truncated_max_rows" to 2),
                    ),
                ),
            )
        )
        assertThat(input).isEqualTo(pristine)
    }

    @Test
    fun truncation_markers_overwrite_pre_existing_marker_keys() {
        // 截断发生时 _truncated / _truncated_max_rows 无条件覆盖为本次结果（true / 生效 maxRows）
        val input = mapOf("items" to listOf(1, 2, 3), "_truncated" to false, "_truncated_max_rows" to 99)
        val pristine = deepCopy(input)
        val out = enforcer.applyMaxRows(input, 2)
        assertThat(out).isEqualTo(
            mapOf("items" to listOf(1, 2), "_truncated" to true, "_truncated_max_rows" to 2),
        )
        assertThat(input).isEqualTo(pristine)
    }

    @Test
    fun pre_existing_truncated_true_is_retained_when_no_truncation_happens() {
        // 本次未截断（size == maxRows）→ 入参既有标记原样保留（_truncated_max_rows=7 不被改写）
        val input = mapOf("items" to listOf(1, 2), "_truncated" to true, "_truncated_max_rows" to 7)
        val pristine = deepCopy(input)
        val out = enforcer.applyMaxRows(input, 2)
        assertThat(out).isEqualTo(pristine)
        assertThat(input).isEqualTo(pristine)
    }

    // ---- 组合入口与公开常量契约（跨语言镜像需逐一对齐）----

    @Test
    fun apply_with_null_obligations_is_transparent_noop() {
        val input = vector("V1").input
        val pristine = deepCopy(input)
        val out = enforcer.apply(input, null)
        assertThat(out).isEqualTo(pristine)
        assertThat(out).isNotSameAs(input)
        assertThat(input).isEqualTo(pristine)
    }

    @Test
    fun apply_preserves_map_key_insertion_order() {
        // KDoc 钉死的「Map 键对象原样保留（不重命名不重写）」：输出 map 的迭代序
        // 与入参插入序逐键一致（顺序可观测断言，非深相等）；截断标记追加在包装
        // 对象尾部；键对象与入参同一引用（===，不重命名不重写）
        val input = linkedMapOf(
            "zebra" to 1,
            "items" to listOf(1, 2, 3), // 触发截断 → 标记追加尾部
            "alpha" to mapOf("phone" to "p1"), // 触发 mask
            "middle" to true,
        )
        val out = enforcer.apply(input, obligations(defaultMask, 2))
        assertThat(out).isInstanceOf(Map::class.java)
        assertThat((out as Map<*, *>).keys)
            .containsExactly("zebra", "items", "alpha", "middle", "_truncated", "_truncated_max_rows")
        val inputKeys = input.keys.toList()
        val outKeysInInputOrder = (out.keys.toList()).take(inputKeys.size)
        assertThat(outKeysInInputOrder.zip(inputKeys).all { (outKey, inKey) -> outKey === inKey }).isTrue()
        // 变换本身照常生效（mask + truncate），只是键序不变
        assertThat(out["items"]).isEqualTo(listOf(1, 2))
        assertThat(out["alpha"]).isEqualTo(mapOf("phone" to "***"))
        assertThat(input.keys).containsExactly("zebra", "items", "alpha", "middle")
    }

    @Test
    fun apply_mask_fields_direct_hit_leaves_truncation_untouched() {
        // 直连 applyMaskFields：只做 mask，绝无 _truncated 标记
        val out = enforcer.applyMaskFields(vector("V2").input, defaultMask)
        assertThat(out).isEqualTo(vector("V2").expected)
        assertThat(out.toString()).doesNotContain("_truncated")
    }

    @Test
    fun apply_max_rows_direct_truncates_root_array_without_markers() {
        val out = enforcer.applyMaxRows(vector("V5").input, 2)
        assertThat(out).isEqualTo(listOf(1, 2))
    }

    @Test
    fun apply_max_rows_direct_writes_markers_on_wrapper_object() {
        val out = enforcer.applyMaxRows(vector("V6").input, 2)
        assertThat(out).isEqualTo(vector("V6").expected)
    }

    @Test
    fun apply_max_rows_direct_with_null_is_transparent() {
        val input = vector("V6").input
        val pristine = deepCopy(input)
        assertThat(enforcer.applyMaxRows(input, null)).isEqualTo(pristine)
        assertThat(input).isEqualTo(pristine)
    }

    @Test
    fun apply_max_rows_rejects_negative_eagerly() {
        // 负数在入口 require 立即抛错（fail-loud，TS 镜像同语义），绝不懒到
        // subList 负索引——其异常消息随 JDK 版本漂移，必须断言入口语义消息
        assertThatThrownBy { enforcer.applyMaxRows(vector("V6").input, -1) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("maxRows must be non-negative")
        assertThatThrownBy { enforcer.applyMaxRows(listOf(1, 2, 3), -1) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("maxRows must be non-negative")
    }

    @Test
    fun apply_max_rows_zero_truncates_to_empty_with_markers() {
        // 0 是合法上限：非空标准集合截为空数组并在包装对象上写标记；根数组截为
        // 空数组但不写标记（根数组路径不写标记）
        val out = enforcer.applyMaxRows(mapOf("items" to listOf(1, 2, 3), "total" to 3), 0)
        assertThat(out).isEqualTo(
            mapOf("items" to emptyList<Any?>(), "total" to 3, "_truncated" to true, "_truncated_max_rows" to 0)
        )
        assertThat(enforcer.applyMaxRows(listOf(1, 2), 0)).isEqualTo(emptyList<Any?>())
    }

    @Test
    fun published_constants_match_the_cross_language_contract() {
        assertThat(ToolObligationEnforcer.MASK_VALUE).isEqualTo("***")
        assertThat(ToolObligationEnforcer.COLLECTION_KEYS)
            .containsExactlyInAnyOrder("items", "data", "rows", "list", "records")
        assertThat(ToolObligationEnforcer.KEY_TRUNCATED).isEqualTo("_truncated")
        assertThat(ToolObligationEnforcer.KEY_TRUNCATED_MAX_ROWS).isEqualTo("_truncated_max_rows")
        assertThat(ToolObligationEnforcer.MAX_CHECK_DEPTH).isEqualTo(2)
    }

    @Test
    fun vector_table_covers_V1_to_V14_exactly() {
        assertThat(vectors.map { it.id }).containsExactly(*(1..14).map { "V$it" }.toTypedArray())
    }
}
