package tech.zhenbei.unilibs.iam.ref

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 组织节点引用（L0）——组织树节点。
 *
 * <p>path 为树形位置语义富化（实现自定义形状），可空。
 */
@JvmSuppressWildcards
class OrgUnitRef @JsonCreator @ConstructorProperties("uuid", "path") constructor(
    val uuid: String,
    val path: String?
) {

    fun uuid(): String = uuid
    fun path(): String? = path

    override fun equals(other: Any?): Boolean = other is OrgUnitRef &&
            uuid == other.uuid && path == other.path

    override fun hashCode(): Int = arrayOf<Any?>(uuid, path)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "OrgUnitRef[uuid=$uuid, path=$path]"
}
