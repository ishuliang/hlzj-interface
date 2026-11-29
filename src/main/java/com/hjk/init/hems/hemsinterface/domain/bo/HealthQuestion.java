package com.hjk.init.hems.hemsinterface.domain.bo;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName HealthQuestion.java
 * @Description 健康问卷
 * @createTime 2024年03月29日 16:39:00
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class HealthQuestion implements Serializable {


    @ApiModelProperty(value = "健康问题", required = true)
    private String question;

    @ApiModelProperty(value = "问题选项", required = false)
    private List<String> options;

    @ApiModelProperty(value = "问题类型,单选，多选，填空", required = true)
    private String type;

    @ApiModelProperty(value = "回答", required = true)
    private String answer;

    @ApiModelProperty("问卷id")
    private String questionnaireTypeId;

    @ApiModelProperty("问卷名称")
    private String questionnaireTypeName;

    @ApiModelProperty("问题列表")
    private List<QuestionnaireTopic> questionnaireTopicList;





}
