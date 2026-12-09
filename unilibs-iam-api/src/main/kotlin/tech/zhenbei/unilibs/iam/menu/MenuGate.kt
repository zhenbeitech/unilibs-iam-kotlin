package tech.zhenbei.unilibs.iam.menu

/**
 * 菜单行的可见门（三轴）：状态轴（enabled）、权限码轴（permissionCode，null=不设门）、
 * 能力键轴（capabilityKey，null=不设门）。
 *
 * <p>[passes] 与 console 前端 menus.ts applyCapabilityFilter 的逐项门语义一致：
 * 行可见 = 状态启用 ∧（未挂码 ∨ 主体持有该码）∧（未挂能力键 ∨ 企业启用该能力）。
 * 类型门（[MenuType.issuable]）是行自身的属性，不属本类型，由 [MenuProjection] 组合。
 *
 * <p>「主体持有哪些权限码 / 企业启用哪些能力」由调用方按模式解析完毕后传入
 * （local = 会话回填，外部 IAM = 远端权威结果）；本类型只做组合判定，不做主体解析。
 */
class MenuGate(
    enabled: Boolean?,
    permissionCode: String?,
    capabilityKey: String?,
) {
    val enabled: Boolean = enabled == true

    val permissionCode: String? = permissionCode

    val capabilityKey: String? = capabilityKey

    fun enabled(): Boolean = enabled

    fun permissionCode(): String? = permissionCode

    fun capabilityKey(): String? = capabilityKey

    /** 三轴组合判定；两个集合入参为 null 时按空集处理（未挂门行不受影响）。 */
    fun passes(permissionCodes: Set<String>?, enabledCapabilities: Set<String>?): Boolean =
        enabled &&
                (permissionCode == null || permissionCodes.orEmpty().contains(permissionCode)) &&
                (capabilityKey == null || enabledCapabilities.orEmpty().contains(capabilityKey))

    override fun equals(other: Any?): Boolean = other is MenuGate &&
            enabled == other.enabled && permissionCode == other.permissionCode && capabilityKey == other.capabilityKey

    override fun hashCode(): Int = arrayOf<Any?>(
        enabled,
        permissionCode,
        capabilityKey
    ).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "MenuGate[enabled=$enabled, permissionCode=$permissionCode, capabilityKey=$capabilityKey]"
}
