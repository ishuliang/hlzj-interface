# 项目入口与分层

[返回功能目录](../FEATURES.md)

- Java 8 的 Spring Boot 应用扫描启动类所在包。`shijitan` 与 `shijitan-dev` 装配康平查询、报告拉取与短信。Token 与 SM4 另有属性开关。[启动类](../../src/main/java/com/hjk/init/hems/hemsinterface/HemsInterfaceApplication.java)、[配置与运行](../CONFIGURATION.md)
- 康平并非单独的 profile。HTTP 入口在 `controller/kangping` 与 `controller/shijitan`，服务及两个实际出站客户端在 `service/shijitan` 和 `client/shijitan`。[业务入口与调用链](shijitan.md)
- `trSqlSessionFactory` 使用 `trDatasource`，扫描世纪坛 Mapper 并加载 `mapper/tr/shijitan/*.xml`。每份报告写入使用 `trTransactionManager`。[数据源配置](../../src/main/java/com/hjk/init/hems/hemsinterface/config/TrDataSourceConfig.java)、[Mapper 接口](../../src/main/java/com/hjk/init/hems/hemsinterface/mapper/tr/shijitan)、[SQL XML](../../src/main/resources/mapper/tr/shijitan)
