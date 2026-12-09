package com.hjk.init.hems.hemsinterface.domain.bo;
import lombok.Data;

import java.io.Serializable;

/**
 * @author zlp
 * @description
 * @since 2026/5/6
 */
@Data
public class QuestionnaireTopic implements Serializable {

    private String questionnaireTopicId;

    private String questionnaireTopic;

    private String answer;
}
