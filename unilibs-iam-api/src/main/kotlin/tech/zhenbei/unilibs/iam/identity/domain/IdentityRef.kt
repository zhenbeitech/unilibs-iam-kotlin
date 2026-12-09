package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

/**
 * 已存在身份的引用：uuid 即身份唯一锚点（等保口径下身份锚点全面 uuid 化——
 * 外部 IAM 模式 = 远端账号 uuid，local 模式 = iam_identities.uuid；内部雪花 id
 * 退场，不再跨层）。
 */
@JvmSuppressWildcards
class IdentityRef @JsonCreator @ConstructorProperties("identityUuid") constructor(
    identityUuid: String?
) {
    init {
        require(!identityUuid.isNullOrBlank()) { "identityUuid 必填" }
    }

    val identityUuid: String = requireNotNull(identityUuid)

    fun identityUuid(): String = identityUuid

    override fun equals(other: Any?): Boolean = other is IdentityRef &&
            identityUuid == other.identityUuid

    override fun hashCode(): Int =
        arrayOf<Any?>(identityUuid).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "IdentityRef[identityUuid=$identityUuid]"
}
