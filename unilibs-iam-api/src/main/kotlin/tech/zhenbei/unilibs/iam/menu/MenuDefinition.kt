package tech.zhenbei.unilibs.iam.menu

import com.fasterxml.jackson.annotation.JsonCreator
import tech.zhenbei.unilibs.iam.menu.MenuType.Companion.fromCode
import java.beans.ConstructorProperties
import java.math.BigDecimal

/**
 * 菜单目录的中立行模型：只表达菜单内容（label/router/icon/
 * order）、类型与树关系（code/parentCode）、权限码与能力键门（见 [gate]）与状态。
 *
 * <p>边界：HTTP 线模型（`MenuResp`/`MeMenusResp`/`MenuUpdateReq` 等）是宿主
 * 产物，不进库契约；tier 等存储切面由供应方存储适配自理，不在行上建模。
 * code 是对外稳定标识（树关系以 code 表达：`parentCode == null` 即顶级）。
 */
@JvmSuppressWildcards
class MenuDefinition @JsonCreator @ConstructorProperties(
    "code",
    "parentCode",
    "label",
    "labelEn",
    "router",
    "icon",
    "order",
    "type",
    "enabled",
    "permissionCode",
    "capabilityKey"
) constructor(
    code: String?,
    parentCode: String?,
    label: String?,
    labelEn: String?,
    router: String?,
    icon: String?,
    order: BigDecimal?,
    type: MenuType?,
    enabled: Boolean?,
    permissionCode: String?,
    capabilityKey: String?,
) {
    init {
        require(!code.isNullOrBlank()) { "code 必填" }
        require(!label.isNullOrBlank()) { "label 必填" }
    }

    val code: String = requireNotNull(code)

    val parentCode: String? = parentCode

    val label: String = requireNotNull(label)

    val labelEn: String? = labelEn

    val router: String? = router

    val icon: String? = icon

    val order: BigDecimal? = order

    val type: MenuType = type ?: MenuType.CATALOG

    val enabled: Boolean = enabled == true

    val permissionCode: String? = permissionCode

    val capabilityKey: String? = capabilityKey

    /** 本行的三轴可见门（状态轴取自 [enabled]）。 */
    fun gate(): MenuGate = MenuGate(enabled, permissionCode, capabilityKey)

    fun code(): String = code

    fun parentCode(): String? = parentCode

    fun label(): String = label

    fun labelEn(): String? = labelEn

    fun router(): String? = router

    fun icon(): String? = icon

    fun order(): BigDecimal? = order

    fun type(): MenuType = type

    fun enabled(): Boolean = enabled

    fun permissionCode(): String? = permissionCode

    fun capabilityKey(): String? = capabilityKey

    override fun equals(other: Any?): Boolean = other is MenuDefinition &&
            code == other.code && parentCode == other.parentCode && label == other.label &&
            labelEn == other.labelEn && router == other.router && icon == other.icon &&
            order == other.order && type == other.type && enabled == other.enabled &&
            permissionCode == other.permissionCode && capabilityKey == other.capabilityKey

    override fun hashCode(): Int = arrayOf<Any?>(
        code,
        parentCode,
        label,
        labelEn,
        router,
        icon,
        order,
        type,
        enabled,
        permissionCode,
        capabilityKey
    ).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "MenuDefinition[code=$code, parentCode=$parentCode, label=$label, labelEn=$labelEn, " +
                "router=$router, icon=$icon, order=$order, type=$type, enabled=$enabled, " +
                "permissionCode=$permissionCode, capabilityKey=$capabilityKey]"

    companion object {

        /** 存量行缺省宽容构造：type code 为 null 时按 [MenuType.CATALOG]（对齐 iam_menus 存量语义）。 */
        @JvmStatic
        fun ofRow(
            code: String,
            parentCode: String?,
            label: String,
            labelEn: String?,
            router: String?,
            icon: String?,
            order: BigDecimal?,
            typeCode: Int?,
            enabled: Boolean?,
            permissionCode: String?,
            capabilityKey: String?,
        ): MenuDefinition = MenuDefinition(
            code, parentCode, label, labelEn, router, icon, order,
            typeCode?.let { fromCode(it) }, enabled, permissionCode, capabilityKey,
        )
    }
}
