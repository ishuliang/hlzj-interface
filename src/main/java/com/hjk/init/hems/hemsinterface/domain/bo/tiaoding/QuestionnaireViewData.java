package com.hjk.init.hems.hemsinterface.domain.bo.tiaoding;

import lombok.Data;

import java.io.Serializable;

/**
 * @author zlp
 * @description
 * @since 2026/6/5
 */
@Data
public class QuestionnaireViewData implements Serializable {

    private String questionnaireTypeName;
    // 问题名称
    private String questionnaireTopic;
    // 问题类型，1-文本，2-单选，3-多选
    private String questionnaireType;
    private String answer;
}
