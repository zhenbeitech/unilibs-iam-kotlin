package tech.zhenbei.unilibs.iam.capability

/**
 * 可选能力（capability）未支持（L0，能力缺席三分法）：
 * 引擎或部署形态未实现该能力时，capability 接口 default 方法抛出的类型化契约异常。
 * 「能力缺席」必须可与「能力在位但无权（403 语义）」「请求语义本模式不可能完成（409 语义）」
 * 区分，禁止裸 {@link UnsupportedOperationException}——类型不可识别，调用方漏探
 * {@code supported()} 即静默劣化。本类型是 {@code PiiCapabilityNotSupportedException}
 * 契约纪律在 L0 的中立范本。
 *
 * <p>正常调用方经各 capability 的 {@code supported()} 探测后不会触达本异常；它面向
 * 两类场景：① 防御性调用（探测与调用之间的竞态）；② TCK 契约测试锁死缺省语义
 * （{@code tech.zhenbei.unilibs.iam.tck.CapabilityContract}）。
 *
 * <p>本类型位于 {@code iam.capability} 中立面包（authn/subject 两域 capability 共用，
 * 不从属于任一域包）。
 */
open class CapabilityNotSupportedException : RuntimeException {

    /**
     * 按 capability 接口构造（与存量 {@code PiiCapabilityNotSupportedException} 同形，
     * 消息含接口全名便于定位）。
     */
    constructor(capability: Class<*>) : super("Capability not supported in this engine/deployment: " + capability.name)

    /**
     * 自定义消息形态（实现可补充引擎/部署形态信息）。
     */
    constructor(message: String) : super(message)
}
