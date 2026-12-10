# 世纪坛康平报告同步

康平入库复用现有 `tr` 表结构；本次经确认新增 `UnitDepartName`、`FirstExamCode`、`firstExamlTime`、`FinalExamCode`、`fianlExamTime` 五列，SQL 见 `kangping-patient-extra-columns-mysql.sql`。`GroupName` 已是现有列，`groupName` 对应它，无需重复新增。

手工接口不依赖定时开关。注意：当前 [`KangpingReportTask`](../../src/main/java/com/hjk/init/hems/hemsinterface/task/shijitan/KangpingReportTask.java) 的 `@Scheduled(fixedDelayString = "${shijitan.report-pull.delay-ms:600000}")` 处于注释状态；设置 `SHIJITAN_REPORT_PULL_ENABLED=true` 只会创建 task bean，不会启动周期拉取。`SHIJITAN_REPORT_PULL_DELAY_MS` 的 600000 毫秒（10 分钟）配置目前未被活动调度读取；自动拉取是否要恢复及其间隔待确认。

任务入口每轮查询当天及前 20 天，按天向康平查询 `state=0` 的体检号，并以 `state=0` 获取对应明细。时间范围手工调用支持 `yyyy-MM-dd` 和 `yyyy-MM-dd HH:mm:ss`，JSON 整数 `state` 直接以业务值传给体检号查询接口，支持 `1` 分科审核完、`2` 初检完、`3` 终审完、`5` 分检中。缺失或为 `null` 时默认 `1`，其他值会被拒绝。查询到体检号后，明细请求仍使用 `state=0`。入库时患者表 `IS_State` 按业务状态映射：`1→5`、`2→6`、`3→8`、`5→3`。手工按号拉取和定时任务未指定业务状态时沿用 `IS_State=5`。明细只能在返回一条且体检号一致时写入。

写入前按 `deptInfos` 的 JSON 计算 MD5 并与患者表 `ThirdReportMd5` 比较。MD5 一致时跳过整份报告；旧 MD5 为空时只补记摘要并跳过本轮。按中科导入规则，`canPushReport=1` 或 `isRunning=1`、以及本地 `IS_State>=6` 均跳过；本地状态为 `5` 且摘要变化，或状态小于 `5` 且已有摘要时，在单份报告事务中删除患者及其分科、收费项、检查项、检查项签名、结论和科室附件，再重新写入。新建患者时同时保存 `ThirdReportMd5`。相关列已由通用康平患者模型使用。

入库映射：患者基础资料写入 `VocaPatient`；科室小结写入 `VocaPatientDepart`；收费项写入 `VocaPatientFeeItem`；检查结果、范围、单位、所见、小结、操作/检查医生信息写入 `VocaPatientExamItem`；结论与建议写入 `VocaPatientConclusion`。科室/收费项/检查项字典按现有第三方编码列匹配，不存在时创建对应字典项。

患者主表按体检号匹配 `patientThirdCode`。体检号必填，姓名等同步资料允许为空。字段缺失、JSON `null`、空字符串和纯空白字符串均写为 SQL `NULL`，再次同步时会清空相应旧值。`FinalExamTime` 优先使用 `finalExamTime`，为空时取兼容字段 `fianlExamTime`。接收空值的列需要允许 `NULL`，现场基础表约束待验证。

科室小结、收费项、检查项、结论以及附件的可选字段沿用患者主表的空值规则。新建字典时，空名称和简码写为 `NULL`。科室、收费项、检查项各自至少需要一个可用的外部编码。检查项优先用 `examItemId`，缺失时用 `rptItemCode` 查找并保存。结论按患者、结论名和建议匹配，类型为空时写 `2`。

上线前在 `tr` 库执行 [科室附件建表脚本](kangping-department-attachments-mysql.sql)。MD5 相同或本轮被状态规则跳过时不会触碰附件。进入写入或重建后，按 `ID_PatientDepart` 查询现有附件，并按附件主键升序逐项更新本次收到的记录，不足的部分追加新记录。普通 upsert 中请求列表为空、`null` 或字段缺失时保留既有附件；MD5 变化触发全量重建时，旧附件随患者科室数据一并删除。请求中有附件时，文件链接必填。空链接会触发校验并回滚整份报告。

MD5 未变化时整份报告跳过，同一患者的非 `deptInfos` 字段变化不会单独触发更新。进入普通写入时，其余子表沿用原有规则，同一自然键会执行更新避免重复；体软删除或更名后不再返回的旧行不会自动删除。MD5 变化并符合状态重导条件时，患者及报告子记录删除后重建。无现有对应列的患者附加字段、组织任务外部编号、签名图片及检查项附件 URL 不会持久化。每份报告写入仍使用 `trTransactionManager` 单事务。
