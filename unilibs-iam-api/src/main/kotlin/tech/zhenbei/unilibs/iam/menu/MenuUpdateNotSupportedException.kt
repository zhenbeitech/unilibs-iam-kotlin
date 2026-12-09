package tech.zhenbei.unilibs.iam.menu

import tech.zhenbei.unilibs.iam.capability.CapabilityNotSupportedException

/**
 * 本供应方不支持菜单管理面写操作（如外部 IAM 远端目录只读）。
 * 类型化自 [CapabilityNotSupportedException]：与「能力在位但无权」「请求语义不可能完成」
 * 区分，调用方可据此类让管理端点降级只读而非 500。
 */
class MenuUpdateNotSupportedException(
    message: String = "Menu managed update not supported by this provider",
) : CapabilityNotSupportedException(message)
