package tech.zhenbei.unilibs.iam.ref

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 角色引用（L0）——仅作展示/管理引用。
 *
 * <p>角色是实现机制，L0 上下文芯只承诺 permissionCodes；
 * 角色列表永不进 AuthenticationContext。
 */
@JvmSuppressWildcards
class RoleRef @JsonCreator @ConstructorProperties("uuid", "name") constructor(
    val uuid: String,
    val name: String
) {

    fun uuid(): String = uuid
    fun name(): String = name

    override fun equals(other: Any?): Boolean = other is RoleRef &&
            uuid == other.uuid && name == other.name

    override fun hashCode(): Int = arrayOf<Any?>(uuid, name)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "RoleRef[uuid=$uuid, name=$name]"
}
