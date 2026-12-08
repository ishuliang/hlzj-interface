# 项目入口与分层

[返回功能目录](../FEATURES.md)

| 从哪里进 | 运行时如何定位 | 源码 |
|---|---|---|
| 应用启动 | 单个 Maven JAR，Java 8、Spring Boot `2.1.0.RELEASE`。启动类打印有效 profile，扫描主包组件和 tk.mybatis Mapper，排除 Boot 默认数据源及默认 Web Security、用户服务自动配置。根目录交接说明见协作约定，绵阳的 SQL 回归另有专项 README。 | [POM](../../pom.xml)、[HemsInterfaceApplication](../../src/main/java/com/hjk/init/hems/hemsinterface/HemsInterfaceApplication.java)、[协作约定](../../AGENTS.md)、[绵阳测试 README](../../src/test/resources/mianyang/README.md) |
| HTTP 与外部调用 | 先找 Controller 的类和方法映射，再按注入的 Bean 名查 Service。世纪坛短信与康平客户端在 `client/shijitan`，其他站点的外部调用也可能直接在 Service 中。 | [Controller](../../src/main/java/com/hjk/init/hems/hemsinterface/controller)、[Service](../../src/main/java/com/hjk/init/hems/hemsinterface/service)、[站点客户端](../../src/main/java/com/hjk/init/hems/hemsinterface/client/shijitan) |
| `tr` 主库与 `wj` 院方数据源 | `trSqlSessionFactory` 创建时会取数据库连接并加载 `mapper/tr/**/*.xml`。`wjSqlSessionFactory` 受开关、profile 和医院名条件限制，加载 `mapper/wj/**/*.xml`。世纪坛报告使用 `trTransactionManager`。 | [TrDataSourceConfig](../../src/main/java/com/hjk/init/hems/hemsinterface/config/TrDataSourceConfig.java)、[WjDataSourceConfig](../../src/main/java/com/hjk/init/hems/hemsinterface/config/WjDataSourceConfig.java)、[Mapper XML](../../src/main/resources/mapper) |
