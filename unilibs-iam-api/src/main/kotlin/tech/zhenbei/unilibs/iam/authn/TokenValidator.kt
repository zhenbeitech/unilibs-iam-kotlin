package tech.zhenbei.unilibs.iam.authn

import tech.zhenbei.unilibs.iam.context.AuthenticationContext

/**
 * 凭证验签面（L0，「一发一验」的「验」）——逐请求把 token
 * 解析为 {@link AuthenticationContext} 芯，由宿主 filter 写入 holder。
 *
 * <p>失败语义 fail-closed：伪造/过期/吊销/格式非法一律抛
 * {@link InvalidCredentialException}（类型化 401 语义），绝不返回降级芯（空芯会被
 * 下游误当匿名放行）。
 */
@JvmSuppressWildcards
interface TokenValidator {

    /**
     * 逐请求验签/查会话 → L0 芯（芯不变量：humanRef 与 machinePrincipal 恰一非空）。
     *
     * @throws InvalidCredentialException token 伪造、过期、已吊销或格式非法
     */
    fun validate(token: String): AuthenticationContext
}
