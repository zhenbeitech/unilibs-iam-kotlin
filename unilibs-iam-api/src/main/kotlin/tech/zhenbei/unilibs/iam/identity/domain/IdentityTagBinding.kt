package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties
import java.time.OffsetDateTime

/**
 * 述人标签绑定活跃行：某身份（identityUuid）当前挂着某词条（termId）。
 * source 分桶（如 source-a/source-b）——同桶整组替换互不干扰，撤标写
 * unboundAt 留史（活跃行 = unboundAt 为空）。
 */
@JvmSuppressWildcards
class IdentityTagBinding @JsonCreator @ConstructorProperties("identityUuid", "termId", "source", "boundAt") constructor(
    identityUuid: String?,
    termId: Long?,
    source: String?,
    boundAt: OffsetDateTime?
) {
    init {
        require(!identityUuid.isNullOrBlank() && termId != null) { "identityUuid/termId 必填" }
    }

    val identityUuid: String? = identityUuid
    val termId: Long? = termId
    val source: String? = source
    val boundAt: OffsetDateTime? = boundAt

    fun identityUuid(): String? = identityUuid
    fun termId(): Long? = termId
    fun source(): String? = source
    fun boundAt(): OffsetDateTime? = boundAt

    override fun equals(other: Any?): Boolean = other is IdentityTagBinding &&
            identityUuid == other.identityUuid && termId == other.termId && source == other.source && boundAt == other.boundAt

    override fun hashCode(): Int = arrayOf<Any?>(identityUuid, termId, source, boundAt).fold(0) { hash, value ->
        31 * hash + (value?.hashCode() ?: 0)
    }

    override fun toString(): String =
        "IdentityTagBinding[identityUuid=$identityUuid, termId=$termId, source=$source, boundAt=$boundAt]"
}
