package tech.zhenbei.unilibs.iam.ref

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 主体引用（L0）——自然人主体本体的跨界引用。
 *
 * <p>uuid 全局唯一（全局主体 + 逐租户成员关系）。机器主体不以此引用
 * （走 {@link tech.zhenbei.unilibs.iam.context.AuthenticationContext.MachinePrincipal}）。
 */
@JvmSuppressWildcards
class SubjectRef @JsonCreator @ConstructorProperties("uuid") constructor(
    val uuid: String
) {

    fun uuid(): String = uuid

    override fun equals(other: Any?): Boolean = other is SubjectRef &&
            uuid == other.uuid

    override fun hashCode(): Int = arrayOf<Any?>(uuid).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "SubjectRef[uuid=$uuid]"
}
