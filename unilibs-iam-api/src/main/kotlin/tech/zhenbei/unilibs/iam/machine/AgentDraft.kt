package tech.zhenbei.unilibs.iam.machine

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * Agent 登记草稿（L0；owner 由
 * {@link MachineIdentityRegistry#registerAgent} 单独传参）。
 *
 * @param name               展示名
 * @param serviceAccountUuid 挂接的机器载体（服务账号 uuid），可空——登记行允许
 *                           暂不挂载体（门面存量语义保留）
 */
@JvmSuppressWildcards
class AgentDraft @JsonCreator @ConstructorProperties("name", "serviceAccountUuid") constructor(
    val name: String,
    val serviceAccountUuid: String?
) {

    fun name(): String = name
    fun serviceAccountUuid(): String? = serviceAccountUuid

    override fun equals(other: Any?): Boolean = other is AgentDraft &&
            name == other.name && serviceAccountUuid == other.serviceAccountUuid

    override fun hashCode(): Int = arrayOf<Any?>(name, serviceAccountUuid)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "AgentDraft[name=$name, serviceAccountUuid=$serviceAccountUuid]"
}
