-- =====================================================================================
-- F08 体软职业健康数据对接 —— interface 侧目标库（tr，MySQL）结构兜底脚本
--
-- 适用：hospital.name = common 的 TongYong 部署
--
-- 【重要说明 —— 已在真实库核对（2026-09-22，hlzj_test）】
--   TongYong 目标库中以下结构**已由 hlzj 侧迁移脚本建好**，本脚本执行后不会产生任何变更：
--     · VocaPatient.ThirdOcdMd5            varchar(255)
--     · VocaPatient.IS_ReExamSign          varchar(10)
--     · VocaPatient 索引 idx_vocapatient_patient_third_code (patientThirdCode)
--     · VocaPatientElectricalAudiometry    表（主键 id_electrical_audiometry 自增）
--     · ElecAudioMetryExtend               表（主键 id_elecAudio_extend 自增，id_patient 唯一）
--   hlzj 是这些表结构的权威方；本脚本仅作为“结构尚未就绪的环境”的兜底，
--   列名/类型严格对齐 hlzj 真实结构，不得自行发明列（例如体软原始主键列、
--   VocaPatientElectricalAudiometry 的审计列在真实结构中都不存在）。
--
-- 执行建议：
--   1. 先执行本脚本（幂等，可重复执行）核对/兜底结构；
--   2. 再打开配置 occupational.enabled=true；
--   3. 若脚本执行后 5 张结构仍缺失，请先联系 hlzj 侧补齐迁移，不要由 interface 自行改库。
--
-- 关联功能：
--   F08-I01 职业健康基础字典同步 -> ocd_dict_* / sys_code_type（目标库已存在，无需建表）
--   F08-I02 定时业务数据同步     -> 本脚本涉及的全部结构
--   F08-I03 主检页手动同步       -> 复用 F08-I02 的落库结构
--
-- @author zlp
-- @since 2026-09-22
-- =====================================================================================

-- -------------------------------------------------------------------------------------
-- 0. 幂等辅助过程
-- -------------------------------------------------------------------------------------
DROP PROCEDURE IF EXISTS sp_ocd_add_column;
DROP PROCEDURE IF EXISTS sp_ocd_add_index;

DELIMITER $$
CREATE PROCEDURE sp_ocd_add_column(IN p_table VARCHAR(64), IN p_column VARCHAR(64), IN p_definition VARCHAR(500))
BEGIN
    IF NOT EXISTS(SELECT 1
                  FROM information_schema.COLUMNS
                  WHERE TABLE_SCHEMA = DATABASE()
                    AND TABLE_NAME = p_table
                    AND COLUMN_NAME = p_column) THEN
        SET @ddl = CONCAT('ALTER TABLE `', p_table, '` ADD COLUMN `', p_column, '` ', p_definition);
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$

CREATE PROCEDURE sp_ocd_add_index(IN p_table VARCHAR(64), IN p_index VARCHAR(64), IN p_definition VARCHAR(500))
BEGIN
    IF NOT EXISTS(SELECT 1
                  FROM information_schema.STATISTICS
                  WHERE TABLE_SCHEMA = DATABASE()
                    AND TABLE_NAME = p_table
                    AND INDEX_NAME = p_index) THEN
        SET @ddl = CONCAT('ALTER TABLE `', p_table, '` ADD ', p_definition);
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

-- -------------------------------------------------------------------------------------
-- 1. VocaPatient：职业资料版本号 + 复查标识 + 体检号查询索引
--    ThirdOcdMd5    职业资料与电测听的独立 MD5，不复用 ThirdReportMd5，避免职业字段变化触发分科重建
--    IS_ReExamSign  由体软 VocaPatientExtend.ReExamIdPatient 派生（非空且非 0 -> 1，否则 0）
--    类型严格对齐 hlzj 真实结构：varchar(255) / varchar(10)
-- -------------------------------------------------------------------------------------
CALL sp_ocd_add_column('VocaPatient', 'ThirdOcdMd5',
    "varchar(255) NULL COMMENT '职业资料+电测听 MD5 摘要'");
CALL sp_ocd_add_column('VocaPatient', 'IS_ReExamSign',
    "varchar(10) NULL COMMENT '是否复查 0首次 1复查，由体软 ReExamIdPatient 派生'");
CALL sp_ocd_add_index('VocaPatient', 'idx_vocapatient_patient_third_code',
    'INDEX `idx_vocapatient_patient_third_code` (`patientThirdCode`)');

-- -------------------------------------------------------------------------------------
-- 2. VocaPatientExtend：无需新增列
--    入站同步只写目标库已存在的列：PhysicalTypes、PhysicalTypeName、PositionStatus、
--    OcdFactorId、OcdFactorName、OcdFactorType、ReExamIdPatient。
--    Radiate* / OcdConclusion / OcdReportConclusion 属于 hlzj 侧回写（F08-I04/I05）使用的列，
--    由 hlzj 维护，interface 不创建、不修改。
-- -------------------------------------------------------------------------------------

