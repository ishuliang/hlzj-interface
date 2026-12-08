ALTER TABLE `hlzj`.`vocapatient` 
MODIFY COLUMN `DepartMent` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '部门' AFTER `PatientConclusion`;

ALTER TABLE `hlzj`.`vocapatientexamitem` 
MODIFY COLUMN `DiagnosticResult` varchar(2048) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `AbnormalTypeCreateTime`;

ALTER TABLE `hlzj`.`vocapatientexamitempicture` 
MODIFY COLUMN `PictureUrl` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `PictureCode`;

ALTER TABLE `hlzj`.`vocapatientexamitempicture` 
MODIFY COLUMN `PictureCode` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `ID_Patient`;

ALTER TABLE `hlzj`.`vocapatientexamitempictureconvert` 
MODIFY COLUMN `PictureCode` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `ID_Patient`,
MODIFY COLUMN `PictureUrl` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `PictureCode`;

ALTER TABLE `hlzj`.`vocapatient` 
MODIFY COLUMN `OrgName` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `ID_Org`,
MODIFY COLUMN `TaskName` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `ID_Task`,
MODIFY COLUMN `GroupName` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `ID_Group`;

-- calendardatasyncrecord没有主检就执行
-- ALTER TABLE `hlzj`.`calendardatasyncrecord`
-- ADD PRIMARY KEY (`Id`);

-- ALTER TABLE `hlzj`.`calendardatasyncrecord`
-- MODIFY COLUMN `Id` int(11) NOT NULL AUTO_INCREMENT FIRST;

ALTER TABLE `hlzj`.`dictfeeitem` 
MODIFY COLUMN `FeeItemName` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `ID_FeeItem`,
MODIFY COLUMN `BriefCode` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `FeeItemName`;

ALTER TABLE `hlzj`.`dictexamitem` 
MODIFY COLUMN `ExamItemName` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `ID_ExamItem`,
MODIFY COLUMN `BriefCode` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `FormulaCon`;

ALTER TABLE `hlzj`.`dictdepart` 
MODIFY COLUMN `DepartName` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `ID_Depart`,
MODIFY COLUMN `BriefCode` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `Summary`;

ALTER TABLE `hlzj`.`vocapatient` 
MODIFY COLUMN `OrgName` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `ID_Org`;

ALTER TABLE `hlzj`.`vocapatientfeeitem` 
MODIFY COLUMN `Summary` varchar(4000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL AFTER `thirdFeeCode`;

