package tech.zhenbei.unilibs.iam.subject

import com.fasterxml.jackson.annotation.JsonCreator
import tech.zhenbei.unilibs.iam.ref.SubjectRef
import java.beans.ConstructorProperties

/**
 * 主体注册结果（L0）——幂等建档的返回：
 * 引用 + 本次是否新建（已存在即命中并入，不重复建档）。
 */
@JvmSuppressWildcards
class SubjectRegistration @JsonCreator @ConstructorProperties("subject", "created") constructor(
    val subject: SubjectRef,
    val created: Boolean
) {

    fun subject(): SubjectRef = subject
    fun created(): Boolean = created

    override fun equals(other: Any?): Boolean = other is SubjectRegistration &&
            subject == other.subject && created == other.created

    override fun hashCode(): Int = arrayOf<Any?>(subject, created)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "SubjectRegistration[subject=$subject, created=$created]"
}
