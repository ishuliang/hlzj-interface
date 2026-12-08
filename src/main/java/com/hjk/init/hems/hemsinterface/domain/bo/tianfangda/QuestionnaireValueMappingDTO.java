package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

/**
 * 天方达问卷答案值域映射DTO
 * <p>
 * 对应表 dict_questionnaire_value_mapping：json_key + value_code -> value_text。
 * value_code 为 '%' 时表示兜底：该字段的精确编码都未命中时使用。
 *
 * @author zlp
 * @since 2026/10/27
 */
@Data
public class QuestionnaireValueMappingDTO {

    /**
     * JSON字段键名，对应 dict_questionnaire_mapping.json_key
     */
    private String jsonKey;

    /**
     * 原始值编码；% 表示兜底
     */
    private String valueCode;

    /**
     * 翻译后的中文答案
     */
    private String valueText;
}
