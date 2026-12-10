# 功能入口与调用链索引

本分支保留 Token、SM4-GCM、世纪坛、康平和短信。康平与短信装配在世纪坛 `shijitan` / `shijitan-dev` 两个 profile 下。

| 当前任务 | 阅读文档 |
| --- | --- |
| 启动类、Controller 和 Service 分层、`tr` 数据源 | [项目入口与分层](features/overview.md) |
| Token 签发、Bearer 校验、路由权限、出站换令牌 | [Token 签发、校验与出站认证](features/token.md) |
| SM4 信封、请求响应加解密、重放校验、联调入口 | [SM4-GCM 对接信封](features/sm4-gcm.md) |
| 世纪坛康平查询、手工拉取报告、落库、短信和回执 | [世纪坛与康平报告、短信](features/shijitan.md) |
| 康平报告任务与重放记录清理、启动动作、消息监听 | [自动调度、启动动作与消息监听](features/tasks.md) |
| SQL Server SQL 执行接口 | [SQL Server 连接与 SQL 执行](features/sqlserver.md) |
| 按功能查测试类和隔离夹具 | [重点测试定位](features/tests.md) |

核对 profile、环境变量或本地启动方式时，查阅[配置与本地运行](CONFIGURATION.md)。
