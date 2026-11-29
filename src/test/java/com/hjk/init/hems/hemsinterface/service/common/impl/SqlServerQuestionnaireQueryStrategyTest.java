package com.hjk.init.hems.hemsinterface.service.common.impl;

import com.hjk.init.hems.hemsinterface.domain.bo.HealthQuestion;
import com.hjk.init.hems.hemsinterface.domain.bo.QuestionnaireTopic;
import com.hjk.init.hems.hemsinterface.domain.wj.WjQuestionnaireRow;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjQuestionnaireMapper;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class SqlServerQuestionnaireQueryStrategyTest {

    private static final String PATIENT_CODE = "questionnaire-test";

    @Mock
    private WjQuestionnaireMapper mapper;

    @InjectMocks
    private SqlServerQuestionnaireQueryStrategy strategy;

    @Test
    public void excludesUnselectedOptionsFromSingleChoiceAnswers() {
        when(mapper.queryQuestionnaireData(PATIENT_CODE)).thenReturn(Arrays.asList(
                row("1", "性别", "男", "0"),
                row("1", "性别", "女", "1"),
                row("2", "做事情时缺乏兴趣和乐趣", "没有", "1"),
                row("2", "做事情时缺乏兴趣和乐趣", "有几天", "0"),
                row("2", "做事情时缺乏兴趣和乐趣", "一半以上时间", "0"),
                row("2", "做事情时缺乏兴趣和乐趣", "几乎每天", "0")));

        assertThat(queryTopics()).extracting("questionnaireTopicId", "answer")
                .containsExactly(tuple("1", "女"), tuple("2", "没有"));
    }

    @Test
    public void preservesEverySelectedAnswerForMultipleChoiceQuestion() {
        when(mapper.queryQuestionnaireData(PATIENT_CODE)).thenReturn(Arrays.asList(
                row("3", "您的口味偏于", "多盐", "0"),
                row("3", "您的口味偏于", "多油", "0"),
                row("3", "您的口味偏于", "多糖", "1"),
                row("3", "您的口味偏于", "清淡", "1")));

        assertThat(queryTopics()).extracting("questionnaireTopicId", "answer")
                .containsExactly(tuple("3", "多糖"), tuple("3", "清淡"));
    }

    @Test
    public void preservesSelectedTextAnswersAlongsideChoiceAnswers() {
        List<WjQuestionnaireRow> rows = new ArrayList<>();
        rows.add(row("1", "性别", "女", "1"));
        rows.add(row("1", "性别", "男", "0"));
        List<String> answers = Arrays.asList("2000-01", "8", "3", "30", "1", "30", "1", "30", "4");
        for (int i = 0; i < answers.size(); i++) {
            rows.add(row("text-" + i, "填空题" + i, answers.get(i), "1"));
        }
        when(mapper.queryQuestionnaireData(PATIENT_CODE)).thenReturn(rows);

        List<QuestionnaireTopic> topics = queryTopics();

        assertThat(topics).hasSize(10);
        assertThat(topics.subList(1, topics.size())).extracting(QuestionnaireTopic::getAnswer)
                .containsExactlyElementsOf(answers);
    }

    @Test
    public void preservesAlreadySelectedRowsIncludingSourceNullAnswers() {
        when(mapper.queryQuestionnaireData(PATIENT_CODE)).thenReturn(Arrays.asList(
                row("1", "性别", "女", "1"),
                row("2", "做事情时缺乏兴趣和乐趣", "没有（0）", "1"),
                row("4", "每天坐几小时", null, "1"),
                row("5", "补充问题", null, "1")));

        assertThat(queryTopics()).extracting("questionnaireTopicId", "answer")
                .containsExactly(tuple("1", "女"), tuple("2", "没有（0）"),
                        tuple("4", null), tuple("5", null));
    }

    @Test
    public void doesNotTreatMissingOrUnknownSelectionStateAsSelected() {
        when(mapper.queryQuestionnaireData(PATIENT_CODE)).thenReturn(Arrays.asList(
                row("1", "性别", "女", "1"),
                row("1", "性别", "男", null),
                row("2", "未明确选择", "选项一", ""),
                row("2", "未明确选择", "选项二", "2")));

        assertThat(queryTopics()).extracting("questionnaireTopicId", "answer")
                .containsExactly(tuple("1", "女"));
    }

    @Test
    public void returnsNoQuestionnaireWhenSourceHasNoRows() {
        when(mapper.queryQuestionnaireData(PATIENT_CODE)).thenReturn(Collections.emptyList());

        assertThat(strategy.queryHealthQuestions(PATIENT_CODE)).isEmpty();
    }

    private List<QuestionnaireTopic> queryTopics() {
        List<HealthQuestion> questions = strategy.queryHealthQuestions(PATIENT_CODE);
        assertThat(questions).hasSize(1);
        assertThat(questions.get(0).getQuestionnaireTypeId()).isEqualTo("35");
        return questions.get(0).getQuestionnaireTopicList();
    }

    private WjQuestionnaireRow row(String idSub, String subName, String answer, String selected) {
        WjQuestionnaireRow row = new WjQuestionnaireRow();
        row.setIdPatientSSM("test-instance");
        row.setIdPro("35");
        row.setFirstTitle("测试问卷");
        row.setIdSub(idSub);
        row.setSubName(subName);
        row.setChoiceName(answer);
        row.setIsSelected(selected);
        return row;
    }
}
