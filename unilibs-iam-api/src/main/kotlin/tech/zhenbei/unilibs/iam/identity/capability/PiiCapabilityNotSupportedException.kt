package tech.zhenbei.unilibs.iam.identity.capability

/** A missing optional capability, distinct from no match or no permission. */
open class PiiCapabilityNotSupportedException(capability: Class<*>) :
    RuntimeException("PII capability not supported in this deployment mode: ${capability.name}")
