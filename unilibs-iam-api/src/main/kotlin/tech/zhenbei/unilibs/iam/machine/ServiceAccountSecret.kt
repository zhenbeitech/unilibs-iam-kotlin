package tech.zhenbei.unilibs.iam.machine

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 服务账号一次性凭证出口（L0；语义对齐门面存量
 * {@code ServiceAccountSecretResp}）——{@link MachineIdentityRegistry#createServiceAccount}
 * 与 {@link MachineIdentityRegistry#rotateSecret} 的返回。
 *
 * <p>{@code clientSecret} 是完整明文的<b>唯一</b>出口（一次性展示；服务端只存摘要，
 * 事后不可找回，再次获取只能轮换）。轮换后旧 secret 立即失效；密钥类字段不得在
 * 读面（{@code ServiceAccountRecord}）回显。
 *
 * @param uuid         服务账号引用（uuid 键）
 * @param clientId     外部自然键（机器 token 的 {@code sub}）
 * @param clientSecret 明文 secret（仅此一次）
 */
@JvmSuppressWildcards
class ServiceAccountSecret @JsonCreator @ConstructorProperties("uuid", "clientId", "clientSecret") constructor(
    val uuid: String,
    val clientId: String,
    val clientSecret: String
) {

    fun uuid(): String = uuid
    fun clientId(): String = clientId
    fun clientSecret(): String = clientSecret

    override fun equals(other: Any?): Boolean = other is ServiceAccountSecret &&
            uuid == other.uuid && clientId == other.clientId && clientSecret == other.clientSecret

    override fun hashCode(): Int = arrayOf<Any?>(uuid, clientId, clientSecret)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "ServiceAccountSecret[uuid=$uuid, clientId=$clientId, clientSecret=$clientSecret]"
}
