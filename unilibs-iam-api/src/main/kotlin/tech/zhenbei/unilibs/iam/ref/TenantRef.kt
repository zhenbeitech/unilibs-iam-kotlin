package tech.zhenbei.unilibs.iam.ref

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 租户引用（L0）——tenant 是 L0 一等词汇，
 * 宿主的 enterprise 是其方言，映射职责在 L1 门面适配器。
 *
 * <p>形状对齐外部 IAM 服务端 {@code TenantRef}。code/name 为语义富化，可空。
 */
@JvmSuppressWildcards
class TenantRef @JsonCreator @ConstructorProperties("uuid", "code", "name") constructor(
    val uuid: String?,
    val code: String?,
    val name: String?
) {

    fun uuid(): String? = uuid
    fun code(): String? = code
    fun name(): String? = name

    override fun equals(other: Any?): Boolean = other is TenantRef &&
            uuid == other.uuid && code == other.code && name == other.name

    override fun hashCode(): Int = arrayOf<Any?>(uuid, code, name)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "TenantRef[uuid=$uuid, code=$code, name=$name]"


    companion object {

        /**
         * 降级形态：仅有 code（如远端 `tenant_code` claim）、uuid 未知。
         */
        @JvmStatic
        fun byCode(code: String?): TenantRef = TenantRef(null, code, null)
    }
}
