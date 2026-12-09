# unilibs-iam-local-biz

本地 IAM 业务实现，生产与测试源码统一 Kotlin，直接依赖统一的 `unilibs-iam-api`。
当前包含身份、组织/成员/同步/数据范围、角色和机器生命周期流程，以及纯 JDK TOTP。
本地引擎统一使用 `tech.zhenbei.unilibs.iam.local.*` 包，按 authn/authz/identity/org/machine/menu 分域。
抽象基类与默认实现归入同一领域包；biz 提供通用规则实现，不要求所有类都是抽象类。
通用文本脱敏工具 `PiiMask` 已归入 `unilibs-common` 的 `tech.zhenbei.unilibs.common.text`，
本模块不再携带 `iam.support.text`；宿主直接依赖 common，不经本地引擎获取公共工具。
TOTP issuer 由产品传入，缺省 IAM。
领域流程不依赖 Spring、JDBC、MyBatis、JPA 或具体表；事务和存储经端口传入。
认证/会话/挑战/限流流程已在本模块，管理员初始化由 starter 装配。
真实 PostgreSQL 联验与独立 Java 示例验收仍待完成，见父项目设计。

完整边界与状态见 [Local IAM](../README.md)。
