# 任务与启动动作

[返回功能目录](../FEATURES.md)

| 入口 | 触发条件 | 行为 |
|---|---|---|
| [KangpingReportTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/shijitan/KangpingReportTask.java) | `shijitan` 或 `shijitan-dev` 且 `shijitan.report-pull.enabled=true` | 创建任务 Bean。`pullReport()` 按固定间隔查询当天及前 20 天，缺省间隔 600000 毫秒。手工接口独立调用拉取服务。[入口与事务](shijitan.md) |
| [KangpingUserDictTask](../../src/main/java/com/hjk/init/hems/hemsinterface/task/shijitan/KangpingUserDictTask.java) | `shijitan` 或 `shijitan-dev` | 调度默认关闭。启用 `shijitan.user-dict-sync.enabled` 后，每日按 `shijitan.user-dict-sync.cron` 拉取体软全部用户页，每批最多写入 1000 个去重用户。手工 POST `/shijitan/test/userDict/sync` 不依赖此开关。[分页、批量写入与测试接口](shijitan.md) |
| [SecurityReplayJanitor](../../src/main/java/com/hjk/init/hems/hemsinterface/task/crypto/SecurityReplayJanitor.java) | `api-security.enabled=true` 创建 Bean 时启动守护线程 | 首次延迟 60 秒，随后每次完成后间隔 60 秒清理过期重放记录。关闭 Bean 时停止执行器。[配置与存储选择](../../src/main/java/com/hjk/init/hems/hemsinterface/config/integration/IntegrationSecurityConfiguration.java) |

保留源码没有 RabbitMQ、Kafka 或 JMS 消费监听器。短信状态由网关发起 HTTP 回调。[短信回执](shijitan.md)
