package tech.zhenbei.unilibs.iam.authz

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/**
 * 角色授权对象类型（L0）——角色可授予的对象轴。
 *
 * <p>与 {@code PrincipalType}（会话主体是谁）正交：本枚举回答「角色分配行的 subject
 * 是什么」；值集采外部 IAM 服务端 {@code SubjectTypeEnum}。存量 kit 无显式对偶，
 * 角色管理端口落地时启用。
 */
@JvmSuppressWildcards
enum class AssignSubjectType(@get:JsonValue val code: String) {

    USER("user"),
    ORGANIZATION("organization"),
    GROUP("group"),
    MACHINE("machine");


    fun code(): String = code


    companion object {

        @JvmStatic
        @JsonCreator
        fun fromCode(code: String?): AssignSubjectType {
            for (value in entries) {
                if (value.code == code) {
                    return value
                }
            }

            throw IllegalArgumentException("Unknown AssignSubjectType code: $code")
        }
    }
}
