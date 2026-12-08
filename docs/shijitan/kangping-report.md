# 世纪坛康平报告同步

康平入库复用现有 `tr` 表结构；本次经确认新增 `UnitDepartName`、`FirstExamCode`、`firstExamlTime`、`FinalExamCode`、`fianlExamTime` 五列，SQL 见 `kangping-patient-extra-columns-mysql.sql`。`GroupName` 已是现有列，`groupName` 对应它，无需重复新增。

手工接口不依赖定时开关。注意：当前 [`KangpingReportTask`](../../src/main/java/com/hjk/init/hems/hemsinterface/task/shijitan/KangpingReportTask.java) 的 `@Scheduled(fixedDelayString = "${shijitan.report-pull.delay-ms:600000}")` 处于注释状态；设置 `SHIJITAN_REPORT_PULL_ENABLED=true` 只会创建 task bean，不会启动周期拉取。`SHIJITAN_REPORT_PULL_DELAY_MS` 的 600000 毫秒（10 分钟）配置目前未被活动调度读取；自动拉取是否要恢复及其间隔待确认。

每轮查询当天及前 20 天，按天向康平查询 `state=0` 的体检号，再以 `patientCodes=[单个体检号]`、`pageNum=1`、`pageSize=1` 逐个请求明细。明细只能在返回一条且体检号一致时写入。时间范围手工调用支持 `yyyy-MM-dd` 和 `yyyy-MM-dd HH:mm:ss`。

入库映射：患者基础资料写入 `VocaPatient`；科室小结写入 `VocaPatientDepart`；收费项写入 `VocaPatientFeeItem`；检查结果、范围、单位、所见、小结、操作/检查医生信息写入 `VocaPatientExamItem`；结论与建议写入 `VocaPatientConclusion`。科室/收费项/检查项字典按现有第三方编码列匹配，不存在时创建对应字典项。

上线前在 `tr` 库执行 [科室附件建表脚本](kangping-department-attachments-mysql.sql)。每次同步按 `ID_PatientDepart` 删除该患者科室的旧附件，再将 `deptItemCheckUrls` 写入 `PatientDeptItemCheckUrl`。空数组、`null` 和字段缺失都会清空本次返回科室的附件。

其余子表沿用原有规则，同一自然键会执行更新避免重复；体软删除或更名后不再返回的旧行不会自动删除，以免误删人工维护的数据。无现有对应列的患者附加字段、组织任务外部编号、签名图片及检查项附件 URL 不会持久化。每份报告写入仍使用 `trTransactionManager` 单事务。

