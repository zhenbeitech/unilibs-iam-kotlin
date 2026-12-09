package tech.zhenbei.unilibs.iam.menu

import java.math.BigDecimal

/**
 * 管理面调整载荷（[MenuCatalogService.updateManaged]）：按 code 定位行，
 * 只调整给出的轴，未给出的轴不动。
 *
 * <p>权限码轴三态（对齐 iam_menus 管理端既有语义）：
 * [permissionCode] 非空 = 设码；[clearPermissionCode] = true = 清门回 NULL（此时忽略
 * permissionCode）；两者缺省 = 权限轴不动。enabled=null 表示状态轴不动（true/false
 * 分别对应启用/停用），order=null 表示排序值不动。
 */
class MenuManagedUpdate @JvmOverloads constructor(
    code: String?,
    enabled: Boolean? = null,
    order: BigDecimal? = null,
    permissionCode: String? = null,
    clearPermissionCode: Boolean? = false,
) {
    init {
        require(!code.isNullOrBlank()) { "code 必填" }
    }

    val code: String = requireNotNull(code)

    val enabled: Boolean? = enabled

    val order: BigDecimal? = order

    val permissionCode: String? = permissionCode

    val clearPermissionCode: Boolean = clearPermissionCode == true

    fun code(): String = code

    fun enabled(): Boolean? = enabled

    fun order(): BigDecimal? = order

    fun permissionCode(): String? = permissionCode

    fun clearPermissionCode(): Boolean = clearPermissionCode

    override fun equals(other: Any?): Boolean = other is MenuManagedUpdate &&
            code == other.code && enabled == other.enabled && order == other.order &&
            permissionCode == other.permissionCode && clearPermissionCode == other.clearPermissionCode

    override fun hashCode(): Int = arrayOf<Any?>(
        code,
        enabled,
        order,
        permissionCode,
        clearPermissionCode
    ).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "MenuManagedUpdate[code=$code, enabled=$enabled, order=$order, " +
                "permissionCode=$permissionCode, clearPermissionCode=$clearPermissionCode]"
}
