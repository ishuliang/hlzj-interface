package com.hjk.init.hems.hemsinterface.service.common.impl;

import com.hjk.init.hems.hemsinterface.domain.bo.HealthQuestion;
import com.hjk.init.hems.hemsinterface.service.common.QuestionnaireQueryStrategy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;


/**
 * 默认问卷查询策略
 *
 * @author zlp
 * @since 2026/7/2
 */
@Slf4j
@Component("defaultQuestionnaireQueryStrategy")
public class DefaultQuestionnaireQueryStrategy implements QuestionnaireQueryStrategy {

    @Override
    public List<HealthQuestion> queryHealthQuestions(String patientCode) {
        return new ArrayList<>();
    }
}
