package tech.zhenbei.unilibs.iam.local.spring.authn

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import tech.zhenbei.unilibs.iam.local.authn.PasswordHasher

class BcryptPasswordHasher : PasswordHasher {
    private val delegate = BCryptPasswordEncoder(12)

    override fun encode(rawPassword: String): String = requireNotNull(delegate.encode(rawPassword))

    override fun matches(rawPassword: String?, encodedPassword: String?): Boolean =
        rawPassword != null && encodedPassword != null && delegate.matches(rawPassword, encodedPassword)
}
