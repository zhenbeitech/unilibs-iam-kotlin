package tech.zhenbei.unilibs.iam.authn

/**
 * 凭证无效（L0）——{@code TokenValidator}/{@code CredentialIssuer}
 * 认证失败的类型化契约异常，401 语义：token 伪造、过期、已吊销、refresh 已消费、
 * 断言 secret 不符、主体已禁用等。
 *
 * <p>禁止语义混用：「能力缺席」走 {@code CapabilityNotSupportedException}，「权限
 * 事实不可得」走 {@code PermissionSourceUnavailable}，「无权限」走实现自定义 403 语义
 * ——本异常只表达「凭证不成立」，宿主异常映射层据此固定转 401。
 */
open class InvalidCredentialException : RuntimeException {

    constructor(message: String) : super(message)

    constructor(message: String, cause: Throwable?) : super(message, cause)
}
