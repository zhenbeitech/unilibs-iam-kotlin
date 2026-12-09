package tech.zhenbei.unilibs.iam.tool

import tech.zhenbei.unilibs.iam.authz.DataScope

/**
 * `data_scope` 义务的标准 Java/Kotlin 形态（标准化
 * obligations 契约：PEP 步骤④直接落地业务数据查询边界）。
 *
 * <p><b>wire `data_scope.type` 双端精准映射（映射表如下）</b>：
 * `all`→{@link DataScope#ALL}、`dept_and_sub`→{@link DataScope#DEPT_AND_SUB}、
 * `dept_only`→{@link DataScope#DEPT}、`custom`→{@link DataScope#CUSTOM}、
 * `self`→{@link DataScope#SELF}。坑点：远端服务端侧 `DataScopeEnum.DEPT_ONLY`
 * 序列化为 `"dept_only"`，而本仓 {@code DataScope.DEPT} 序列化为 `"dept"`，
 * 必须显式映射、禁止裸 {@code valueOf}；null / 空白 / 未知（含大写形态，
 * wire 契约只有小写）一律 fail-closed 兜底 SELF。ALL/SELF 语义下丢弃
 * org_uuids；DEPT/DEPT_AND_SUB/CUSTOM 保留。
 *
 * <p>构造内 {@code Set.copyOf} 防御拷贝（外部可变集合传入后互不影响）；
 * 值语义 equals/hashCode/toString 照
 * {@link tech.zhenbei.unilibs.iam.authz.DataScopeGrant} 手写形态——Kotlin
 * data class 主构造参数必须全 val/var，无法在构造内重赋值做防御拷贝，
 * 故按本仓既有集合防御模式落为显式属性类。
 */
@JvmSuppressWildcards
class DataScopeObligation(
    scope: DataScope,
    subjectMembershipUuid: String? = null,
    subjectIdentityUuid: String? = null,
    orgUuids: Set<String> = emptySet()
) {

    val scope: DataScope = scope
    val subjectMembershipUuid: String? = subjectMembershipUuid
    val subjectIdentityUuid: String? = subjectIdentityUuid
    val orgUuids: Set<String> = java.util.Set.copyOf(orgUuids)


    override fun equals(other: Any?): Boolean = other is DataScopeObligation &&
            scope == other.scope && subjectMembershipUuid == other.subjectMembershipUuid &&
            subjectIdentityUuid == other.subjectIdentityUuid && orgUuids == other.orgUuids

    override fun hashCode(): Int = arrayOf<Any?>(
        scope, subjectMembershipUuid, subjectIdentityUuid, orgUuids
    ).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "DataScopeObligation[scope=$scope, subjectMembershipUuid=$subjectMembershipUuid, " +
            "subjectIdentityUuid=$subjectIdentityUuid, orgUuids=$orgUuids]"


    companion object {

        /**
         * wire → 对象：按上方映射表逐字映射（大小写敏感精确命中）。
         * orgUuids 为 List 形态，ALL/SELF 与 SELF 兜底路径一律丢弃。
         */
        @JvmStatic
        fun fromWire(
            type: String?,
            subjectMembershipUuid: String?,
            subjectIdentityUuid: String?,
            orgUuids: List<String>?
        ): DataScopeObligation {
            val scope = when (type) {
                "all" -> DataScope.ALL
                "dept_and_sub" -> DataScope.DEPT_AND_SUB
                "dept_only" -> DataScope.DEPT
                "custom" -> DataScope.CUSTOM
                // "self"、null、空白、未知、大小写不符 → 缺省最严兜底
                else -> DataScope.SELF
            }
            val nodes = if (scope == DataScope.ALL || scope == DataScope.SELF) {
                emptySet()
            } else {
                java.util.Set.copyOf(orgUuids ?: emptyList())
            }
            return DataScopeObligation(scope, subjectMembershipUuid, subjectIdentityUuid, nodes)
        }
    }
}

/**
 * 标准化 obligations 执行义务（data_scope 数据边界 +
 * mask_fields 值掩码 + max_rows 行数上限，供业务 PEP 直接落实、无须自管权限）。
 */
@JvmSuppressWildcards
data class ToolObligations(
    val dataScope: DataScopeObligation,
    val maskFields: Set<String>,
    val maxRows: Int?
) {

    companion object {

        /**
         * 最严兜底：SELF 数据范围 + 空掩码集 + 不限行——PDP 响应缺失/不可
         * 解析时 PEP 不得自选更宽口径。
         */
        @JvmStatic
        fun strictest(): ToolObligations =
            ToolObligations(DataScopeObligation.fromWire("self", null, null, null), emptySet(), null)

        /**
         * wire obligations map → 对象（JSON 形状，键 snake_case）。
         * <b>校验次序</b>：`mask_fields` 先于 `data_scope` 校验（与 TS 镜像同序），
         * 畸形 mask_fields 绝不被 strictest() 兜底静默吞掉。
         * map 为 null / 缺 `data_scope` 键 → {@link #strictest()}；
         * 非 null 且非 List 的 `mask_fields` 是 wire 契约破坏，抛
         * {@link IllegalArgumentException}（fail-loud——降级空集会静默关闭掩码
         * 义务 + ALLOW，与五态词表同口径）；absent / null 键 → 空集；
         * `max_rows` 仅接受 0..Int.MAX_VALUE 的整数（0 是合法上限 = 收敛为空，
         * 不再降级为未下发；字符串 / 负数 / 小数 / 超界一律视为未下发 → null，
         * 与 TS 镜像 Number.isInteger 同规则）。
         */
        @JvmStatic
        fun fromWire(map: Map<String, Any?>?): ToolObligations {
            if (map == null) return strictest()
            val maskFields = when (val raw = map["mask_fields"]) {
                null -> emptySet()
                is List<*> -> java.util.Set.copyOf(raw.filterIsInstance<String>())
                else -> throw IllegalArgumentException(
                    "ToolObligations wire requires 'mask_fields' to be a list: $raw"
                )
            }
            val dataScopeWire = map["data_scope"] as? Map<*, *> ?: return strictest()
            val dataScope = DataScopeObligation.fromWire(
                dataScopeWire["type"] as? String,
                dataScopeWire["subject_membership_uuid"] as? String,
                dataScopeWire["subject_identity_uuid"] as? String,
                (dataScopeWire["org_uuids"] as? List<*>)?.filterIsInstance<String>()
            )
            val maxRows = (map["max_rows"] as? Number)?.takeIf { wire ->
                val d = wire.toDouble()
                d.isFinite() && d == kotlin.math.floor(d) && d >= 0.0 && d <= Int.MAX_VALUE
            }?.toInt()
            return ToolObligations(dataScope, maskFields, maxRows)
        }
    }
}
