package tech.zhenbei.unilibs.iam.menu

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/**
 * 菜单行类型（对齐 console SDK `MenuType` 词表，数值 0-3 为出网稳定契约）。
 *
 * <p>下发类型门：仅 [CATALOG] 组与 [MENU] 叶进入导航投影（[issuable]）；
 * [BUTTON] 与 [EMBEDDED] 是页面内挂点，不出现在导航（SDK 同名注释语义）。
 */
enum class MenuType(@get:JsonValue val code: Int) {

    CATALOG(0),

    MENU(1),

    BUTTON(2),

    EMBEDDED(3);

    /** 下发类型门：本类型行是否允许进入导航投影。 */
    val issuable: Boolean
        get() = this == CATALOG || this == MENU

    companion object {

        /** 数值反查；未知数值抛 [IllegalArgumentException]（适配层负责 null → [CATALOG] 的存量缺省）。 */
        @JvmStatic
        @JsonCreator
        fun fromCode(code: Int): MenuType =
            entries.firstOrNull { it.code == code }
                ?: throw IllegalArgumentException("Unknown menu type code: $code")
    }
}
