-- 天方达问卷答案值域映射表
-- 作用：视图 V_HL_AI_DJLSH_MXJG 的 [问卷] 列是 JSON，key 由 dict_questionnaire_mapping 翻成中文题目名，
--       value 是天方达的字典编码（如 XIYAN=2 表示“不吸烟”），本表负责把编码翻成中文答案。
-- 解析位置：ExamDataServiceImpl.parseQuestionnaire -> translateQuestionnaireValue
-- 取值规则：①按 json_key + value_code 精确匹配；②匹配不到时用 value_code='%' 的兜底行；③都没有则原样保留并打 warn 日志。
-- 多选字段（GRJBS/JBJZS/SHANSHI 等以 & 拼接）会先拆分，再逐个值翻译。
-- 说明：未列出的字段（TJCS 体检次数、XYL/XYNL/JYNL/BJPL 等数值字段、SHENG/SHI/QU 等文本字段、SHANSHI/GMS/SHS 等自由文本）不做翻译，原样落库。
-- 部署顺序：先执行本 SQL 再发布 jar。若表未建，代码会打 error 日志并退化为“答案保留天方达原始编码”，不会阻断体检数据同步。
CREATE TABLE `dict_questionnaire_value_mapping` (
    `id` INT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    `json_key` VARCHAR(50) NOT NULL COMMENT 'JSON字段键名，对应 dict_questionnaire_mapping.json_key',
    `value_code` VARCHAR(20) NOT NULL COMMENT '原始值编码；% 表示兜底（未命中精确编码时使用）',
    `value_text` VARCHAR(100) NOT NULL COMMENT '翻译后的中文答案',
    `is_state` TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    UNIQUE KEY `uk_json_key_value_code` (`json_key`, `value_code`)
) COMMENT='天方达问卷值域映射表';

-- 值域数据（口径来自体检系统字段说明，2026-10-27 确认；SM 睡眠 / XIYAN 吸烟 / HYZK 婚姻状况 按同日第二次确认口径修正）
INSERT INTO `dict_questionnaire_value_mapping` (`json_key`, `value_code`, `value_text`) VALUES
-- 性别（当前 dict_questionnaire_mapping 中 XB 为 is_skip=1，不落问卷；此处置好备用）
('XB', '0', '女'),
('XB', '1', '男'),
('XB', '%', '其他'),
-- 国籍
('GJ', '1', '中国'),
-- 民族
('MZ', '0', '少数民族'),
('MZ', '1', '汉族'),
('MZ', '2', '其他'),
-- 运动
('YD', '0', '经常运动'),
('YD', '1', '有时运动'),
('YD', '2', '不运动'),
-- 婚姻状况
('HYZK', '0', '未婚'),
('HYZK', '1', '已婚'),
-- 文化程度
('WHCD', '1', '博士及以上'),
('WHCD', '2', '硕士'),
('WHCD', '3', '大专或大学'),
('WHCD', '4', '高中/中专/技校'),
('WHCD', '5', '初中及以下'),
-- 职业
('ZY', '1', '公务员'),
('ZY', '2', '教师'),
('ZY', '3', '律师'),
('ZY', '4', '医务人员'),
('ZY', '5', '科研人员'),
('ZY', '6', '行政人员'),
('ZY', '7', '销售人员'),
('ZY', '8', '工人'),
('ZY', '9', '农民'),
('ZY', '10', '学生'),
('ZY', '11', '军人'),
('ZY', '12', '企事业人员'),
('ZY', '13', '私企人员'),
('ZY', '14', '自由职业者'),
('ZY', '15', '离退休人员'),
('ZY', '16', '无业人员'),
('ZY', '17', '其他'),
-- 心理状况
('XLZK', '0', '大'),
('XLZK', '1', '中'),
('XLZK', '2', '小'),
-- 睡眠
('SM', '0', '非常好'),
('SM', '1', '尚好'),
('SM', '2', '不好'),
('SM', '3', '非常差'),
-- 吸烟
('XIYAN', '0', '吸烟'),
('XIYAN', '1', '戒烟'),
('XIYAN', '2', '不吸烟'),
-- 被动吸烟
('BDXY', '0', '否'),
('BDXY', '1', '是'),
-- 饮酒（1饮酒 / 0不饮酒）
('YINJIU', '0', '不饮酒'),
('YINJIU', '1', '饮酒'),
-- 是否喝白酒 / 啤酒 / 红酒 / 其他酒
('BAIJIU', '0', '否'),
('BAIJIU', '1', '是'),
('PIJIU', '0', '否'),
('PIJIU', '1', '是'),
('HONGJIU', '0', '否'),
('HONGJIU', '1', '是'),
('QTJ', '0', '否'),
('QTJ', '1', '是');
