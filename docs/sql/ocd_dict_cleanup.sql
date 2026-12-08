-- =====================================================================================
-- 职业健康（F08）ocd 字典表 —— 全表清空脚本（用于清理脏数据后重新同步）
--
-- ⚠️ 使用前必读
--   1. 本脚本会**整表清空**，不可通过事务回滚（TRUNCATE 是 DDL，会隐式提交）。
--      执行前请确认目标库无误（生产库务必先备份）。
--   2. 清空后，职业检页面在下次字典同步跑完之前会缺少危害因素/职业结论等字典数据。
--      恢复方式：打开 occupational.enabled=true 后等每天 01:30 的字典定时任务，
--      或人工触发一次 OccupationalDictionarySyncService#execute（全量快照，会把数据补回）。
--   3. 这 7 张表**没有任何外键约束**（已核实），TRUNCATE 不会被外键阻挡。
--   4. 同步按体软主键写入，重新同步后主键与清空前一致，因此下面第 4 节的逻辑引用
--      （患者业务表里存的 factor_id / conclusion_id）会随之恢复有效。
--
--   ⚠️ 不要清空的表（原因见第 5 节）：
--      sys_code_type、ocd_dict_factor_status_conclusion、ocd_dict_factor_status_symptom、
--      ocd_dict_symptom*、vocapatient* 等 —— 它们不属于本功能同步范围。
--
-- 目标库：tr（MySQL/OceanBase MySQL），实测环境 jdbc:mysql://10.20.4.98:2881/hlzj_test
--
-- @author zlp
-- @since 2026-09-22
-- =====================================================================================

-- -------------------------------------------------------------------------------------
-- 1. 清空前核对（只读，先跑这一段看看要清掉什么）
-- -------------------------------------------------------------------------------------
SELECT 'ocd_dict_factor_type'            AS table_name, COUNT(*) AS rows_now FROM ocd_dict_factor_type
UNION ALL SELECT 'ocd_dict_factor',                COUNT(*) FROM ocd_dict_factor
UNION ALL SELECT 'ocd_dict_factor_status',         COUNT(*) FROM ocd_dict_factor_status
UNION ALL SELECT 'ocd_dict_factor_status_fee_item',COUNT(*) FROM ocd_dict_factor_status_fee_item
UNION ALL SELECT 'ocd_dict_conclusion_type',       COUNT(*) FROM ocd_dict_conclusion_type
UNION ALL SELECT 'ocd_dict_disease_type',          COUNT(*) FROM ocd_dict_disease_type
UNION ALL SELECT 'ocd_dict_conclusion',            COUNT(*) FROM ocd_dict_conclusion;

-- -------------------------------------------------------------------------------------
-- 2. 主脚本：清空本功能同步的 7 张 ocd 字典表
--    （参考实测行数：5 / 158 / 718 / 2437 / 5 / 10 / 338）
--    顺序：先关系表，再主表（无外键，顺序仅便于阅读）
-- -------------------------------------------------------------------------------------
TRUNCATE TABLE ocd_dict_factor_status_fee_item;
TRUNCATE TABLE ocd_dict_factor_status;
TRUNCATE TABLE ocd_dict_factor;
TRUNCATE TABLE ocd_dict_factor_type;
TRUNCATE TABLE ocd_dict_conclusion;
TRUNCATE TABLE ocd_dict_conclusion_type;
TRUNCATE TABLE ocd_dict_disease_type;

-- 【如果想保留自增计数器、或必须可回滚】把上面的 TRUNCATE 换成 DELETE（二选一，勿混用）：
-- DELETE FROM ocd_dict_factor_status_fee_item;
-- DELETE FROM ocd_dict_factor_status;
-- DELETE FROM ocd_dict_factor;
-- DELETE FROM ocd_dict_factor_type;
-- DELETE FROM ocd_dict_conclusion;
-- DELETE FROM ocd_dict_conclusion_type;
-- DELETE FROM ocd_dict_disease_type;

-- -------------------------------------------------------------------------------------
-- 3. 【可选】连带清掉本功能自动新建的主检收费项
--    这些行是「按名称映射时主检不存在同名收费项」自动创建的，特征是 InterfaceCode1 有值
--    （= 体软收费项 ID_FeeItem）。注意：
--      · 必须先清第 2 节的 ocd_dict_factor_status_fee_item，否则关系表会指向被删的收费项；
--      · 这些收费项如果已被主检业务（报告/收费）引用，删除会影响历史单据，请先评估；
--      · 只删本功能建的（InterfaceCode1 有值），不要动主检原有收费项。
-- -------------------------------------------------------------------------------------
-- DELETE FROM DictFeeItem WHERE InterfaceCode1 IS NOT NULL AND InterfaceCode1 <> '';

-- 清理后核对（应为 0）：
-- SELECT COUNT(*) FROM DictFeeItem WHERE InterfaceCode1 IS NOT NULL AND InterfaceCode1 <> '';

-- -------------------------------------------------------------------------------------
-- 4. 【可选】强制体检人职业检数据重新同步
--    字典清空不影响患者数据；若同时想重灌电测听与职业资料，把 ThirdOcdMd5 置空即可
--    （同步逻辑：MD5 为空或变化时才重写；另外 MD5 未变但点位条数不一致也会自动重写）。
-- -------------------------------------------------------------------------------------
-- UPDATE VocaPatient SET ThirdOcdMd5 = NULL WHERE ThirdOcdMd5 IS NOT NULL;

-- -------------------------------------------------------------------------------------
-- 5. 明确【不要】清空的表
-- -------------------------------------------------------------------------------------
-- sys_code_type
--     通用编码字典，本功能只同步 parent_type_code in ('physical:types','position:status','radiateEvaluation')
--     以及 type_code='radiateEvaluation' 的父节点行
--     的体检类型/岗位状态共 24 个编码。该表被主检其它功能共用，且**目标侧可能还有本地的
--     扩展编码**（体软没有的），本功能只 upsert、从不删除 —— 一旦整表清空，这些本地扩展
--     编码不会随下次同步恢复，会永久丢失。
--     如确需清理，请只用限定范围的删除：
--     DELETE FROM sys_code_type WHERE parent_type_code IN ('physical:types','position:status','radiateEvaluation')
--        OR type_code = 'radiateEvaluation';
--
-- ocd_dict_factor_status_conclusion（实测 513 行）
--     体软源码中**不存在**该表，本功能不查询、不同步它，其数据是目标侧自己维护的。
--     它按 factor_status_id 关联 ocd_dict_factor_status：清空 factor_status 后重新同步会
--     写回相同主键，引用可恢复；但若同步的孤儿清理删掉了某条 factor_status，其引用会悬空。
--
-- ocd_dict_factor_status_symptom（75 行）、ocd_dict_symptom、ocd_dict_symptom_type、
-- ocd_common_words_template、dictconclusionocditem、reseorgocd
--     均不属于 F08 字典同步范围（症状目录、常用语模板、结论项关联、机构等）。
--
-- vocapatientocdconclusion、VocapatientOcdConclusionFactor、vocapatientocdfeeitem、
-- vocapatientocd、vocapatientextend 等
--     **患者业务数据**，属 hlzj 侧维护（进智能主检流程后由 hlzj 管理），interface 明确不写。
--     清理会丢业务数据，切勿执行。
-- =====================================================================================
