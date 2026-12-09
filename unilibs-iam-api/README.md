# unilibs-iam-api

IAM 的模式无关契约制品。包含标准业务能力接口、TCK，以及 local/外部 IAM 共用的宿主身份
投影存储协议和事务端口。生产源码不依赖 Spring、ORM、具体表或产品类型。

L0 不持有产品权限、员工、渠道目录、受众或 HTTP 约定。标识类型为开放 code；
组织成员只包含主体、节点和显示名，联系方式由业务项目富化。

- `iam.{subject,authn,authz,identity,org,machine,menu,...}`：通用类型和服务契约。
- `iam.identity.persistence` / `iam.transaction`：local/外部 IAM 均使用的宿主投影和事务端口。

本地存储 SPI、散列机制和领域规则位于 `unilibs-iam-local-biz`，Spring 装配位于 local
starter；只依赖 api 的应用无需引入或装配本地引擎，也不会获得 local 专属 API。

产品契约由业务项目的 API 模块拥有。独立部署的外部 IAM server 对本 kit 没有构建或源码
依赖。

api 不含 `iam.local.*` 存储契约包，也没有重复的认证/机器业务门面；
本地引擎只实现公共业务契约，或在 local-biz 内使用私有存储 SPI。
