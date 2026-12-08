package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.hjk.init.hems.hemsinterface.domain.bo.HealthQuestion;
import com.hjk.init.hems.hemsinterface.domain.bo.QuestionnaireTopic;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.QuestionnaireMappingDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.QuestionnaireValueMappingDTO;
import com.hjk.init.hems.hemsinterface.mapper.tr.IntermediateTableMapper;
import com.hjk.init.hems.hemsinterface.service.tianfangda.impl.ExamDataServiceImpl;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertNotNull;

/**
 * 天方达问卷答案值域翻译测试：
 * [问卷] JSON 里的答案编码按 dict_questionnaire_value_mapping 翻成中文，未配置的保留原值。
 */
public class TianfangdaQuestionnaireValueTranslationTest {

    private ExamDataServiceImpl service;
    private Method parseMethod;

    @Before
    public void setUp() throws Exception {
        service = new ExamDataServiceImpl();
        parseMethod = ExamDataServiceImpl.class.getDeclaredMethod("parseQuestionnaire", String.class);
        parseMethod.setAccessible(true);
        setField(service, "intermediateTableMapper", Mockito.mock(IntermediateTableMapper.class));
    }

    @Test
    public void shouldTranslateCodeToChinese() throws Exception {
        stubMappings(
                Arrays.asList(
                        mapping("XB", "性别", 0),
                        mapping("XIYAN", "吸烟", 0),
                        mapping("HYZK", "婚姻状况", 0),
                        mapping("SM", "睡眠", 0)),
                Arrays.asList(
                        value("XB", "0", "女"),
                        value("XB", "1", "男"),
                        value("XB", "%", "其他"),
                        value("XIYAN", "1", "吸烟"),
                        value("XIYAN", "2", "不吸烟"),
                        value("XIYAN", "3", "戒烟"),
                        value("HYZK", "1", "已婚"),
                        value("HYZK", "%", "未婚"),
                        value("SM", "1", "非常好"),
                        value("SM", "2", "好")));

        Map<String, String> answers = parse("{\"XB\":\"0\",\"XIYAN\":\"2\",\"HYZK\":\"1\",\"SM\":\"2\"}");

        assertEquals("女", answers.get("性别"));
        assertEquals("不吸烟", answers.get("吸烟"));
        assertEquals("已婚", answers.get("婚姻状况"));
        assertEquals("好", answers.get("睡眠"));
    }

    @Test
    public void shouldUseWildcardWhenCodeNotConfigured() throws Exception {
        stubMappings(
                Arrays.asList(mapping("HYZK", "婚姻状况", 0)),
                Arrays.asList(value("HYZK", "1", "已婚"), value("HYZK", "%", "未婚")));

        // 3 不在精确编码里，落到 % 兜底 -> 未婚
        assertEquals("未婚", parse("{\"HYZK\":\"3\"}").get("婚姻状况"));
    }

    @Test
    public void shouldSplitMultiValueBeforeTranslating() throws Exception {
        stubMappings(
                Arrays.asList(mapping("JBJZS", "疾病家族史", 0)),
                Arrays.asList(value("JBJZS", "1", "高血压"), value("JBJZS", "2", "糖尿病")));

        List<HealthQuestion> questions = parseQuestions("{\"JBJZS\":\"1&2&\"}");
        List<String> answers = new ArrayList<>();
        for (QuestionnaireTopic topic : questions.get(0).getQuestionnaireTopicList()) {
            answers.add(topic.getAnswer());
        }

        assertEquals(Arrays.asList("高血压", "糖尿病"), answers);
    }

    @Test
    public void shouldKeepRawValueWhenNotConfigured() throws Exception {
        stubMappings(
                Arrays.asList(mapping("GJ", "国籍", 0), mapping("GRJBS", "个人疾病史", 0)),
                Arrays.asList(value("GJ", "1", "中国")));

        // GJ=2 无精确值也无兜底 -> 原样；GRJBS 是自由文本 -> 原样
        Map<String, String> answers = parse("{\"GJ\":\"2\",\"GRJBS\":\"无&&\"}");

        assertEquals("2", answers.get("国籍"));
        assertEquals("无", answers.get("个人疾病史"));
    }

    @Test
    public void shouldSkipFieldsMarkedAsSkip() throws Exception {
        stubMappings(
                Arrays.asList(mapping("XB", "性别", 1), mapping("XM", "姓名", 1)),
                Arrays.asList(value("XB", "0", "女")));

        // 全部字段被跳过 -> 无题目 -> 返回 null
        assertNull(parseMethod.invoke(service, "{\"XB\":\"0\",\"XM\":\"赵金燕\"}"));
    }

    private Map<String, String> parse(String json) throws Exception {
        List<HealthQuestion> questions = parseQuestions(json);
        assertNotNull(questions);
        Map<String, String> answers = new HashMap<>();
        for (QuestionnaireTopic topic : questions.get(0).getQuestionnaireTopicList()) {
            answers.put(topic.getQuestionnaireTopic(), topic.getAnswer());
        }
        return answers;
    }

    @SuppressWarnings("unchecked")
    private List<HealthQuestion> parseQuestions(String json) throws Exception {
        return (List<HealthQuestion>) parseMethod.invoke(service, json);
    }

    private void stubMappings(List<QuestionnaireMappingDTO> mappings, List<QuestionnaireValueMappingDTO> valueMappings) {
        IntermediateTableMapper mapper = Mockito.mock(IntermediateTableMapper.class);
        Mockito.when(mapper.selectQuestionnaireMappings()).thenReturn(mappings);
        Mockito.when(mapper.selectQuestionnaireValueMappings()).thenReturn(valueMappings);
        try {
            setField(service, "intermediateTableMapper", mapper);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private QuestionnaireMappingDTO mapping(String jsonKey, String chineseName, int isSkip) {
        QuestionnaireMappingDTO dto = new QuestionnaireMappingDTO();
        dto.setJsonKey(jsonKey);
        dto.setChineseName(chineseName);
        dto.setIsSkip(isSkip);
        return dto;
    }

    private QuestionnaireValueMappingDTO value(String jsonKey, String valueCode, String valueText) {
        QuestionnaireValueMappingDTO dto = new QuestionnaireValueMappingDTO();
        dto.setJsonKey(jsonKey);
        dto.setValueCode(valueCode);
        dto.setValueText(valueText);
        return dto;
    }
}
