# 自动调度、启动动作与消息监听

[返回功能目录](../FEATURES.md)

以下时间取自活动的 Spring `@Scheduled`。`fixedDelay` 从上一次调用完成起计算。`07–20 时段` 包括 20 点这一小时内符合表达式的分钟。部署时区待验证。

| 条件 / 任务 | 触发方式、用途与依赖 | 源码 |
|---|---|---|
| `hospital.name=common` 且 `wj.enabled` 为 true（缺省 true） | `pullReport()` 同时挂有每分钟和每日 02:00 两条 cron，02:00 两条均匹配。中间的结论字典方法已注释。01:00 同步用户字典，01:30 同步职业健康词典（还检查 `occupational.enabled`），`0 0 0 */2 * ?` 按月内日期步长 2 在零点同步终检状态 6/8/9。依赖通用数据导入、字典服务与数据库。 | [ReportSyncTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/common/ReportSyncTask.java) |
| 同一 `common` 条件 | 每日 06:00 至 22:00 每两小时重拉问卷。结论严重等级同步读取 `common.sync.conclusion-severe-level.cron`，缺省每小时整点。依赖患者查询、问卷及结论服务。 | [UpdateQuestionnaireTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/common/UpdateQuestionnaireTask.java)、[ConclusionSevereLevelSyncTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/common/ConclusionSevereLevelSyncTask.java) |
| 东华 | 06:00、12:00 同步第三方结论，02:30 清理接收临时文件，12:00、20:00 更新患者状态，12:30、20:30 同步打回状态。 | [SyncDataTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/donghua/SyncDataTask.java) |
| 东华 AI 缓存预热 | 独立条件 `hospital.ai.split.warmup-enabled=true`。缺省每 10 分钟扫描一批数据，方法还检查 `enabled` 和 `upgrade-rule-enabled`。依赖拆分服务、字典与缓存。 | [AiSplitWarmupTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/donghua/AiSplitWarmupTask.java) |
| 天方达 | 每小时同步结论，02:00 同步用户，07–20 时段每 30 分钟更新患者状态、每 20 分钟同步打回。报告间隔 2 分钟。每 30 分钟补偿质控待办，01:10 还清理历史质控数据。 | [SyncDataTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/tianfangda/SyncDataTask.java)、[QcDataSyncTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/tianfangda/QcDataSyncTask.java) |
| 调鼎 | 03:00 同步问卷。07–20 时段每 30 分钟更新患者状态，每个小时第 0、35 分同步打回。报告间隔 5 分钟。 | [SyncDataTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/tiaoding/SyncDataTask.java) |
| 卫宁 | 02:00 同步用户。07–20 时段每 30 分钟更新患者状态、每 15 分钟同步打回。报告间隔 2 分钟。 | [SyncDataTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/weining/SyncDataTask.java) |
| 珍琅 | 02:00 同步用户。07–20 时段每 30 分钟更新患者状态、每 20 分钟同步打回、每 15 分钟同步分配医生。报告间隔 2 分钟。 | [SyncDataTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/zhenlang/SyncDataTask.java) |
| 中科 | 07–20 时段每 30 分钟更新患者状态、每 20 分钟同步打回。报告间隔 2 分钟。用户字典的调度注解已注释。 | [SyncDataTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/zhongke/SyncDataTask.java) |
| `hospital.name=tianrui` | 23:00 同步人员，04:00 同步科室，05:00 同步结论。报告与问卷共用一个 60 秒间隔的任务，分配信息另有 60 秒间隔任务。每小时同步报告状态，07–18 时段每 15 分钟同步打回。依赖天瑞体检、字典和问卷服务。 | [DataTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/tianrui/DataTask.java) |
| 世纪坛康平 | 周期注解已注释。两个 profile 的报告拉取由[世纪坛手工拉取接口](shijitan.md)触发，任务 Bean 的注册另受 `shijitan.report-pull.enabled` 控制。 | [KangpingReportTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/shijitan/KangpingReportTask.java) |

东华、天方达、调鼎、卫宁、珍琅、中科的 `SyncDataTask` 均要求 `hospital.name` 匹配且 `hospital.taskenable=1`。这六站另在每日 01:10 清理数据库接口日志。天方达质控待办使用同一组条件。各任务委托对应站点的体检、报告或字典服务，使用院方接口及该站点 Mapper。

| 启动 / 后台入口 | 触发方式、用途与依赖 | 源码 |
|---|---|---|
| 历史报告初始化 | `hospital.name` 匹配且 `hospital.CalendarTask=1` 时，`@PostConstruct` 向 `syncCalendarExamDataTaskThreadPool` 提交 `pullHistoryReport()`。中科还检查 `hospital.CalendarUpdateTask=1`，满足后增加历史科室数据更新。 | [通用](../../src/main/java/com/hjk/init/hems/hemsinterface/task/common/CalendarTask.java)、[东华](../../src/main/java/com/hjk/init/hems/hemsinterface/task/donghua/InitTask.java)、[天方达](../../src/main/java/com/hjk/init/hems/hemsinterface/task/tianfangda/InitTask.java)、[卫宁](../../src/main/java/com/hjk/init/hems/hemsinterface/task/weining/InitTask.java)、[珍琅](../../src/main/java/com/hjk/init/hems/hemsinterface/task/zhenlang/InitTask.java)、[中科](../../src/main/java/com/hjk/init/hems/hemsinterface/task/zhongke/InitTask.java) |
| 基础设施初始化 | 服务 Bean 的 `@PostConstruct` 初始化 Redis 配置键前缀、HTTP 工具的 TLS 设置。启用集成安全时，`afterSingletonsInstantiated()` 从 MVC 已注册处理器建立入站策略表。 | [SysConfigServiceImpl](../../src/main/java/com/hjk/init/hems/hemsinterface/service/impl/SysConfigServiceImpl.java)、[HttpRequestUtil](../../src/main/java/com/hjk/init/hems/hemsinterface/util/HttpRequestUtil.java)、[InboundBindings](../../src/main/java/com/hjk/init/hems/hemsinterface/filter/integration/InboundBindings.java) |
| 过期记录及空闲连接清理 | `api-security.enabled=true` 时创建的守护线程延迟 60 秒后按 60 秒间隔清理重放记录，依赖 `SecurityStateStore`。`HttpPoolClientUtil.HttpClientHelper` 首次初始化共享 HTTP 连接池后启动 30 秒定频的连接清理。 | [SecurityReplayJanitor](../../src/main/java/com/hjk/init/hems/hemsinterface/task/crypto/SecurityReplayJanitor.java)、[HttpPoolClientUtil](../../src/main/java/com/hjk/init/hems/hemsinterface/util/HttpPoolClientUtil.java) |

**消息监听**　当前应用源码与 XML 中未发现 `@RabbitListener`、`@KafkaListener`、`@JmsListener`、`@StreamListener` 或消息监听容器注册。短信送达回执走 HTTP。部署侧的外部消息转发或额外调度待验证。
