-- OceanBase / MySQL compatible OCR result enhancement trace table.
-- Execute this script on the tr database before enabling SysConfig.ocrEnhanceEnabled.

CREATE TABLE IF NOT EXISTS OcrExamResultRecord (
    ID_OcrExamResultRecord INT NOT NULL AUTO_INCREMENT,
    PatientCode VARCHAR(64) NULL,
    DeptCode VARCHAR(64) NULL,
    DeptName VARCHAR(128) NULL,
    FeeItemCode VARCHAR(64) NULL,
    FeeItemName VARCHAR(256) NULL,
    ExamItemCode VARCHAR(64) NULL,
    ExamItemName VARCHAR(256) NULL,
    ImageUrl VARCHAR(1024) NULL,
    ImageType VARCHAR(32) NULL,
    RuleVersion VARCHAR(64) NULL,
    CandidateRulesJson LONGTEXT NULL,
    MatchedRulesJson LONGTEXT NULL,
    ModelName VARCHAR(128) NULL,
    PromptHash VARCHAR(64) NULL,
    RequestContextJson LONGTEXT NULL,
    RawResponseJson LONGTEXT NULL,
    ParsedResultJson LONGTEXT NULL,
    BeforeExamItemJson LONGTEXT NULL,
    AfterExamItemJson LONGTEXT NULL,
    BeforeSummary LONGTEXT NULL,
    AfterSummary LONGTEXT NULL,
    Matched INT NULL,
    Confidence DECIMAL(10, 6) NULL,
    SummaryAction VARCHAR(32) NULL,
    ApplyStatus VARCHAR(64) NULL,
    ErrorCode VARCHAR(128) NULL,
    ErrorMessage VARCHAR(1024) NULL,
    ElapsedMs BIGINT NULL,
    CreateTime VARCHAR(32) NULL,
    PRIMARY KEY (ID_OcrExamResultRecord),
    KEY IX_OcrExamResultRecord_PatientCode (PatientCode),
    KEY IX_OcrExamResultRecord_CreateTime (CreateTime)
);

-- OCR capability switch. Default is disabled; enable per hospital database after production verification.
INSERT INTO sysconfig
(ConfigName, ConfigKey, ConfigValue, Note, CreateBy, GmtCreate, UpdateBy, GmtUpdate)
SELECT 'OCR增强开关', 'ocrEnhanceEnabled', '关',
       '开：开启OCR图片结果增强；关：关闭OCR图片结果增强',
       '1', '2026-06-11 00:00:00', NULL, NULL
WHERE NOT EXISTS (
    SELECT 1 FROM sysconfig WHERE ConfigKey = 'ocrEnhanceEnabled'
);
