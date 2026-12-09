package tech.zhenbei.unilibs.iam.local.tool

import tech.zhenbei.unilibs.iam.tool.ToolManifest
import tech.zhenbei.unilibs.iam.tool.ToolManifestPublishResult
import tech.zhenbei.unilibs.iam.tool.ToolManifestPublisher

/**
 * `local` 模式的工具清单同步端口（恒等 no-op）：本地模式
 * 无远端工具提供方目录，manifest 同步退化为恒等操作——返回全默认
 * {@link ToolManifestPublishResult}（零新增 / 零更新 / 零 stale / 零补齐），
 * 调用方无需感知模式差异。
 */
object NoopToolManifestPublisher : ToolManifestPublisher {

    override fun publish(manifest: ToolManifest): ToolManifestPublishResult = ToolManifestPublishResult()
}
