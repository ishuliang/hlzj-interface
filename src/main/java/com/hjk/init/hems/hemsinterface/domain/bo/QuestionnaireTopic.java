package com.hjk.init.hems.hemsinterface.domain.bo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * @author zlp
 * @description
 * @since 2026/5/6
 */
@Data
public class QuestionnaireTopic implements Serializable {
    @ApiModelProperty("问卷题目id")
    private String questionnaireTopicId;
    @ApiModelProperty("问卷题目名称")
    private String questionnaireTopic;
    @ApiModelProperty("答案")
    private String answer;
}
