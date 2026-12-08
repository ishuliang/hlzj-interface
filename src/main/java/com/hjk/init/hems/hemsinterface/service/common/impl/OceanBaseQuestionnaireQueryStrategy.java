package com.hjk.init.hems.hemsinterface.service.common.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.domain.bo.HealthQuestion;
import com.hjk.init.hems.hemsinterface.domain.bo.QuestionnaireTopic;
import com.hjk.init.hems.hemsinterface.domain.wj.WjQuestionnaireRow;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjQuestionnaireMapper;
import com.hjk.init.hems.hemsinterface.service.common.QuestionnaireQueryStrategy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * OceanBase（MySQL 兼容模式）体软数据库问卷查询策略
 *
 * @author zlp
 * @since 2026/7/22
 */
@Slf4j
@Component("oceanBaseQuestionnaireQueryStrategy")
public class OceanBaseQuestionnaireQueryStrategy implements QuestionnaireQueryStrategy {

    @Resource
    private WjQuestionnaireMapper wjQuestionnaireMapper;

    @Override
    public List<HealthQuestion> queryHealthQuestions(String patientCode) {
        List<HealthQuestion> result = new ArrayList<>();

        // 1. 执行 JOIN 查询，获取平铺的问卷行数据
        List<WjQuestionnaireRow> rows = wjQuestionnaireMapper.queryQuestionnaireDataOceanBase(patientCode);
        if (CollUtil.isEmpty(rows)) {
            log.info("体检编号【{}】查询无问卷数据", patientCode);
            return result;
        }

        // 2. 按 idPatientSSM（问卷实例ID）分组
        Map<String, List<WjQuestionnaireRow>> groupedBySsmId = rows.stream()
                .collect(Collectors.groupingBy(WjQuestionnaireRow::getIdPatientSSM));

        // 3. 每个分组组装为一个 HealthQuestion
        for (Map.Entry<String, List<WjQuestionnaireRow>> entry : groupedBySsmId.entrySet()) {
            List<WjQuestionnaireRow> groupRows = entry.getValue();
            WjQuestionnaireRow firstRow = groupRows.get(0);

            HealthQuestion hq = new HealthQuestion();
            hq.setQuestionnaireTypeId(String.valueOf(firstRow.getIdPro()));
            hq.setQuestionnaireTypeName(firstRow.getFirstTitle());

            // 推断题型：有选项为单选，无选项为填空
            boolean hasChoice = groupRows.stream()
                    .anyMatch(r -> StrUtil.isNotBlank(r.getChoiceName()));
            hq.setType(hasChoice ? "单选" : "填空");

            // 组装题目列表
            List<QuestionnaireTopic> topics = groupRows.stream()
                    .filter(r -> StrUtil.isNotBlank(r.getSubName()))
                    .map(r -> {
                        QuestionnaireTopic topic = new QuestionnaireTopic();
                        topic.setQuestionnaireTopicId(String.valueOf(r.getIdSub()));
                        topic.setQuestionnaireTopic(r.getSubName());
                        topic.setAnswer(r.getChoiceName());
                        return topic;
                    })
                    .collect(Collectors.toList());

            hq.setQuestionnaireTopicList(topics);
            result.add(hq);
        }

        log.info("体检编号【{}】查询到{}个问卷，{}条题目",
                patientCode, result.size(),
                result.stream().mapToInt(h -> h.getQuestionnaireTopicList().size()).sum());
        return result;
    }
}
