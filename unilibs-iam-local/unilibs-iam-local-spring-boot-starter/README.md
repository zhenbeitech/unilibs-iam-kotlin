# unilibs-iam-local-spring-boot-starter

Local IAM 的 Spring Boot 集成入口，生产与测试源码统一 Kotlin，直接依赖 local-biz。
原 local-spring 的装配、适配、自动配置资源和测试已全部并入本模块，不再保留独立 Spring 模块。
Maven 坐标继续使用 `tech.zhenbei:unilibs-iam-local-spring-boot-starter`。

当前提供身份服务，以及存在对应仓储时的组织/角色/认证/机器服务条件装配、
SpringIamUnitOfWork（加入宿主 REQUIRED 事务）和 BcryptPasswordHasher
（cost 12，不接受 legacy 快速摘要）。原公开包名保持不变，消费方无需调整 import。
权限目录通过 LocalPermissionCatalog 声明；未声明时为空目录，默认角色流程拒绝未知权限。

领域流程由 local-biz 提供。本模块不绑定 ORM、不携带 schema；应用显式选择持久化适配。
不包含产品 Controller、固定权限目录、受众或 UIAM SDK。
仓储和真实事务仍须由宿主提供；端口统一定义于 `unilibs-iam-api` 的 `local.*` 包。
依赖链为 starter → local-biz → iam-api，无独立 local-api 制品。
认证引擎已存在，真实 PostgreSQL 联验与独立示例验收仍待完成。

完整边界与状态见 [Local IAM](../README.md)。
