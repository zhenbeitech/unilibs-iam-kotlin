package tech.zhenbei.unilibs.iam.machine

import com.fasterxml.jackson.annotation.JsonCreator
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import java.beans.ConstructorProperties
import java.time.Instant

/**
 * Agent 登记读面（L0；形状对齐门面存量 {@code AgentIdentityResp}）。
 *
 * @param uuid                   Agent 引用（uuid 键）
 * @param name                   展示名
 * @param status                 生命周期状态（状态机见 {@link AgentLifecycleStatus}）
 * @param owner                  归属主体（uuid 键；展示名走目录读面，不进本记录）
 * @param serviceAccountUuid     机器载体挂接（可空——登记行允许暂不挂载体）
 * @param serviceAccountClientId 机器载体自然键（挂接时随载体带出，可空）
 * @param createdAt              登记时间
 * @param updatedAt              最后变更时间
 * @param retiredAt              退役时间（终态时存在，其余为 {@code null}）
 */
@JvmSuppressWildcards
class AgentRecord @JsonCreator @ConstructorProperties(
    "uuid",
    "name",
    "status",
    "owner",
    "serviceAccountUuid",
    "serviceAccountClientId",
    "createdAt",
    "updatedAt",
    "retiredAt"
) constructor(
    val uuid: String,
    val name: String,
    val status: AgentLifecycleStatus,
    val owner: SubjectRef,
    val serviceAccountUuid: String?,
    val serviceAccountClientId: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val retiredAt: Instant?
) {

    fun uuid(): String = uuid
    fun name(): String = name
    fun status(): AgentLifecycleStatus = status
    fun owner(): SubjectRef = owner
    fun serviceAccountUuid(): String? = serviceAccountUuid
    fun serviceAccountClientId(): String? = serviceAccountClientId
    fun createdAt(): Instant = createdAt
    fun updatedAt(): Instant = updatedAt
    fun retiredAt(): Instant? = retiredAt

    override fun equals(other: Any?): Boolean = other is AgentRecord &&
            uuid == other.uuid && name == other.name && status == other.status && owner == other.owner &&
            serviceAccountUuid == other.serviceAccountUuid && serviceAccountClientId == other.serviceAccountClientId &&
            createdAt == other.createdAt && updatedAt == other.updatedAt && retiredAt == other.retiredAt

    override fun hashCode(): Int = arrayOf<Any?>(
        uuid, name, status, owner, serviceAccountUuid, serviceAccountClientId, createdAt, updatedAt, retiredAt
    ).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "AgentRecord[uuid=$uuid, name=$name, status=$status, owner=$owner, serviceAccountUuid=$serviceAccountUuid, serviceAccountClientId=$serviceAccountClientId, createdAt=$createdAt, updatedAt=$updatedAt, retiredAt=$retiredAt]"
}
