package tech.zhenbei.unilibs.iam.subject

import com.fasterxml.jackson.annotation.JsonCreator
import tech.zhenbei.unilibs.iam.ref.SpaceRef
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import tech.zhenbei.unilibs.iam.ref.TenantRef
import java.beans.ConstructorProperties

/**
 * 成员关系引用（L0）——主体在某租户某空间的成员关系。
 *
 * <p>语义：主体全局复用，业务数据边界 = membership 边界。local 引擎的
 * 「identity 行即成员」是本关系的扁平化投影，适配时按行合成视图。
 */
@JvmSuppressWildcards
class MembershipRef @JsonCreator @ConstructorProperties("uuid", "subject", "tenant", "space") constructor(
    val uuid: String,
    val subject: SubjectRef,
    val tenant: TenantRef,
    val space: SpaceRef
) {

    fun uuid(): String = uuid
    fun subject(): SubjectRef = subject
    fun tenant(): TenantRef = tenant
    fun space(): SpaceRef = space

    override fun equals(other: Any?): Boolean = other is MembershipRef &&
            uuid == other.uuid && subject == other.subject && tenant == other.tenant && space == other.space

    override fun hashCode(): Int = arrayOf<Any?>(uuid, subject, tenant, space)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "MembershipRef[uuid=$uuid, subject=$subject, tenant=$tenant, space=$space]"
}
