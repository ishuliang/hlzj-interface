package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

/**
 * 天方达问卷字段映射DTO
 *
 * @author zlp
 * @since 2026/8/18
 */
@Data
public class QuestionnaireMappingDTO {

    /**
     * JSON字段键名
     */
    private String jsonKey;

    /**
     * 中文题目名称
     */
    private String chineseName;

    /**
     * 是否跳过：0-否，1-是
     */
    private Integer isSkip;
}
