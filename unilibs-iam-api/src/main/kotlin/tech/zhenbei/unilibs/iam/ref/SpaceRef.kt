package tech.zhenbei.unilibs.iam.ref

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 空间引用（L0）——租户内隔离单元。
 *
 * <p>宿主预设的 STAFF/PORTAL 是 space code 惯例（数据），不是 L0 枚举值；
 * 渠道工作空间（如 wecom）同理。
 */
@JvmSuppressWildcards
class SpaceRef @JsonCreator @ConstructorProperties("uuid", "code") constructor(
    val uuid: String?,
    val code: String?
) {

    fun uuid(): String? = uuid
    fun code(): String? = code

    override fun equals(other: Any?): Boolean = other is SpaceRef &&
            uuid == other.uuid && code == other.code

    override fun hashCode(): Int = arrayOf<Any?>(uuid, code)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "SpaceRef[uuid=$uuid, code=$code]"


    companion object {

        /**
         * 降级形态：仅有 code（如远端 `space_code` claim）、uuid 未知。
         */
        @JvmStatic
        fun byCode(code: String?): SpaceRef = SpaceRef(null, code)
    }
}
