package tech.zhenbei.unilibs.iam.authn

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * MFA 登记物料（L0，{@link MfaCapability#setup} 的返回形状；语义对齐门面存量
 * {@code MfaSetupResp}）。
 *
 * @param secret     Base32 编码的 TOTP 密钥（RFC 4648），供降级手工录入
 * @param otpauthUri 标准迁移二维码内容（{@code otpauth://totp/...}），前端渲染扫码
 *                   导入；非 TOTP 形态（SMS/EMAIL 等）无此物料，为 {@code null}
 */
@JvmSuppressWildcards
class MfaEnrollment @JsonCreator @ConstructorProperties("secret", "otpauthUri") constructor(
    val secret: String,
    val otpauthUri: String?
) {

    fun secret(): String = secret
    fun otpauthUri(): String? = otpauthUri

    override fun equals(other: Any?): Boolean = other is MfaEnrollment &&
            secret == other.secret && otpauthUri == other.otpauthUri

    override fun hashCode(): Int = arrayOf<Any?>(secret, otpauthUri)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "MfaEnrollment[secret=$secret, otpauthUri=$otpauthUri]"
}
