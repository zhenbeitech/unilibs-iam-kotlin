package tech.zhenbei.unilibs.iam.machine

import com.fasterxml.jackson.annotation.JsonCreator
import tech.zhenbei.unilibs.iam.ref.TenantRef
import java.beans.ConstructorProperties
import java.time.Instant

/**
 * 服务账号读面（L0；形状对齐门面存量 {@code ServiceAccountResp}）。
 * secret 永不出现在本形态（一次性出口只有 {@link ServiceAccountSecret}）。
 *
 * @param uuid        服务账号引用（uuid 键）
 * @param clientId    外部自然键（机器 token 的 {@code sub}）
 * @param tenant      归属租户
 * @param name        展示名
 * @param description 描述；可空
 * @param active      生命周期两态 active ⇄ revoked（吊销终态不可逆，与
 *                    门面 {@code ServiceAccountStatus} 两态对齐）；{@code false} 即已吊销
 * @param createdAt   建档时间
 * @param updatedAt   最后变更时间
 */
@JvmSuppressWildcards
class ServiceAccountRecord @JsonCreator @ConstructorProperties(
    "uuid", "clientId", "tenant", "name", "description", "active", "createdAt", "updatedAt"
) constructor(
    val uuid: String,
    val clientId: String,
    val tenant: TenantRef,
    val name: String,
    val description: String?,
    val active: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant
) {

    fun uuid(): String = uuid
    fun clientId(): String = clientId
    fun tenant(): TenantRef = tenant
    fun name(): String = name
    fun description(): String? = description
    fun active(): Boolean = active
    fun createdAt(): Instant = createdAt
    fun updatedAt(): Instant = updatedAt

    override fun equals(other: Any?): Boolean = other is ServiceAccountRecord &&
            uuid == other.uuid && clientId == other.clientId && tenant == other.tenant && name == other.name &&
            description == other.description && active == other.active && createdAt == other.createdAt &&
            updatedAt == other.updatedAt

    override fun hashCode(): Int = arrayOf<Any?>(
        uuid, clientId, tenant, name, description, active, createdAt, updatedAt
    ).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "ServiceAccountRecord[uuid=$uuid, clientId=$clientId, tenant=$tenant, name=$name, description=$description, active=$active, createdAt=$createdAt, updatedAt=$updatedAt]"
}
