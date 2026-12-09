package tech.zhenbei.unilibs.iam.subject

/** Optional subject operations. A false declaration must reject with CapabilityNotSupportedException. */
@JvmSuppressWildcards
enum class SubjectOperation {
    IDENTIFIER_LOOKUP, ACTIVATION, UNLINK_EXACT, PROFILE_PATCH, RETIRE, MERGE
}
