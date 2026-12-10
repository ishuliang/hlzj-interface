# 配置与本地运行

本地联调选 `shijitan-dev`，另一个世纪坛 profile 是 `shijitan`。下文的「Java 缺省」指字段初值或条件表达式的回退值，「profile 值」指加载仓库 YAML 后、应用外部覆盖前的值。现场地址、账号、密码、Token 和密钥使用占位符。接口与调用方向见[功能索引](FEATURES.md)。

[本地启动](#1-从本地启动) · [数据库与对端地址](#3-世纪坛数据库与对端地址) · [Token](#4-token-签发入站要求与出站凭据) · [SM4 方向表](#5-sm4-gcm-的-partner-与方向) · [验证覆盖](#7-核对覆盖是否生效)

## 1. 从本地启动

1. 在仓库根目录用 `java -version`、`mvn -version` 检查 JDK 和 Maven。构建目标为 Java 8，父 POM 为 Spring Boot `2.1.0.RELEASE`，仓库使用本机 Maven，无 Wrapper。入口为 `HemsInterfaceApplication.main`。[pom.xml](../pom.xml)、[启动类](../src/main/java/com/hjk/init/hems/hemsinterface/HemsInterfaceApplication.java)
2. 准备授权的本地 MySQL `tr` 库、相应业务表以及本次联调需要的对端配置。`trSqlSessionFactory` 创建时立即取连接，数据库须在 HTTP 服务就绪前可达。世纪坛的驱动要求 `jdbc:p6spy:mysql:` URL。报告写入涉及的表和扩展列见[康平字段与 SQL 说明](shijitan/kangping-report.md)。
3. 在当前 PowerShell 会话选择 profile、覆盖基础设施并启动。示例中的地址与凭据由本地环境提供，真实值通过团队的 Secret 注入。只验证配置时，无需调用拉取、推送、短信等业务接口。

```powershell
$env:SPRING_PROFILES_ACTIVE = 'shijitan-dev'
$env:SERVER_PORT = '18102'
$env:SPRING_DATASOURCE_TR_URL = 'jdbc:p6spy:mysql://<DB_HOST>:<DB_PORT>/<DATABASE>'
$env:SPRING_DATASOURCE_TR_USERNAME = '<DB_USER>'
$env:SPRING_DATASOURCE_TR_PASSWORD = '<DB_PASSWORD>'
$env:SHIJITAN_PARTNER_URL = '<PARTNER_BASE_URL>'
mvn spring-boot:run
```

启动成功后，在日志的 `当前环境` 中核对 `shijitan-dev`，在另一个 PowerShell 终端用 `Get-NetTCPConnection -State Listen -LocalPort 18102` 核对本次覆盖的端口。关闭启动进程和临时终端即可结束会话级覆盖。Linux/macOS 在准备好相同连接参数后，可用 `SPRING_PROFILES_ACTIVE=shijitan-dev mvn spring-boot:run`。

| 操作 | 命令与产物 |
|---|---|
| 单测 | `mvn test`。聚焦示例 `mvn "-Dtest=TokenConfigurationTest,MockEnvelopeTest,KangpingReportPullTest" test`。[重点用例与夹具](features/tests.md) |
| 打包与运行 | `mvn clean package`，选择 profile 后运行 `java -jar target/hems-interface-0.0.1-SNAPSHOT.jar`。POM 的 `prepare-package` 默认复制 Java、选定的 resources 和 POM 到可执行 JAR 的 `BOOT-INF/classes/META-INF/dsh-source/`。`dsh.source.skip` 缺省 `false`，`mvn clean package "-Ddsh.source.skip=true"` 可关闭此次复制。`BOOT-INF/classes/git.properties` 由独立插件生成，`dsh.git.commit` 缺省 `HEAD`。[POM](../pom.xml) |
| GitLab MR 校验 | `node --test tests/check-commit-message.test.mjs` 验证提交格式脚本。MR 流水线另执行脚本校验实际提交范围。[CI 定义](../.gitlab-ci.yml)、[Node 测试](../tests/check-commit-message.test.mjs) |

## 2. 配置文件索引

容器使用同一可执行 JAR。先运行 `mvn clean package`，再在仓库根目录运行 `docker build -t hems-interface-slim .`。镜像默认使用 `PROFILE=shijitan-dev`，也接受 `SPRING_PROFILES_ACTIVE` 覆盖。数据库连接与凭据沿用第 1 节的环境变量，按所选 profile 的实际监听端口映射。[Dockerfile](../Dockerfile)

| 文件 | 选用条件与用途 |
|---|---|
| [application.yml](../src/main/resources/application.yml) | 基础配置，默认 `spring.profiles.active=shijitan-dev`，`server.port=10004`，`server.servlet.context-path=/`。 |
| [application-shijitan.yml](../src/main/resources/application-shijitan.yml) | `shijitan`。HTTP 8102，体软出站加密并动态换 Token。 |
| [application-shijitan-dev.yml](../src/main/resources/application-shijitan-dev.yml) | `shijitan-dev`。继承 HTTP 10004，体软出站明文且优先使用固定 Token。 |
| [spy.properties](../src/main/resources/spy.properties)、[logback-spring.xml](../src/main/resources/logback-spring.xml) | P6Spy 的 SQL 日志和 Logback 的输出、轮转及保留上限。两个世纪坛 profile 均写文件，细节见第 6 节。 |

数据库集成测试使用真实 MySQL 测试库，通过 `TR_TEST_DB_URL`、`TR_TEST_DB_USERNAME`、`TR_TEST_DB_PASSWORD` 注入连接。`KangpingReportWriterTest` 会在该库创建并写入报告测试表，必须使用专用隔离测试库，不要指向含业务数据的库。运行测试前在 PowerShell 设置这三个变量，URL 使用 `jdbc:p6spy:mysql:` 格式。

## 3. 世纪坛数据库与对端地址

`shijitan-dev` 还装配独立 SQL Server 数据源 `sqlServerDataSource`，使用 Druid 连接池和 P6Spy SQL 日志。缺省 URL 指向本机 `interface_agent_suizhou`，账号缺省为 `sa`，密码缺省为空。通过 `SQLSERVER_DATASOURCE_URL`、`SQLSERVER_DATASOURCE_USERNAME`、`SQLSERVER_DATASOURCE_PASSWORD` 设置本地连接凭据，覆盖 URL 时保留 `jdbc:p6spy:sqlserver:` 前缀。SQL 执行接口见 [SQL Server 功能页](features/sqlserver.md)。

| 配置 | `shijitan` | `shijitan-dev` | 用途与覆盖 |
|---|---|---|---|
| `server.port` | 8102 | 继承 10004 | `SERVER_PORT` 覆盖实际监听端口。 |
| `spring.datasource.tr.*` | Druid、MySQL、P6Spy | 同左 | `driver-class-name=com.p6spy.engine.spy.P6SpyDriver`、`db-type=mysql`。`url`、`username`、`password` 在 YAML 中有值，覆盖用第 1 节的 `SPRING_DATASOURCE_TR_*`。[TrDataSourceConfig](../src/main/java/com/hjk/init/hems/hemsinterface/config/TrDataSourceConfig.java) |
| `spring.datasource.tr.druid.*` | YAML 声明 initial-size/min-idle/max-active 为 10/10/50，max-wait 为 60000，connection-timeout/read-timeout 均为 30000 | 同左 | `@ConfigurationProperties("spring.datasource.tr")` 直接绑定 `DruidDataSource`。用 dev YAML 和项目依赖绑定该 Bean，连接前实测 `initialSize=0`、`minIdle=0`、`maxActive=8`、`maxWait=-1`。排查池容量看 Bean getter。现场池大小及连接超时待验证。 |
| `hospital.api.url` / `local-mock.base-url` | `hospital.api.url` 引用体软出站 base-url。主检出站引用 `local-mock.base-url`，体软出站另有独立地址 | `hospital.api.url` 同左。主检和体软出站地址均引用 `local-mock.base-url` | `SHIJITAN_PARTNER_URL` 设置 `local-mock.base-url`。康平客户端实际注入的 `thirdPartyOutboundSettings` 绑定 `api-security.partners.third-party.outbound`，见下文方向表。[装配](../src/main/java/com/hjk/init/hems/hemsinterface/config/ShijitanConfiguration.java)、[KangpingClient](../src/main/java/com/hjk/init/hems/hemsinterface/client/shijitan/kangping/KangpingClient.java) |

报告通过 `trSqlSessionFactory` 加载 `mapper/tr/shijitan/*.xml`，每份报告由 `trTransactionManager` 管理事务。[康平报告](features/shijitan.md)

## 4. Token 签发、入站要求与出站凭据

| 配置 | Java 缺省 / 两个世纪坛 profile | 作用及覆盖 |
|---|---|---|
| `api-token.enabled` | `false` / `${API_TOKEN_ENABLED:true}` | 注册签发、认证与方法权限组件。世纪坛安全链按 profile 生效。哪些接口要求权限见[入站权限表](features/token.md)。 |
| `api-token.inbound.mainExam.required` / `thirdParty.required` | Java 均 `true`。主检两份均 `false`。体软 `shijitan` 为 `${THIRD_PARTY_INBOUND_TOKEN_REQUIRED:true}`，dev 显式 `false` | 分别控制指定主检及第三方路由的入站 Bearer 要求。通用主检路由 `/weining/general/**` 在 Token 模块开启时要求 Bearer 与 `hl` 权限。Mock 信封生成有独立的方法权限。 |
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

`api-security.enabled` 的 Java 缺省为 `false`，两个世纪坛 profile 均启用。`api-security.environment` 隔离安全状态，Java 无默认，两个 profile 均取 `shijitan`，dev 可用 `SHIJITAN_SECURITY_ENVIRONMENT` 覆盖。下表是 `api-security.partners.<partner>.<方向>.crypto.enabled` 的 profile 值。**inbound** 从对方到本服务，**outbound** 从本服务到对方。[配置模型](../src/main/java/com/hjk/init/hems/hemsinterface/config/integration/IntegrationSecurityProperties.java)、[注册表校验](../src/main/java/com/hjk/init/hems/hemsinterface/config/integration/SecurityRegistry.java)、[信封格式与处理链](features/sm4-gcm.md)

| Partner / 方向 | `shijitan` | `shijitan-dev` | `crypto.key-hex` 的配置来源 |
|---|---|---|---|
| `mainExam.inbound` | 开，SM4 | 开，SM4 | 非 dev 引用 `local-mock.sm4-key`。dev 直接配置本方向的值。 |
| `mainExam.outbound` | 开，SM4 | 开，SM4 | 非 dev 引用 `local-mock.sm4-key`。dev 直接配置本方向的值。 |
| `thirdParty.inbound` | 开，SM4 | 开，SM4 | 两份均直接配置本方向的值。 |
| `thirdParty.outbound` | 开，SM4 | 关，明文 | 两份均直接配置本方向的值。 |

`SHIJITAN_SM4_KEY` 只设置 `local-mock.sm4-key`，因此当前只有非 dev 主检入站和出站方向引用它。启用加密的方向要求 `key-hex` 为 32 个十六进制字符（16 字节）。单独覆盖方向时使用第 7 节的 partner Map 写法。

| 配置 | Java 缺省 / 世纪坛配置 | 使用位置 |
|---|---|---|
| `api-security.partners.<partner>.operations` / `api-security.routes` | Java 分别为空列表。世纪坛登记主检的 `latestQuestionnaire/queryReportNo/queryPatientExamResult/queryUserInfo`、通用主检各接口独立的 `mainExam.*` operation 及体软的 `reportPreviewPatientId/queryReportNo/queryPatientExamResult/queryUserInfo`，操作名各带 `mainExam.` 或 `thirdParty.` 前缀。报告审核与推送登记出站操作 `thirdParty.generalReport`。两份 `routes: []` | 通过 Controller 的 `@IntegrationInbound` 绑定已登记的操作。[InboundBindings](../src/main/java/com/hjk/init/hems/hemsinterface/filter/integration/InboundBindings.java) |
| 各方向 `crypto.enabled`、`random-nonce`、`replay-protection-enabled`、`timestamp-validation-enabled` | Java 分别为 `false`、`false`、`true`、`true`。世纪坛 `enabled` 见上表，其余三项在已配置的方向均为 `true`、`false`、`false` | 分别控制是否用信封、是否生成随机 nonce、接收时是否查重及校验时间窗。[DirectionPolicy](../src/main/java/com/hjk/init/hems/hemsinterface/domain/integration/DirectionPolicy.java) |
| `api-security.crypto-defaults.allowed-clock-skew-seconds`、`replay-retention-seconds`、`max-plaintext-bytes` | Java 与两份 YAML 均为 300 秒、660 秒、10485760 字节（10 MiB） | 单方向 `crypto` 下同名字段可覆盖。保留时间至少为 `2 × 允许时钟偏差 + 60 秒`。[DirectionPolicy](../src/main/java/com/hjk/init/hems/hemsinterface/domain/integration/DirectionPolicy.java) |
| `api-security.data-source-bean` / `nonce-contexts` | Java 为 `trDatasource` / 空 Map。世纪坛使用随机 nonce | 计数器模式需要方向 `nonce-context-ref` 及 `local-instance-id`、`peer-instance-ids`、`state-namespace`。JDBC 使用 `integration_security_counter`、`integration_security_replay`，现场 DDL、实例编号分配待验证。[状态存储装配](../src/main/java/com/hjk/init/hems/hemsinterface/config/integration/IntegrationSecurityConfiguration.java)、[JDBC 实现](../src/main/java/com/hjk/init/hems/hemsinterface/repository/crypto/JdbcSecurityStateStore.java) |
| `api-security.partners.<partner>.outbound.connect-timeout-millis`、`read-timeout-millis`、`ignore-ssl-verify` | Java 为 5000 / 30000 ms / `false`。体软出站两份为 5000 / 60000 ms / `false` | dev 的显式覆盖名是 `KANGPING_API_CONNECT_TIMEOUT`、`KANGPING_API_READ_TIMEOUT`、`KANGPING_API_IGNORE_SSL_VERIFY`，康平业务请求与动态换 Token 共用该 HTTP 配置。[KangpingClient](../src/main/java/com/hjk/init/hems/hemsinterface/client/shijitan/kangping/KangpingClient.java) |
| `api-security.crypto-test-enabled` | 条件缺省关闭。两份 YAML 为 `${SHIJITAN_CRYPTO_TEST_ENABLED:false}` | 与总开关一起控制 `/api/crypto/test/*`。另一个 `/kangping/test/encryptMockEnvelope` 根据所选方向的策略生成信封，通过方法权限检查后，默认 `mainExam/request` 在两个 profile 中均得到 503。[调试 Controller](../src/main/java/com/hjk/init/hems/hemsinterface/controller/debug/CryptoTestController.java)、[Mock 信封服务](../src/main/java/com/hjk/init/hems/hemsinterface/service/shijitan/kangping/impl/MockCryptoServiceImpl.java) |

## 6. 短信、报告、日志与其他业务开关

| 配置 | 缺省 / 触发效果 | 核对位置 |
|---|---|---|
| `sms.account`、`password`、`userid`、`signature` | 四个 Java 字段均为空字符串，两份世纪坛 YAML 均有值。分别注入 `SMS_ACCOUNT`、`SMS_PASSWORD`、`SMS_USERID`、`SMS_SIGNATURE`。短信正文缺少末尾签名时使用配置签名。发送地址为 `SmsClient.SEND_URL` 常量，连接及连接池等待 5 秒，读取 10 秒。 | [SmsProperties](../src/main/java/com/hjk/init/hems/hemsinterface/config/sms/SmsProperties.java)、[短信服务](../src/main/java/com/hjk/init/hems/hemsinterface/service/shijitan/sms/SmsService.java)、[SmsClient](../src/main/java/com/hjk/init/hems/hemsinterface/client/shijitan/sms/SmsClient.java) |
| `shijitan.general.api-host` / `ignore-ssl-verify` | `KP_GENERAL_API_HOST` 默认空，`KP_GENERAL_IGNORE_SSL_VERIFY` 默认 `false` | 危急值和按号同步报告走独立地址。报告审核与推送复用康平客户端的出站地址、超时、Token 和 SM4 策略。[HTTP 客户端](../src/main/java/com/hjk/init/hems/hemsinterface/util/KpHttpRequestUtil.java) |
| `shijitan.general.file-host` / `smb-domain` / `smb-user-name` / `smb-pass-word` | 两份 YAML 由 `KP_GENERAL_FILE_HOST`、`KP_GENERAL_SMB_DOMAIN`、`KP_GENERAL_SMB_USER_NAME`、`KP_GENERAL_SMB_PASSWORD` 覆盖，均默认空 | 参考项目通过 SMB 复制非 HTTP 检查附件，并拼出访问地址。现场路径和文件服务待验证。 |
| `spring.redis.*` | 由 Spring Boot Redis 配置绑定 | `POST /weining/general/sync/report` 和同路径 GET 使用 Redis 锁 `weining:report:import:<体检号>`，有效期 600 秒。[锁实现](../src/main/java/com/hjk/init/hems/hemsinterface/util/KpRedisUtil.java) |
| `shijitan.report-pull.enabled` / `delay-ms` | 两份 YAML 为 `${SHIJITAN_REPORT_PULL_ENABLED:false}` / `${SHIJITAN_REPORT_PULL_DELAY_MS:600000}`。开启后按固定间隔（默认 10 分钟）自动拉取当天及前 20 天报告。 | [KangpingReportTask](../src/main/java/com/hjk/init/hems/hemsinterface/task/shijitan/KangpingReportTask.java)、[手工 Controller](../src/main/java/com/hjk/init/hems/hemsinterface/controller/kangping/KangpingSyncController.java) |
| `shijitan.user-dict-sync.enabled` / `cron` / `batch-size` | 两份 YAML 分别由 `SHIJITAN_USER_DICT_SYNC_ENABLED` / `SHIJITAN_USER_DICT_SYNC_CRON` / `SHIJITAN_USER_DICT_SYNC_BATCH_SIZE` 覆盖。调度缺省关闭，cron 缺省 `0 0 2 * * ?`，落库批次上限缺省 1000 个去重用户。每批独立事务，前序批次提交后，后续批次或接口失败不会回滚已提交批次。 | [KangpingUserDictTask](../src/main/java/com/hjk/init/hems/hemsinterface/task/shijitan/KangpingUserDictTask.java)、[同步服务](../src/main/java/com/hjk/init/hems/hemsinterface/service/shijitan/kangping/KangpingUserDictSyncService.java) |
| `logging.level.com.hjk.init.hems.hemsinterface.client.shijitan.sms.SmsClient` | 两份均为 `${SMS_CLIENT_LOG_LEVEL:DEBUG}`。所有 profile 输出控制台，除精确 `dev`、`test` 外还向 `./shundelogs` 写滚动文件。配置上限 15 天、单文件 2 GB、总量 5 GB。P6Spy 记录 SQL，集成过滤器与康平客户端代码还会记录明文，实际日志访问与保留待验证。 | [Logback](../src/main/resources/logback-spring.xml)、[P6Spy](../src/main/resources/spy.properties)、[IntegrationSecurityFilter](../src/main/java/com/hjk/init/hems/hemsinterface/filter/integration/IntegrationSecurityFilter.java)、[KangpingClient](../src/main/java/com/hjk/init/hems/hemsinterface/client/shijitan/kangping/KangpingClient.java) |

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
| SM4 方向密钥 | 用临时生成的测试值验证，`SHIJITAN_SM4_KEY` 传到非 dev 的主检两个方向。dev 的 `mainExam` 与 `thirdParty` 直接取方向配置。通用主检和主检查询共用 `mainExam` 入站策略。单独用 JSON 设置 `api-security.partners.thirdParty.inbound.crypto.key-hex` 时，两个 profile 的体软入站值均被覆盖，体软出站保持其配置值。 | 使用 `<32_HEX_CHAR_SM4_KEY>` 代表授权测试密钥，可用内存断言比较方向并只输出布尔结果。实际 partner 的收发再以双方联调验证。[配置模型](../src/main/java/com/hjk/init/hems/hemsinterface/config/integration/IntegrationSecurityProperties.java)、[信封往返测试](../src/test/java/com/hjk/init/hems/hemsinterface/service/crypto/MockEnvelopeTest.java) |

## 8. 部署侧待验证

## 9. 康平 Vue 联调台

页面源码位于 `kangping-postman/`。在项目根目录执行 `mvn -Pkangping-postman clean package` 会安装 Node、运行 `npm ci` 与 Vite 构建，并将离线静态资源打入 jar 的 `static/kangping-postman/`。不启用该 Maven profile 时，常规 Java 构建不包含联调页面。

`shijitan-dev` 的 `shijitan.kangping-postman.enabled` 默认关闭，可通过 `SHIJITAN_KANGPING_POSTMAN_ENABLED=true` 显式启用 `/kangping-postman/` 静态入口。配置类还限定 `shijitan-dev` profile。`shijitan` 及其他 profile 不注册此资源入口。首次构建需从 npm registry 获取前端依赖，后续使用锁文件复现。页面所有 API 使用当前配置的同源服务地址。

当前前端 SM4-GCM 实现尚未接入，页面会在加密/解密时失败关闭，不能用于业务联调。不要启用为可用联调客户端，直到通过 Java 向量互验的 GCM 实现及测试加入。

部署前核对实际 profile、数据库和康平地址、令牌服务、SM4 各方向密钥、短信网关回调及日志留存范围。仓库的 H2 基础表供测试使用，现场 MySQL 约束、nonce 状态表结构与初始化方式须由部署方确认。[康平数据表说明](shijitan/kangping-report.md)
