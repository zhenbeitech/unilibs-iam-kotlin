package tech.zhenbei.unilibs.iam.tool

/**
 * 工具调用主体词表（五步 Fail-Closed PEP 管线步骤① 定标）。
 *
 * <p>进程内词表，不挂 JSON 绑定注解——wire 形状由各模式适配层
 * （local / 外部 IAM / sidecar）自行钉扎，本枚举只钉 PEP 管线判权输入的
 * 四态分流：自然人、受托 agent、自主 agent、纯机器。
 */
@JvmSuppressWildcards
enum class ToolCallerType {

    HUMAN,
    AGENT_DELEGATED,
    AGENT_AUTONOMOUS,
    MACHINE
}
