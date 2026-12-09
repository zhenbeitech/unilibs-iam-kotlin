package tech.zhenbei.unilibs.iam.authn

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/** Standard session principal classification. Product audiences, tables and routing stay in the host. */
@JvmSuppressWildcards
enum class PrincipalType(@get:JsonValue val code: String) {

    HUMAN("human"),
    MACHINE("machine"),
    AGENT("agent");


    /**
     * 小写 code（外部 IAM claim / 机器对机器（M2M）接入规范同形）；出网与落库一律本值
     * （REST 标准「枚举小写 code」）。
     */
    fun code(): String = code

    /**
     * 非人类主体（machine/agent）：机器会话判定，守卫与判权侧的统一分流点。
     */
    val isMachine: Boolean
        get() = this != HUMAN


    companion object {

        /**
         * JSON 绑定反序列化：按小写 code 精确命中，未知值抛错（fail-closed——不把
         * 未知主体类型静默降级成人类）。宽松回退语义（claim 缺失按人类）走
         * {@link #fromClaim}，仅用于外部 IAM JWT claim 解析。
         */
        @JvmStatic
        @JsonCreator
        fun fromCode(code: String?): PrincipalType {
            for (value in entries) {
                if (value.code == code) {
                    return value
                }
            }
            throw IllegalArgumentException("Unknown PrincipalType code: $code")
        }

        /**
         * Missing legacy claim maps to HUMAN. An explicit unknown value is invalid and must not become human.
         */
        @JvmStatic
        fun fromClaim(claim: String?): PrincipalType {
            if (claim == null) return HUMAN
            for (value in entries) {
                if (value.code == claim) return value
            }
            throw InvalidCredentialException("Unknown principal type")
        }
    }
}
