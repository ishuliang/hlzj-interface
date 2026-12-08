-- =============================================================
-- 天方达质控待推送中间表
-- 用途：定时任务从视图读取近20天「质控未完成」的分科数据，按 体检号+科室代码编号 存入本表；
--       科室分科数据 MD5 未变化则跳过，变化则先删旧数据再插入新数据，并推送主检系统。
-- 库：tr（主库，MySQL/OceanBase）
-- =============================================================
CREATE TABLE `tianfangdaQcData` (
  `IdTianfangdaQcData` int(11) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `PatientCode`       varchar(64)  NULL DEFAULT NULL COMMENT '体检号',
  `IdDepart`          varchar(64)  NULL DEFAULT NULL COMMENT '科室代码编号（视图[科室代码编号]，与推送报文 deptInfo.deptId 同值）',
  `DepartName`        varchar(200) NULL DEFAULT NULL COMMENT '科室名称',
  `QcStatus`          varchar(10)  NULL DEFAULT NULL COMMENT '质控状态：0未质控 1已质控',
  `DeptMd5`           varchar(64)  NULL DEFAULT NULL COMMENT '科室分科数据MD5（含v2:前缀）',
  `DeptInfoJson`      text         NULL COMMENT '分科数据JSON（DeptInfoRequest，推送主检系统用）',
  `PushState`         varchar(10)  NULL DEFAULT NULL COMMENT '最近推送状态：0失败 1成功',
  `OperateTime`       varchar(64)  NULL DEFAULT NULL COMMENT '操作时间',
  PRIMARY KEY (`IdTianfangdaQcData`) USING BTREE,
  INDEX `tianfangdaQcData_patient_dept_IDX`(`PatientCode`,`IdDepart`) USING BTREE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '天方达质控待推送中间表';
