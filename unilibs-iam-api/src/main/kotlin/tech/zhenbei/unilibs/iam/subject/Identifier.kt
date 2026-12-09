package tech.zhenbei.unilibs.iam.subject

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 主体登录标识（L0）——{@code (type, value, scopeRef)} 三元组，
 * resolve 匹配必须带 scope。
 *
 * <p>type 为开放字符串，渠道前缀值（PHONE、WX_*、WECOM_*、XHS_* 等）是 L1 注册值，
 * 不进 L0 枚举；scopeRef 为标识的作用域限定（渠道/企业侧语义，实现自定义）。
 */
@JvmSuppressWildcards
class Identifier @JsonCreator @ConstructorProperties("type", "value", "scopeRef") constructor(
    val type: String,
    val value: String,
    val scopeRef: String
) {

    fun type(): String = type
    fun value(): String = value
    fun scopeRef(): String = scopeRef

    override fun equals(other: Any?): Boolean = other is Identifier &&
            type == other.type && value == other.value && scopeRef == other.scopeRef

    override fun hashCode(): Int = arrayOf<Any?>(type, value, scopeRef)
        .fold(0) { hash, value2 -> 31 * hash + (value2?.hashCode() ?: 0) }

    override fun toString(): String = "Identifier[type=$type, value=$value, scopeRef=$scopeRef]"
}
