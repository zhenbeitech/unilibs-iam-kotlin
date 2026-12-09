package tech.zhenbei.unilibs.iam.local.authn

/** Password hashing mechanism used by the local IAM engine and host credential adapters. */
interface PasswordHasher {
    fun encode(rawPassword: String): String
    fun matches(rawPassword: String?, encodedPassword: String?): Boolean
}
