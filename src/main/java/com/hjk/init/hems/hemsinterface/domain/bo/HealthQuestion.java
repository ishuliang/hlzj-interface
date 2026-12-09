package com.hjk.init.hems.hemsinterface.domain.bo;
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

    private String question;

    private List<String> options;

    private String type;

    private String answer;

    private String questionnaireTypeId;

    private String questionnaireTypeName;

    private List<QuestionnaireTopic> questionnaireTopicList;

}
