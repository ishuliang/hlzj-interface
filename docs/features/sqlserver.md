# SQL Server 连接与 SQL 执行

[返回功能目录](../FEATURES.md)

- `shijitan-dev` profile 加载独立 SQL Server 数据源，使用 Druid 连接池与 P6Spy SQL 日志。连接信息可由 `SQLSERVER_DATASOURCE_URL`（保留 `jdbc:p6spy:sqlserver:` 前缀）、`SQLSERVER_DATASOURCE_USERNAME`、`SQLSERVER_DATASOURCE_PASSWORD` 覆盖。[Profile 配置](../../src/main/resources/application-shijitan-dev.yml)、[数据源装配](../../src/main/java/com/hjk/init/hems/hemsinterface/config/SqlServerDataSourceConfig.java)、[P6Spy 配置](../../src/main/resources/spy.properties)
- `POST /api/sqlserver/execute` 接收 JSON 的 `sql` 字符串并执行，查询结果放在 `data.rows`，更新影响行数放在 `data.updateCount`。[Controller](../../src/main/java/com/hjk/init/hems/hemsinterface/controller/sqlserver/SqlExecutionController.java)、[执行服务](../../src/main/java/com/hjk/init/hems/hemsinterface/service/sqlserver/SqlExecutionService.java)
- 该路由未加 `@IntegrationInbound` 或 `@Sm4Envelope`，不会进入 Token 或 SM4 业务处理；世纪坛 Token 安全链明确将 POST 路由设为 `permitAll`。[Token 安全链](../../src/main/java/com/hjk/init/hems/hemsinterface/config/token/GlobalTokenSecurityConfiguration.java)
- SQL 按连接账号权限执行。当前配置建议只用于受控的 `shijitan-dev` 联调环境。
