package tech.zhenbei.unilibs.iam.menu

/**
 * 管理面调整未命中目标行（code 不存在或并发 0 行命中）。
 * 宿主 advice 层负责映射 404；供应方不得以裸 NoSuchElementException 表达。
 */
class MenuNotFoundException(
    code: String,
) : RuntimeException("Menu not found: $code")
