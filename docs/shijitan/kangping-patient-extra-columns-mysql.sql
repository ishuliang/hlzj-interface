-- 世纪坛康平患者扩展字段；执行前确认当前库没有同名列。
-- GroupName 已存在于 vocapatient，groupName 是同一列（MySQL 列名不区分大小写），不要重复添加。
ALTER TABLE vocapatient
    ADD COLUMN UnitDepartName VARCHAR(200) NULL COMMENT '单位部门名称',
    ADD COLUMN FirstExamCode VARCHAR(100) NULL COMMENT '初检医生编码',
    ADD COLUMN firstExamlTime VARCHAR(40) NULL COMMENT '初检时间（沿用三方字段名）',
    ADD COLUMN FinalExamCode VARCHAR(100) NULL COMMENT '终检医生编码',
    ADD COLUMN fianlExamTime VARCHAR(40) NULL COMMENT '终检时间（沿用三方拼写）';