package tech.zhenbei.unilibs.iam.authn

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/**
 * 认证手段分类（L0）——值集采外部 IAM 服务端 {@code LoginTypeEnum}
 * 的通用子集。渠道专属断言（如企微 OAuth code）
 * 以 SOCIAL + 连接器语义表达，渠道名不进 L0。
 *
 * <p>出网小写 code（REST 标准 §五.5）；入网严格解析，未知值抛错。
 */
@JvmSuppressWildcards
enum class AuthenticationMethod(@get:JsonValue val code: String) {

    PASSWORD("password"),
    SOCIAL("social"),
    SAML("saml"),
    LDAP("ldap"),
    PASSWORDLESS("passwordless"),
    SMS("sms"),
    PASSKEY("passkey"),
    QR_CONFIRM("qr_confirm");


    fun code(): String = code


    companion object {

        @JvmStatic
        @JsonCreator
        fun fromCode(code: String?): AuthenticationMethod {
            for (value in entries) {
                if (value.code == code) {
                    return value
                }
            }

            throw IllegalArgumentException("Unknown AuthenticationMethod code: $code")
        }
    }
}
