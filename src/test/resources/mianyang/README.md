# 重大阳性列表 SQL 回归

`QualityCrisisRegression.java` 直接读取实际 Mapper XML，在 H2 的 SQL Server 兼容模式下验证列表行数、通知与随访关系、操作ID、删除后刷新、手工新增及患者隔离，不连接医院数据库。

从 interface 仓库根目录执行（Java 21，H2 jar 路径按本机填写）：

```text
java --class-path <H2-JAR> src/test/resources/mianyang/QualityCrisisRegression.java src/main/resources/mapper/wj/mianyang/QualityCrisisMapper.xml
```

该命令是独立 SQL 回归，不随 `mvn test` 自动执行；Maven 内的 `QualityCrisisMapperTest` 负责参数绑定与查询结构契约。Java 21、H2 仅用于独立回归，不改变业务服务 Java 8 版本及其生产依赖。
