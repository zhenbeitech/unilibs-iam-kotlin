package tech.zhenbei.unilibs.iam.machine

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 服务账号建档草稿（L0）。clientId/secret 由实现生成
 * （见 {@link MachineIdentityRegistry#createServiceAccount}），不进草稿。
 *
 * @param name        展示名
 * @param description 描述；可空
 */
@JvmSuppressWildcards
class ServiceAccountDraft @JsonCreator @ConstructorProperties("name", "description") constructor(
    val name: String,
    val description: String?
) {

    fun name(): String = name
    fun description(): String? = description

    override fun equals(other: Any?): Boolean = other is ServiceAccountDraft &&
            name == other.name && description == other.description

    override fun hashCode(): Int = arrayOf<Any?>(name, description)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "ServiceAccountDraft[name=$name, description=$description]"
}
