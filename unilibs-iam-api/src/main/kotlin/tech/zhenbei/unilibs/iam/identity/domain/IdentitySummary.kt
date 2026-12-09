package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * identity 目录条目：名单/名字解析/在职判定的最小读形状。
 *
 * @param uuid        身份唯一锚点（外部 IAM 模式 = 远端账号 uuid；local = iam_identities.uuid）
 * @param space       身份空间（STAFF 员工 / PORTAL 客户）
 * @param displayName 展示名（档案仅空缺回填语义下可为 null）
 * @param avatarUrl   档案头像（未登记为 null）
 * @param active      成员在职/活跃语义（外部 IAM 模式 = membership 状态）
 */
@JvmSuppressWildcards
class IdentitySummary @JsonCreator @ConstructorProperties(
    "uuid",
    "space",
    "displayName",
    "avatarUrl",
    "active"
) constructor(
    uuid: String?,
    space: IdentitySpace?,
    displayName: String?,
    avatarUrl: String?,
    active: Boolean
) {
    val uuid: String? = uuid
    val space: IdentitySpace? = space
    val displayName: String? = displayName
    val avatarUrl: String? = avatarUrl
    val active: Boolean = active

    fun uuid(): String? = uuid
    fun space(): IdentitySpace? = space
    fun displayName(): String? = displayName
    fun avatarUrl(): String? = avatarUrl
    fun active(): Boolean = active

    override fun equals(other: Any?): Boolean = other is IdentitySummary &&
            uuid == other.uuid && space == other.space && displayName == other.displayName && avatarUrl == other.avatarUrl && active == other.active

    override fun hashCode(): Int = arrayOf<Any?>(
        uuid,
        space,
        displayName,
        avatarUrl,
        active
    ).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "IdentitySummary[uuid=$uuid, space=$space, displayName=$displayName, avatarUrl=$avatarUrl, active=$active]"
}
