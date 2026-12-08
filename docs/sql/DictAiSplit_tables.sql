-- ============================================================================
-- 东华：收费项 AI 拆分 —— 建表脚本
--
-- 说明：
--   1) 现有表一律不加字段：DictFeeItem/DictExamItem 用 InterfaceCode2 存身份键、
--      InterfaceCode1 存首次来源编码、InterfaceCode3 存首次来源组合名；
--      VocaPatientFeeItem 用 FeeItemGroup 存报文原组合名
--   2) 本脚本只新增 2 张表：拆分映射表 + 提示词模板表
--
-- 执行前提：OceanBase(MySQL 模式) / MySQL 5.7+
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 1) 拆分映射表：一行 = 一个明细归属某个原子收费项（组合级字段冗余存储）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS DictAiFeeSplitItem (
  ID              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  ID_Depart       INT          NOT NULL COMMENT '科室ID',
  DetailKey       CHAR(32)     NOT NULL COMMENT '组合身份=MD5(排序去重后的明细规范化名)',
  RawFeeName      VARCHAR(512) NOT NULL COMMENT '报文原始组合收费项名',
  DetailCount     INT          NOT NULL COMMENT '该组合明细数（完整性校验用）',
  AtomName        VARCHAR(255) NOT NULL COMMENT '原子收费项名（拆分结果）',
  DetailName      VARCHAR(255) NOT NULL COMMENT '明细规范化名（去★/*）',
  DetailRawName   VARCHAR(255) NULL     COMMENT '报文原始明细名（含★/*）',
  SortNo          INT          NOT NULL DEFAULT 0 COMMENT '原子项顺序',
  IsPrimary       TINYINT      NOT NULL DEFAULT 1 COMMENT '1=主归属(图片/签名挂这条) 0=合管共享',
  Source          VARCHAR(8)   NOT NULL DEFAULT 'ai' COMMENT 'ai/rule/manual',
  PromptVersion   VARCHAR(32)  NULL     COMMENT '使用的提示词版本',
  Model           VARCHAR(64)  NULL     COMMENT '模型名',
  MultiAssignRate DECIMAL(5,4) NULL     COMMENT '多归属率=(总出现次数-明细数)/明细数',
  IsValid         TINYINT      NOT NULL DEFAULT 1 COMMENT '1有效 0待复核',
  LatencyMs       INT          NULL     COMMENT '首次解析耗时',
  HitCount        INT          NOT NULL DEFAULT 0 COMMENT '命中次数',
  CreateTime      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UpdateTime      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (ID),
  UNIQUE KEY uk_rule_detail_atom (ID_Depart, DetailKey, DetailName, AtomName),
  KEY idx_combo  (ID_Depart, DetailKey),
  KEY idx_detail (ID_Depart, DetailName)
) COMMENT='收费项AI拆分映射：一行=一个明细归属某个原子收费项；组合级字段冗余存储';

-- ---------------------------------------------------------------------------
-- 2) 提示词模板表 DictInterfaceAiPrompt：可改、可版本化，IsActive=1 为当前启用
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS DictInterfaceAiPrompt (
  ID           BIGINT       NOT NULL AUTO_INCREMENT,
  PromptKey    VARCHAR(64)  NOT NULL COMMENT '如 donghua-fee-split',
  Version      VARCHAR(32)  NOT NULL COMMENT '如 v1 / v2',
  SystemPrompt MEDIUMTEXT   NOT NULL COMMENT 'system 内容',
  UserTemplate MEDIUMTEXT   NOT NULL COMMENT 'user 模板，占位符 {departName} {rawFeeName} {detailsJson} {detailCount}',
  IsActive     TINYINT      NOT NULL DEFAULT 0 COMMENT '1=当前启用（同 PromptKey 仅一条为1）',
  Note         VARCHAR(512) NULL,
  CreateTime   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (ID),
  UNIQUE KEY uk_prompt_key_version (PromptKey, Version)
) COMMENT='AI 提示词模板（可改、可版本化）';

-- ---------------------------------------------------------------------------
-- 4) 字典表索引：新逻辑按「科室 + InterfaceCode2」查身份键，必须建索引
--    （若未建，每次导入都会全表扫描字典表）
-- ---------------------------------------------------------------------------
-- 收费项：WHERE ID_Depart = ? AND InterfaceCode2 = ?
CREATE INDEX idx_dict_feeitem_dept_code2 ON DictFeeItem (ID_Depart, InterfaceCode2);

-- 检查项：WHERE ID_Depart = ? AND InterfaceCode2 = ?
CREATE INDEX idx_dict_examitem_dept_code2 ON DictExamItem (ID_Depart, InterfaceCode2);

-- 历史拆分词典：WHERE ID_Depart = ? AND AtomName IN (...) AND Source='ai' AND IsValid=1
CREATE INDEX idx_ai_split_atom ON DictAiFeeSplitItem (ID_Depart, AtomName, Source);

-- rule→ai 升级任务：WHERE Source='rule' AND IsValid=1 AND ID > ? GROUP BY ID_Depart, DetailKey
CREATE INDEX idx_ai_split_rule ON DictAiFeeSplitItem (Source, IsValid, ID);

-- 提示词：WHERE PromptKey = ? AND IsActive = 1
CREATE INDEX idx_ai_prompt_active ON DictInterfaceAiPrompt (PromptKey, IsActive);

-- ---------------------------------------------------------------------------
-- 3) 默认提示词 v1（可直接 UPDATE 改内容，或插入 v2 后把 v2 置 IsActive=1）
-- ---------------------------------------------------------------------------
INSERT INTO DictInterfaceAiPrompt (PromptKey, Version, SystemPrompt, UserTemplate, IsActive, Note)
SELECT 'donghua-fee-split', 'v1',
'你是体检收费项目整理助手。任务：把「组合收费项」拆成若干原子收费项目，并把每个检查项明细分配到原子项目。只输出 JSON。\n\n规则：\n1) 只能使用用户给出的明细，不得新增、改名；\n2) 原子项目名**必须且只能**从用户给出的「分组」清单中选取，不得改名、不得合并、不得新增；每个分组都必须单独输出为一个 feeItems 元素，且至少分配 1 个明细；\n3) 必须保证每个明细至少出现一次，不得遗漏；\n4) 同一检查项医学上确实同时属于多个原子项目时，允许重复出现在多个 feeItems 下（合管项目：血糖同属「血糖」与「肾功」；血压同属「内科」与「一般检查」），原则是宁可多归属、不可遗漏；\n5) **不允许 unassigned**：每个明细都必须归入某个原子项目；确实拿不准的，归入最接近的一段，保证 unassigned 为空数组；\n6) 不要输出解释、不要 markdown 代码块。\n\n输出格式：\n{"feeItems":[{"name":"原子项目名","items":["明细1","明细2"]}],"unassigned":[]}',
'科室：{departName}\n组合名：{rawFeeName}\n明细（共 {detailCount} 项）：{detailsJson}',
1, '东华收费项拆分默认模板'
FROM DUAL WHERE NOT EXISTS (
  SELECT 1 FROM DictInterfaceAiPrompt WHERE PromptKey='donghua-fee-split' AND Version='v1'
);
