package tech.zhenbei.unilibs.iam.authn

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties
import java.time.Instant

/**
 * 签发凭证（L0）——token/会话的中立抽象。
 *
 * <p>标准只描述签发/刷新/吊销语义，不透明会话、JWT、Redis 均为实现细节；
 * 本类型是引擎 {@code CredentialIssuer} 的返回形状。
 */
@JvmSuppressWildcards
class IssuedCredential @JsonCreator @ConstructorProperties("token", "refreshToken", "expiresAt", "method") constructor(
    val token: String,
    val refreshToken: String?,
    val expiresAt: Instant?,
    val method: AuthenticationMethod?
) {

    fun token(): String = token
    fun refreshToken(): String? = refreshToken
    fun expiresAt(): Instant? = expiresAt
    fun method(): AuthenticationMethod? = method

    override fun equals(other: Any?): Boolean = other is IssuedCredential &&
            token == other.token && refreshToken == other.refreshToken && expiresAt == other.expiresAt &&
            method == other.method

    override fun hashCode(): Int = arrayOf<Any?>(token, refreshToken, expiresAt, method)
        .fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "IssuedCredential[token=$token, refreshToken=$refreshToken, expiresAt=$expiresAt, method=$method]"
}