-- -------------------------------------------------------------------------------------
-- 3. 电测听原始点位（结构与 hlzj 真实表一致：无审计列、无体软原始主键列）
--    幂等键：id_patient + ear + conduct_type + freq（同步时先删该患者旧点位再全量写入）
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `VocaPatientElectricalAudiometry`
(
    `id_patient`                 int(11)     NOT NULL COMMENT '本地人员ID',
    `id_electrical_audiometry`   int(11)     NOT NULL AUTO_INCREMENT COMMENT '主键',
    `ear`                        int(11)              DEFAULT NULL COMMENT '1左耳 0右耳',
    `conduct_type`               int(11)              DEFAULT NULL COMMENT '1骨导 0气导',
    `freq`                       varchar(255)         DEFAULT NULL COMMENT '频率，常见 500/1000/2000/3000/4000/6000',
    `volume`                     varchar(255)         DEFAULT NULL COMMENT '听阈/音量原始值',
    `fix`                        varchar(255)         DEFAULT NULL COMMENT '修正值',
    `is_shield`                  int(11)              DEFAULT NULL COMMENT '是否掩蔽',
    `is_resp`                    int(11)              DEFAULT NULL COMMENT '是否无反应',
    PRIMARY KEY (`id_electrical_audiometry`),
    KEY `idx_electrical_audiometry_patient` (`id_patient`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='电测听原始点位（职业健康）';

-- -------------------------------------------------------------------------------------
-- 4. 电测听汇总（结构与 hlzj 真实表一致；id_patient 唯一，供 ON DUPLICATE KEY UPDATE 使用）
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `ElecAudioMetryExtend`
(
    `id_patient`        int(11)      NOT NULL COMMENT '本地人员ID',
    `id_elecAudio_extend` int(11)    NOT NULL AUTO_INCREMENT COMMENT '主键',
    `left_avg_bone`     varchar(255)          DEFAULT NULL COMMENT '左耳平均骨导',
    `right_avg_bone`    varchar(255)          DEFAULT NULL COMMENT '右耳平均骨导',
    `left_weight_bone`  varchar(255)          DEFAULT NULL COMMENT '左耳加权骨导',
    `right_weight_bone` varchar(255)          DEFAULT NULL COMMENT '右耳加权骨导',
    `both_avg_bone`     varchar(255)          DEFAULT NULL COMMENT '双耳平均骨导',
    `both_high_bone`    varchar(255)          DEFAULT NULL COMMENT '双耳高频骨导',
    `left_avg_cond`     varchar(255)          DEFAULT NULL COMMENT '左耳平均气导',
    `right_avg_cond`    varchar(255)          DEFAULT NULL COMMENT '右耳平均气导',
    `left_weight_cond`  varchar(255)          DEFAULT NULL COMMENT '左耳加权气导',
    `right_weight_cond` varchar(255)          DEFAULT NULL COMMENT '右耳加权气导',
    `both_avg_cond`     varchar(255)          DEFAULT NULL COMMENT '双耳平均气导',
    `both_high_cond`    varchar(255)          DEFAULT NULL COMMENT '双耳高频气导',
    `leftCondMtmv`      varchar(500)          DEFAULT NULL COMMENT '左耳气导诊断分级',
    `rightCondMtmv`     varchar(500)          DEFAULT NULL COMMENT '右耳气导诊断分级',
    `leftBoneMtmv`      varchar(500)          DEFAULT NULL COMMENT '左耳骨导诊断分级',
    `rightBoneMtmv`     varchar(500)          DEFAULT NULL COMMENT '右耳骨导诊断分级',
    PRIMARY KEY (`id_elecAudio_extend`),
    UNIQUE KEY `uk_elec_audio_extend_patient` (`id_patient`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='电测听汇总（职业健康）';

-- -------------------------------------------------------------------------------------
-- 5. 可选：目标列宽小于体软源值的列（需 hlzj 侧确认后再执行，默认不执行）
--    实测（2026-09-22，hlzj_test ↔ hems-sudaer）：只有一处
--      · ocd_dict_conclusion.briefcode  目标 varchar(100)，体软存在 252 字符的数据
--        （conclusion_id=356，体软测试库里一条 briefcode 重复拼接的脏数据）
--    该行无法写入目标库，同步会记录 ERROR 日志并跳过该行，不影响其它行（不会静默丢弃）。
--    如需无损同步该行，请由 hlzj 侧确认后加宽列。其余字典表列宽均足够。
-- -------------------------------------------------------------------------------------
DROP PROCEDURE IF EXISTS sp_ocd_modify_column;
DELIMITER $$
CREATE PROCEDURE sp_ocd_modify_column(IN p_table VARCHAR(64), IN p_column VARCHAR(64), IN p_definition VARCHAR(500))
BEGIN
    SET @ddl = CONCAT('ALTER TABLE `', p_table, '` MODIFY COLUMN `', p_column, '` ', p_definition);
    PREPARE stmt FROM @ddl;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
END$$
DELIMITER ;

-- 按需手动执行（默认注释掉；属 hlzj 拥有的表结构变更，必须先取得 hlzj 同意）：
-- CALL sp_ocd_modify_column('ocd_dict_conclusion', 'briefcode', "varchar(255) NULL COMMENT '检索简码'");

-- -------------------------------------------------------------------------------------
-- 6. 清理辅助过程
-- -------------------------------------------------------------------------------------
DROP PROCEDURE IF EXISTS sp_ocd_add_column;
DROP PROCEDURE IF EXISTS sp_ocd_add_index;
DROP PROCEDURE IF EXISTS sp_ocd_modify_column;
