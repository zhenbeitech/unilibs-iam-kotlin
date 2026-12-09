package tech.zhenbei.unilibs.iam.subject

/**
 * membership 供给工作流可选能力（L0，<b>占位</b>）——
 * 「membership 供给工作流」尚待裁决（join-apply 申请侧 + invitation 邀请侧是同一
 * 工作流的两个方向），落地时才定签名。倾向裁决：工作流的审批链路、通知触点是宿主
 * 体验（L1）；L0 只需保证「工作流终点幂等建档 membership」的语义钩子。
 *
 * <p>当前只立 capability 席位 + 缺省 not-supported，方法面留空；先于签名裁决放方法
 * 会把未定工作流形状泄进 L0。装配纪律同 {@code MfaCapability}：bean 在位缺省实现 +
 * {@code supported()} 探测，不用 bean 缺席 + ObjectProvider。
 */
@JvmSuppressWildcards
interface MembershipProvisioning {

    /**
     * 能力探测：占位阶段恒 {@code false}（无实现面）；工作流裁决落地后按实现覆写。
     */
    fun supported(): Boolean = false
}
