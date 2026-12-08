# 配置与本地运行

本地联调选 `shijitan-dev`，另一个世纪坛 profile 是 `shijitan`。下文的「Java 缺省」指字段初值或条件表达式的回退值，「profile 值」指加载仓库 YAML 后、应用外部覆盖前的值。现场地址、账号、密码、Token 和密钥使用占位符。接口与调用方向见[功能索引](FEATURES.md)。

[本地启动](#1-从本地启动) · [数据库与 Redis](#3-世纪坛数据库redis-与对端地址) · [Token](#4-token-签发入站要求与出站凭据) · [SM4 方向表](#5-sm4-gcm-的-partner-与方向) · [验证覆盖](#7-核对覆盖是否生效)

## 1. 从本地启动

1. 在仓库根目录用 `java -version`、`mvn -version` 检查 JDK 和 Maven。构建目标为 Java 8，父 POM 为 Spring Boot `2.1.0.RELEASE`，仓库使用本机 Maven，无 Wrapper。入口为 `HemsInterfaceApplication.main`。[pom.xml](../pom.xml)、[启动类](../src/main/java/com/hjk/init/hems/hemsinterface/HemsInterfaceApplication.java)
2. 准备授权的本地 MySQL `tr` 库、相应业务表、Redis 以及本次联调需要的对端配置。`trSqlSessionFactory` 创建时立即取连接，数据库须在 HTTP 服务就绪前可达。世纪坛的驱动要求 `jdbc:p6spy:mysql:` URL。报告写入涉及的表和扩展列见[康平字段与 SQL 说明](shijitan/kangping-report.md)。
3. 在当前 PowerShell 会话选择 profile、覆盖基础设施并启动。示例中的地址与凭据由本地环境提供，真实值通过团队的 Secret 注入。只验证配置时，无需调用拉取、推送、短信等业务接口。

```powershell
$env:SPRING_PROFILES_ACTIVE = 'shijitan-dev'
$env:SERVER_PORT = '18102'
$env:SPRING_DATASOURCE_TR_URL = 'jdbc:p6spy:mysql://<DB_HOST>:<DB_PORT>/<DATABASE>'
$env:SPRING_DATASOURCE_TR_USERNAME = '<DB_USER>'
$env:SPRING_DATASOURCE_TR_PASSWORD = '<DB_PASSWORD>'
$env:KANGPING_REDIS_HOST = '<REDIS_HOST>'
$env:KANGPING_REDIS_PASSWORD = '<REDIS_PASSWORD>'
$env:SHIJITAN_PARTNER_URL = '<PARTNER_BASE_URL>'
mvn spring-boot:run
```

启动成功后，在日志的 `当前环境` 中核对 `shijitan-dev`，在另一个 PowerShell 终端用 `Get-NetTCPConnection -State Listen -LocalPort 18102` 核对本次覆盖的端口。关闭启动进程和临时终端即可结束会话级覆盖。Linux/macOS 在准备好相同连接参数后，可用 `SPRING_PROFILES_ACTIVE=shijitan-dev mvn spring-boot:run`。

| 操作 | 命令与产物 |
|---|---|
| 单测 | `mvn test`。聚焦示例 `mvn "-Dtest=TokenConfigurationTest,MockEnvelopeTest,KangpingReportPullTest" test`。[重点用例与已知差异](FEATURES.md#7-重点测试定位) |
| 打包与运行 | `mvn clean package`，选择 profile 后运行 `java -jar target/hems-interface-0.0.1-SNAPSHOT.jar`。POM 的 `prepare-package` 默认复制 Java、选定的 resources 和 POM 到可执行 JAR 的 `BOOT-INF/classes/META-INF/dsh-source/`。`dsh.source.skip` 缺省 `false`，`mvn clean package "-Ddsh.source.skip=true"` 可关闭此次复制。`BOOT-INF/classes/git.properties` 由独立插件生成，`dsh.git.commit` 缺省 `HEAD`。[POM](../pom.xml) |
| GitLab MR 校验 | `node --test tests/check-commit-message.test.mjs` 验证提交格式脚本。MR 流水线另执行脚本校验实际提交范围。[CI 定义](../.gitlab-ci.yml)、[Node 测试](../tests/check-commit-message.test.mjs) |

## 2. 配置文件索引

| 文件 | 选用条件与用途 |
|---|---|
| [application.yml](../src/main/resources/application.yml) | 基础配置，显式 `spring.profiles.active=ocdtest`。`server.port=10004`、`server.servlet.context-path=/`、`server.tomcat.uri-encoding=UTF-8`、`spring.servlet.multipart.max-file-size` 与 `max-request-size` 均为 `30MB`。`swagger.enabled=false`、`occupational.enabled=false`。裸跑还会加载 `ocdtest`，该文件把职业健康开关设为 `true`。 |
| [application-shijitan.yml](../src/main/resources/application-shijitan.yml) | `shijitan`。HTTP 8102、Redis DB 8，体软出站加密并动态换 Token。 |
| [application-shijitan-dev.yml](../src/main/resources/application-shijitan-dev.yml) | `shijitan-dev`。继承 HTTP 10004、Redis DB 0，体软出站明文且优先使用固定 Token。 |
| [spy.properties](../src/main/resources/spy.properties)、[logback-spring.xml](../src/main/resources/logback-spring.xml) | P6Spy 的 SQL 日志和 Logback 的输出、轮转及保留上限。两个世纪坛 profile 均写文件，细节见第 6 节。 |

其他 profile 与该文件声明的 `hospital.name` 如下。站点 Bean 使用的条件可能是 profile、医院标识或开关，须以对应类为准。

| Profile / 文件 | `hospital.name`（源码值） |
|---|---|
| `dev` / [application-dev.yml](../src/main/resources/application-dev.yml) | `xiangya` |
| `deyangshirenmin` / [application-deyangshirenmin.yml](../src/main/resources/application-deyangshirenmin.yml) | `zhenlang` |
| `donghua` / [application-donghua.yml](../src/main/resources/application-donghua.yml) | `donghua` |
| `ocdtest` / [application-ocdtest.yml](../src/main/resources/application-ocdtest.yml) | `common` |
| `prod` / [application-prod.yml](../src/main/resources/application-prod.yml) | `common` |
| `syrmprod` / [application-syrmprod.yml](../src/main/resources/application-syrmprod.yml) | `common` |
| `test` / [application-test.yml](../src/main/resources/application-test.yml) | `common` |
| `tianfangda` / [application-tianfangda.yml](../src/main/resources/application-tianfangda.yml) | `tianfangda` |
| `tianrui` / [application-tianrui.yml](../src/main/resources/application-tianrui.yml) | `tianrui` |
| `tiaoding` / [application-tiaoding.yml](../src/main/resources/application-tiaoding.yml) | `tiaoding` |
| `tiaodingdev` / [application-tiaodingdev.yml](../src/main/resources/application-tiaodingdev.yml) | `tiaoding` |
| `weining` / [application-weining.yml](../src/main/resources/application-weining.yml) | `weining` |
| `zhongke` / [application-zhongke.yml](../src/main/resources/application-zhongke.yml) | `zhongke` |
| `zhongkedev` / [application-zhongkedev.yml](../src/main/resources/application-zhongkedev.yml) | `zhongke` |

## 3. 世纪坛数据库、Redis 与对端地址

| 配置 | `shijitan` | `shijitan-dev` | 用途与覆盖 |
|---|---|---|---|
| `server.port` | 8102 | 继承 10004 | `SERVER_PORT` 覆盖实际监听端口。 |
| `hospital.name` / `spring.hospital` | `shijitan` / `kangping` | `shijitan` / `${KANGPING_HOSPITAL:kangping}` | 前者用于站点条件。后者在 `SysConfigServiceImpl` 拼成 Redis 键前缀 `hems:sys:config:<hospital>:`，该类的 Java 回退值为 `helian`。[缓存实现](../src/main/java/com/hjk/init/hems/hemsinterface/service/impl/SysConfigServiceImpl.java) |
| `spring.datasource.tr.*` | Druid、MySQL、P6Spy | 同左 | `driver-class-name=com.p6spy.engine.spy.P6SpyDriver`、`db-type=mysql`。`url`、`username`、`password` 在 YAML 中有值，覆盖用第 1 节的 `SPRING_DATASOURCE_TR_*`。[TrDataSourceConfig](../src/main/java/com/hjk/init/hems/hemsinterface/config/TrDataSourceConfig.java) |
| `spring.datasource.tr.druid.*` | YAML 声明 initial-size/min-idle/max-active 为 10/10/50，max-wait 为 60000，connection-timeout/read-timeout 均为 30000 | 同左 | `@ConfigurationProperties("spring.datasource.tr")` 直接绑定 `DruidDataSource`。用 dev YAML 和项目依赖绑定该 Bean，连接前实测 `initialSize=0`、`minIdle=0`、`maxActive=8`、`maxWait=-1`。排查池容量看 Bean getter。现场池大小及连接超时待验证。 |
| `spring.redis.*` | `port=6379`，`database=8`，`timeout=5000` ms | `port=6379`，`database=0`，`timeout=5s` | 两份均配置 host/password。dev 显式接受 `KANGPING_REDIS_HOST`、`KANGPING_REDIS_PORT`、`KANGPING_REDIS_DATABASE`、`KANGPING_REDIS_PASSWORD`。非 dev 还声明 `jedis.pool` 数值，现场客户端及连接池待验证。 |
| `hospital.api.url` / `local-mock.base-url` | `hospital.api.url` 引用体软出站 base-url。主检出站引用 `local-mock.base-url`，体软出站另有独立地址 | `hospital.api.url` 同左。主检和体软出站地址均引用 `local-mock.base-url` | `SHIJITAN_PARTNER_URL` 设置 `local-mock.base-url`。康平客户端实际注入的 `thirdPartyOutboundSettings` 绑定 `api-security.partners.third-party.outbound`，见下文方向表。[装配](../src/main/java/com/hjk/init/hems/hemsinterface/config/ShijitanConfiguration.java)、[KangpingClient](../src/main/java/com/hjk/init/hems/hemsinterface/client/shijitan/kangping/KangpingClient.java) |
| `hospital.operateName` | 有 profile 回退值 | 同左 | `KANGPING_OPERATE_NAME` 覆盖接口操作人标识。站点服务中可见 `@Value` 取值，当前康平客户端和报告拉取服务未引用此项。[东华报告服务](../src/main/java/com/hjk/init/hems/hemsinterface/service/donghua/impl/ReportDataServiceImpl.java) |

`wj` 数据源使用独立的 `spring.datasource.wj.*` 前缀。注册条件同时要求 `spring.datasource.wj.enabled=true`（缺省 true）、`spring.profiles.active` 的属性字符串不等于 `dev`，且 `hospital.name` 精确匹配 `xiangYa`、`dongfang`、`tongRenRenMin`、`xinJiangBingTuan`、`heNanShengRenMin`、`zhouShan`、`common`、`tiaoding`、`tianfangda` 其中之一。两个世纪坛 profile 的医院名均不在该列表内。部分通用 Controller 只检查 `wj.enabled`，排查数据访问时应单独确认实际使用的 Mapper 和 SessionFactory。[WjDataSourceConfig](../src/main/java/com/hjk/init/hems/hemsinterface/config/WjDataSourceConfig.java)、[通用 Controller](../src/main/java/com/hjk/init/hems/hemsinterface/controller/common/GeneralController.java)

## 4. Token 签发、入站要求与出站凭据

| 配置 | Java 缺省 / 两个世纪坛 profile | 作用及覆盖 |
|---|---|---|
| `api-token.enabled` | `false` / `${API_TOKEN_ENABLED:true}` | 注册签发、认证与方法权限组件。世纪坛安全链按 profile 生效。哪些接口要求权限见[入站权限表](FEATURES.md#2-token-签发校验与出站认证)。 |
| `api-token.inbound.mainExam.required` / `thirdParty.required` | Java 均 `true`。主检两份均 `false`。体软 `shijitan` 为 `${THIRD_PARTY_INBOUND_TOKEN_REQUIRED:true}`，dev 显式 `false` | 分别控制指定主检及第三方路由的入站 Bearer 要求。Mock 信封生成有独立的方法权限。 |
| `api-token.token-service.signing-key` | 无 Java 默认，两份 YAML 均有回退值 | 用 `SHIJITAN_JWT_SIGNING_KEY` 注入 `<JWT_SIGNING_KEY>`。HS256 要求至少 32 个 UTF-8 字节。代码还校验签名、客户端凭据及已启用加密方向的密钥分离。[IntegrationJwtCodec](../src/main/java/com/hjk/init/hems/hemsinterface/service/token/IntegrationJwtCodec.java) |
| `api-token.token-service.never-expire` / `default-expires-in-seconds` | Java `false` / 7200 秒。两份 YAML `${API_TOKEN_NEVER_EXPIRE:false}` / 6000 秒 | 有期 JWT 写入 `exp`。永久模式省略 `exp`，签发响应的 `expires_in=-1`，`expires_at`、`expires_at_local` 为 `null`。[IntegrationTokenService](../src/main/java/com/hjk/init/hems/hemsinterface/service/token/IntegrationTokenService.java) |
| `api-token.token-service.issuer`、`audience`、`expires-at-local-time-zone`、`requests-per-minute` | Java 分别为 `hems-interface`、`hems-integration`、`Asia/Shanghai`、60。世纪坛沿用 | 前两项用于 JWT 校验，时区用于响应的本地时间。签发接口还限制每分钟最多记录 64 个来源。[TokenProperties](../src/main/java/com/hjk/init/hems/hemsinterface/config/token/TokenProperties.java)、[TokenController](../src/main/java/com/hjk/init/hems/hemsinterface/controller/token/TokenController.java) |
| `api-token.clients[]`、`api-token.test-tokens-enabled` | Java 客户端列表为空、测试 Token 关闭。两份 YAML 登记两个启用的客户端，权限分别为 `[hl, tr]`、`[tr]`，开关为 `${API_TEST_TOKENS_ENABLED:true}` | 客户端凭据各用 `SHIJITAN_HL_CLIENT_SECRET`、`SHIJITAN_TR_CLIENT_SECRET`。仅在开关开启时注册入站 `clients[].test-token`，其中一个引用 `local-mock.token`（`SHIJITAN_FIXED_TOKEN`）。[TokenRegistry](../src/main/java/com/hjk/init/hems/hemsinterface/config/token/TokenRegistry.java) |

出站令牌使用 `api-token.outbound.<partner>.*`。Java 缺省 `enabled=false`，提前刷新窗口为 60 秒。开启后优先取非空 `fixed-token`，否则用 `endpoint-url`、`client-id`、`client-secret` 动态换取。入站 `test-tokens-enabled` 与出站 `fixed-token` 各自独立。[OutboundTokenProvider](../src/main/java/com/hjk/init/hems/hemsinterface/service/token/OutboundTokenProvider.java)、[凭据交换适配器](../src/main/java/com/hjk/init/hems/hemsinterface/service/token/adapter/ClientCredentialsTokenAdapter.java)

| 出站 partner | `shijitan` | `shijitan-dev` |
|---|---|---|
| `mainExam` | `${MAIN_EXAM_OUTBOUND_TOKEN_ENABLED:false}`。`fixed-token` 引用 `local-mock.token`，刷新窗口 60 秒。可通过 `MAIN_EXAM_TOKEN_URL`、`MAIN_EXAM_OUTBOUND_CLIENT_ID`、`MAIN_EXAM_OUTBOUND_CLIENT_SECRET` 提供动态凭据，三者 YAML 回退值为空。 | 同左。固定值有内容时优先使用。 |
| `thirdParty`（康平实际使用） | `enabled=true`，未设固定 Token。动态端点为体软出站 `base-url` 加 `/auth/token`，凭据有 profile 配置值。刷新窗口 20 秒。 | `${THIRD_PARTY_OUTBOUND_TOKEN_ENABLED:true}`。固定值引用 `local-mock.token`。未提供固定值时，动态地址取 `THIRD_PARTY_TOKEN_URL`，回退为体软出站 `base-url` 加 `/api/auth/token`。刷新窗口 20 秒。 |

## 5. SM4-GCM 的 partner 与方向

`api-security.enabled` 的 Java 缺省为 `false`，两个世纪坛 profile 均启用。`api-security.environment` 隔离安全状态，Java 无默认，两个 profile 均取 `shijitan`，dev 可用 `SHIJITAN_SECURITY_ENVIRONMENT` 覆盖。下表是 `api-security.partners.<partner>.<方向>.crypto.enabled` 的 profile 值。**inbound** 从对方到本服务，**outbound** 从本服务到对方。[配置模型](../src/main/java/com/hjk/init/hems/hemsinterface/config/integration/IntegrationSecurityProperties.java)、[注册表校验](../src/main/java/com/hjk/init/hems/hemsinterface/config/integration/SecurityRegistry.java)、[信封格式与处理链](FEATURES.md#3-sm4-gcm-对接信封)

| Partner / 方向 | `shijitan` | `shijitan-dev` | `crypto.key-hex` 的配置来源 |
|---|---|---|---|
| `mainExam.inbound` | 关，明文 | 关，明文 | 非 dev 引用 `local-mock.sm4-key`。dev 直接配置本方向的值。 |
| `mainExam.outbound` | 开，SM4 | 开，SM4 | 非 dev 引用 `local-mock.sm4-key`。dev 直接配置本方向的值。 |
| `thirdParty.inbound` | 开，SM4 | 开，SM4 | 两份均直接配置本方向的值。 |
| `thirdParty.outbound` | 开，SM4 | 关，明文 | 两份均直接配置本方向的值。 |

`SHIJITAN_SM4_KEY` 只设置 `local-mock.sm4-key`，因此当前只有非 dev 主检的两个方向引用它。启用加密的方向要求 `key-hex` 为 32 个十六进制字符（16 字节）。单独覆盖方向时使用第 7 节的 partner Map 写法。

| 配置 | Java 缺省 / 世纪坛配置 | 使用位置 |
|---|---|---|
| `api-security.partners.<partner>.operations` / `api-security.routes` | Java 分别为空列表。世纪坛登记主检的 `latestQuestionnaire/queryReportNo/queryPatientExamResult` 及体软的 `reportPreviewPatientId/queryReportNo/queryPatientExamResult`，操作名各带 `mainExam.` 或 `thirdParty.` 前缀。两份 `routes: []` | 通过 Controller 的 `@IntegrationInbound` 绑定已登记的操作。[InboundBindings](../src/main/java/com/hjk/init/hems/hemsinterface/filter/integration/InboundBindings.java) |
| 各方向 `crypto.enabled`、`random-nonce`、`replay-protection-enabled`、`timestamp-validation-enabled` | Java 分别为 `false`、`false`、`true`、`true`。世纪坛 `enabled` 见上表，其余三项在四个方向均为 `true`、`false`、`false` | 分别控制是否用信封、是否生成随机 nonce、接收时是否查重及校验时间窗。[DirectionPolicy](../src/main/java/com/hjk/init/hems/hemsinterface/domain/integration/DirectionPolicy.java) |
| `api-security.crypto-defaults.allowed-clock-skew-seconds`、`replay-retention-seconds`、`max-plaintext-bytes` | Java 与两份 YAML 均为 300 秒、660 秒、10485760 字节（10 MiB） | 单方向 `crypto` 下同名字段可覆盖。保留时间至少为 `2 × 允许时钟偏差 + 60 秒`。[DirectionPolicy](../src/main/java/com/hjk/init/hems/hemsinterface/domain/integration/DirectionPolicy.java) |
| `api-security.data-source-bean` / `nonce-contexts` | Java 为 `trDatasource` / 空 Map。世纪坛使用随机 nonce | 计数器模式需要方向 `nonce-context-ref` 及 `local-instance-id`、`peer-instance-ids`、`state-namespace`。JDBC 使用 `integration_security_counter`、`integration_security_replay`，现场 DDL、实例编号分配待验证。[状态存储装配](../src/main/java/com/hjk/init/hems/hemsinterface/config/integration/IntegrationSecurityConfiguration.java)、[JDBC 实现](../src/main/java/com/hjk/init/hems/hemsinterface/repository/crypto/JdbcSecurityStateStore.java) |
| `api-security.partners.<partner>.outbound.connect-timeout-millis`、`read-timeout-millis`、`ignore-ssl-verify` | Java 为 5000 / 30000 ms / `false`。体软出站两份为 5000 / 60000 ms / `false` | dev 的显式覆盖名是 `KANGPING_API_CONNECT_TIMEOUT`、`KANGPING_API_READ_TIMEOUT`、`KANGPING_API_IGNORE_SSL_VERIFY`，康平业务请求与动态换 Token 共用该 HTTP 配置。[KangpingClient](../src/main/java/com/hjk/init/hems/hemsinterface/client/shijitan/kangping/KangpingClient.java) |
| `api-security.crypto-test-enabled` | 条件缺省关闭。两份 YAML 为 `${SHIJITAN_CRYPTO_TEST_ENABLED:false}` | 与总开关一起控制 `/api/crypto/test/*`。另一个 `/kangping/test/encryptMockEnvelope` 根据所选方向的策略生成信封，通过方法权限检查后，默认 `mainExam/request` 在两个 profile 中均得到 503。[调试 Controller](../src/main/java/com/hjk/init/hems/hemsinterface/controller/debug/CryptoTestController.java)、[Mock 信封服务](../src/main/java/com/hjk/init/hems/hemsinterface/service/shijitan/kangping/impl/MockCryptoServiceImpl.java) |

## 6. 短信、报告、日志与其他业务开关

| 配置 | 缺省 / 触发效果 | 核对位置 |
|---|---|---|
| `sms.account`、`password`、`userid`、`signature` | 四个 Java 字段均为空字符串，两份世纪坛 YAML 均有值。分别注入 `SMS_ACCOUNT`、`SMS_PASSWORD`、`SMS_USERID`、`SMS_SIGNATURE`。短信正文缺少末尾签名时使用配置签名。发送地址为 `SmsClient.SEND_URL` 常量，连接及连接池等待 5 秒，读取 10 秒。 | [SmsProperties](../src/main/java/com/hjk/init/hems/hemsinterface/config/sms/SmsProperties.java)、[短信服务](../src/main/java/com/hjk/init/hems/hemsinterface/service/shijitan/sms/SmsService.java)、[SmsClient](../src/main/java/com/hjk/init/hems/hemsinterface/client/shijitan/sms/SmsClient.java) |
| `shijitan.report-pull.enabled` / `delay-ms` | 两份 YAML 为 `${SHIJITAN_REPORT_PULL_ENABLED:false}` / `${SHIJITAN_REPORT_PULL_DELAY_MS:600000}`。开启会创建任务 Bean。周期注解已注释，当前实际触发方式为手工 HTTP 调用。 | [KangpingReportTask](../src/main/java/com/hjk/init/hems/hemsinterface/task/shijitan/KangpingReportTask.java)、[手工 Controller](../src/main/java/com/hjk/init/hems/hemsinterface/controller/shijitan/TestController.java) |
| `logging.level.com.hjk.init.hems.hemsinterface.client.shijitan.sms.SmsClient` | 两份均为 `${SMS_CLIENT_LOG_LEVEL:DEBUG}`。所有 profile 输出控制台，除精确 `dev`、`test` 外还向 `./shundelogs` 写滚动文件。配置上限 15 天、单文件 2 GB、总量 5 GB。P6Spy 记录 SQL，集成过滤器与康平客户端代码还会记录明文，实际日志访问与保留待验证。 | [Logback](../src/main/resources/logback-spring.xml)、[P6Spy](../src/main/resources/spy.properties)、[IntegrationSecurityFilter](../src/main/java/com/hjk/init/hems/hemsinterface/filter/integration/IntegrationSecurityFilter.java)、[KangpingClient](../src/main/java/com/hjk/init/hems/hemsinterface/client/shijitan/kangping/KangpingClient.java) |
| `swagger.enabled`、`occupational.enabled`、`hospital.wj.db-type` | 前两项的基础 YAML 均为 `false`，`ocdtest` 将职业健康同步设为 `true`。`hospital.wj.db-type` 缺省走 `common`，`oceanbase` 选择另一组通用 Mapper。 | [Swagger](../src/main/java/com/hjk/init/hems/hemsinterface/config/Swagger2Config.java)、[职业健康开关](../src/main/java/com/hjk/init/hems/hemsinterface/config/OccupationalSyncSwitch.java)、[Common Mapper](../src/main/java/com/hjk/init/hems/hemsinterface/config/CommonMapperPrimaryConfig.java)、[OceanBase Mapper](../src/main/java/com/hjk/init/hems/hemsinterface/config/OceanBaseMapperPrimaryConfig.java) |
| `hospital.taskenable`、`hospital.CalendarTask`、`hospital.CalendarUpdateTask` | 对应任务的条件均回退为 `0`。值为 `1` 时分别启用指定站点的周期同步、启动时补历史报告，以及中科的追加更新。另有通用任务与天瑞任务使用各自条件。 | [任务、站点条件与时间](FEATURES.md#6-自动调度启动动作与消息监听) |
| `hems.ocr.*` | `rule-version/model-name/model-url/api-key` Java 回退为空，`image-mode=base64`、`max-tokens=2048`、`max-image-bytes=5242880`、`max-images-per-patient=20`、`timeout-ms=30000`。按 profile 提供规则、模型和凭据 `<MODEL_API_KEY>`。 | [OCR 编排](../src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultEnhanceService.java)、[模型客户端](../src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/impl/MultimodalModelClientImpl.java) |
| `hospital.ai.split.*` | AI 拆分、规则升级的 Java 开关默认开启。预热 Bean 要求显式 `warmup-enabled=true`，方法另检查拆分与升级开关。`warmup-cron` 缺省每 10 分钟，`warmup-batch-size` Java 为 50，东华 YAML 为 20。 | [AI 配置模型](../src/main/java/com/hjk/init/hems/hemsinterface/config/HospitalAiSplitProperties.java)、[预热任务](../src/main/java/com/hjk/init/hems/hemsinterface/task/donghua/AiSplitWarmupTask.java)、[东华 profile](../src/main/resources/application-donghua.yml) |
| `hospital.thirdIdColumn`、`hospital.questionnaire.strategy` | 通用体检数据查询第三方标识列的 Java 缺省为 `hisPatientId`，`ocdtest`、`prod`、`syrmprod` 显式取 `archivesCode`。问卷查询策略按 Bean 名选择，Java 回退为 `defaultQuestionnaireQueryStrategy`。 | [体检数据导入](../src/main/java/com/hjk/init/hems/hemsinterface/service/common/PatientExamResultDataEntry.java)、[问卷重拉](../src/main/java/com/hjk/init/hems/hemsinterface/task/common/UpdateQuestionnaireTask.java) |
| `hospital.api.*`、`hospital.smb.*`、`hospital.ftp.*` | 其他站点分别配置业务 API、文件地址、Web Service、质控主检地址或共享文件凭据。有站点专属回退值，地址与账号均用 `<SITE_URL>`、`<SHARE_USER>` 等占位。东华 `receive-temp-dir` 存接收报文，`receive-temp-retain-days` 缺省 7。`hospital.api.ignore-ssl-verify` 在东华缺省 `false`，调鼎两个 profile 显式 `true`。 | [东华配置](../src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/donghua/DonghuaApiProperties.java)、[文件存储](../src/main/java/com/hjk/init/hems/hemsinterface/service/donghua/DonghuaReceivePayloadFileStore.java)、[天方达配置](../src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/tianfangda/TianfangdaApiProperties.java)、[卫宁配置](../src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/weining/WeiningApiProperties.java)、[中科配置](../src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/zhongke/ZhongkeApiProperties.java) |
| `sync.pageNum`、`sync.pageSize`、`server.logging.config` | `dev`、`test` 等 YAML 中分页值为 1 / 20，基础 YAML 的 `server.logging.config` 指向 `classpath:logback-spring.xml`。在应用源码中未检出这三项的直接读取，实际绑定待验证。 | [开发 profile](../src/main/resources/application-dev.yml)、[基础配置](../src/main/resources/application.yml)、[日志 XML](../src/main/resources/logback-spring.xml) |

## 7. 核对覆盖是否生效

下面用端口、连接超时和池大小做验证。这些值都能在本地观察，示例不含凭据。`SPRING_APPLICATION_JSON` 中的 partner Map 保留 `mainExam`、`thirdParty` 的大小写。

```powershell
$env:SPRING_PROFILES_ACTIVE = 'shijitan-dev'
$env:SERVER_PORT = '18102'
$env:API_TEST_TOKENS_ENABLED = 'false'
$env:SPRING_APPLICATION_JSON = '{"spring":{"datasource":{"tr":{"max-active":12}}},"api-security":{"partners":{"thirdParty":{"outbound":{"connect-timeout-millis":7101}}}}}'
```

| 核对项 | 隔离绑定结果 | 本地复核位置 |
|---|---|---|
| Profile、HTTP 端口 | 分别加载两个世纪坛 YAML，active profile 与所选名称一致，端口均为 `18102`。 | 准备好 `tr` 后启动，看 `当前环境` 日志，用第 1 节命令查看监听端口。JAR 也可传入 `--spring.profiles.active=shijitan-dev --server.port=18102`。[启动类](../src/main/java/com/hjk/init/hems/hemsinterface/HemsInterfaceApplication.java) |
| 入站 Token | `API_TEST_TOKENS_ENABLED=false` 覆盖两份 YAML 的回退值。单独变更 `API_TOKEN_NEVER_EXPIRE` 也传入 `TokenProperties`。验证 dev 默认签发时长读到 `6000` 秒。 | 在签发服务创建时查看 `TokenProperties.isTestTokensEnabled()` 和 `getTokenService()` 内的时效字段。[属性模型](../src/main/java/com/hjk/init/hems/hemsinterface/config/token/TokenProperties.java)、[签发装配](../src/main/java/com/hjk/init/hems/hemsinterface/config/token/TokenAuthenticationConfiguration.java) |
| 出站超时 | 两个 profile 的 `partners[thirdParty].outbound` 和康平客户端实际注入的 `thirdPartyOutboundSettings` 均为 `7101` ms。 | 在 `KangpingClient` 构造器查看 `outbound.getConnectTimeoutMillis()`。[绑定入口](../src/main/java/com/hjk/init/hems/hemsinterface/config/ShijitanConfiguration.java)、[消费端](../src/main/java/com/hjk/init/hems/hemsinterface/client/shijitan/kangping/KangpingClient.java) |
| `tr` 连接池 | 使用示例的直接属性 `spring.datasource.tr.max-active=12`，两份 profile 的 `DruidDataSource.getMaxActive()` 都从 Bean 上读到 `12`。dev 无该覆盖时读到 `8`。 | 在 `TrDataSourceConfig.sqlSessionFactory` 查看 `trDatasource` 的 `getInitialSize()`、`getMinIdle()`、`getMaxActive()`、`getMaxWait()`。[数据源工厂](../src/main/java/com/hjk/init/hems/hemsinterface/config/TrDataSourceConfig.java) |
| SM4 方向密钥 | 用临时生成的测试值验证，`SHIJITAN_SM4_KEY` 传到非 dev 的主检两个方向。dev 四个方向均直接取方向配置。单独用 JSON 设置 `api-security.partners.thirdParty.inbound.crypto.key-hex` 时，两个 profile 的体软入站值均被覆盖，体软出站保持其配置值。 | 使用 `<32_HEX_CHAR_SM4_KEY>` 代表授权测试密钥，可用内存断言比较方向并只输出布尔结果。实际 partner 的收发再以双方联调验证。[配置模型](../src/main/java/com/hjk/init/hems/hemsinterface/config/integration/IntegrationSecurityProperties.java)、[信封往返测试](../src/test/java/com/hjk/init/hems/hemsinterface/service/crypto/MockEnvelopeTest.java) |

## 8. 部署侧待验证

1. [Dockerfile](../Dockerfile) 声明 Java 8、`EXPOSE 10004`、默认 `PROFILE=beijing301`。仓库没有对应 profile 文件。其 `sh -c` 启动命令使用 `spring.datasource.*`，本项目 `tr` 工厂读取 `spring.datasource.tr.*`。URL 参数中的字面分号会被 shell 解释为分隔符。容器实际启动参数、适用的 profile、数据库覆盖及端口映射均待验证。
2. 两份世纪坛 profile 和 Dockerfile 有环境专属配置值。现场使用的数据库、Redis、对端地址、凭据管理与日志留存范围待验证。仓库内的 H2 测试表仅供测试，现场 MySQL 表结构与两个 nonce 状态表的部署情况待验证。
3. 真实 partner 的 Token 端点、SM4 方向密钥、时钟与重放要求、康平自动拉取计划以及短信网关回调可达性均待验证。当前源码行为与测试预期的差异见[重点测试](FEATURES.md#7-重点测试定位)。
