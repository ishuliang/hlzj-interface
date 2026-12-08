-- =====================================================================================
-- 主检库 dictfeeitem（收费项字典）幂等增加「院区标识」列 HospitalCode
--
-- ★ 本脚本可重复执行：列已存在则跳过、不存在则新增，两种情况都不报错。
--
-- 背景：common 模块同步 vp（体检人）/ dfi（收费项）时需带上体软院区字段：
--         源（体软）  ：VocaPatient.District / DictFeeItem.District        varchar(100)
--         目标（主检）：vocapatient.HospitalCode / dictfeeitem.HospitalCode
--       vocapatient.HospitalCode 本来就有（varchar(64)，注释「院区标识」），
--       dictfeeitem.HospitalCode 在部分环境缺失，需要本脚本补齐。
--
-- ★ 为什么用 PREPARE 而不是 ADD COLUMN IF NOT EXISTS
--     · 目标库实测（OceanBase，报 MySQL 5.7.25）执行
--         ALTER TABLE ... ADD COLUMN IF NOT EXISTS ...
--       报语法错误（该写法只有 MariaDB 支持，MySQL 8.0 亦不支持）；
--     · 因此这里用 information_schema 判断 + PREPARE/EXECUTE，MySQL 5.7 / 8.0
--       与 OceanBase MySQL 模式通用，且天然幂等。
--
-- ★ 执行须知
--    1. 只加列、不动数据；NULL 允许、无默认值 → 对既有数据与既有功能无影响。
--    2. 加列后需重启 hems-interface：程序里 DictFeeItem 实体新增了 hospitalCode 字段，
--       tk.mybatis 通用 SQL 会带上 HospitalCode 列，列不存在时该表所有读写都会报
--       Unknown column 'HospitalCode' in 'field list'。
--    3. 目标列 varchar(64) 短于源列 varchar(100)：源值超 64 字符会被截断/报错。
--       实测体软实际值是院区编码（HL06137、HL05874，≤8 字符），无此风险。
--
-- 目标库：tr（MySQL / OceanBase MySQL 模式）
-- @author zlp
-- @since 2026-10-15
-- =====================================================================================


-- =====================================================================================
-- 【核心】幂等加列 —— 直接整段执行即可（存在则跳过，不存在则新增）
-- =====================================================================================
SET @ddl := (
    SELECT IF(COUNT(*) = 0,
              'ALTER TABLE dictfeeitem ADD COLUMN HospitalCode VARCHAR(64) NULL COMMENT ''院区标识''',
              'SELECT ''dictfeeitem.HospitalCode 已存在，跳过加列'' AS result')
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'dictfeeitem'
      AND column_name = 'HospitalCode'
);

PREPARE ocd_add_hospital_code FROM @ddl;
EXECUTE ocd_add_hospital_code;
DEALLOCATE PREPARE ocd_add_hospital_code;

-- 执行结果说明：
--   · 列不存在 → 执行 ALTER TABLE，新增 HospitalCode varchar(64) NULL COMMENT '院区标识'
--   · 列已存在 → 执行 SELECT，返回一行 result = 'dictfeeitem.HospitalCode 已存在，跳过加列'
-- 两种情况下 PREPARE/EXECUTE 都成功，不会报错。


-- =====================================================================================
-- 【可选】执行前查看现状（只读，可先跑这一步确认要不要执行上面的核心块）
-- =====================================================================================
SELECT COUNT(*) AS already_exists
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'dictfeeitem'
  AND column_name = 'HospitalCode';


-- =====================================================================================
-- 【可选】执行后核对（只读）
-- =====================================================================================
-- 1) 列定义
SELECT table_name, column_name, column_type, is_nullable, column_comment
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name IN ('dictfeeitem', 'vocapatient')
  AND column_name = 'HospitalCode';

-- 2) 收费项院区写入情况（同步跑过之后再看；未跑过同步时预期全为 NULL）
SELECT HospitalCode, COUNT(*) AS cnt
FROM dictfeeitem
GROUP BY HospitalCode
ORDER BY cnt DESC;

-- 3) 体检人院区写入情况（vocapatient.HospitalCode 本就有列，无需 DDL；同步后应有值）
SELECT HospitalCode, COUNT(*) AS cnt
FROM vocapatient
GROUP BY HospitalCode
ORDER BY cnt DESC;


-- =====================================================================================
-- 【备选写法】若你的客户端不支持 SET @var + PREPARE（极少见）
--   先执行上面的「执行前查看现状」：
--     · 返回 0 → 执行下面这条；
--     · 返回 >0 → 什么都不用做（已存在，重复加列会报 Duplicate column name）。
-- =====================================================================================
-- ALTER TABLE dictfeeitem ADD COLUMN HospitalCode VARCHAR(64) NULL COMMENT '院区标识';


-- =====================================================================================
-- 【回滚】确认需要时才执行
--   ⚠️ 回滚前必须先回退程序版本（实体去掉 hospitalCode 字段），否则通用 SQL 仍会引用该列。
-- =====================================================================================
-- ALTER TABLE dictfeeitem DROP COLUMN HospitalCode;
-- =====================================================================================
