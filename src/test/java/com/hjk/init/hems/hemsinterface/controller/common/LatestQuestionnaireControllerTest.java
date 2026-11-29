package com.hjk.init.hems.hemsinterface.controller.common;

import com.hjk.init.hems.hemsinterface.domain.wj.WjQuestionnaireRow;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjQuestionnaireMapper;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Arrays;
import java.util.Collections;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@RunWith(MockitoJUnitRunner.class)
public class LatestQuestionnaireControllerTest {
    @Mock
    private WjQuestionnaireMapper mapper;

    private MockMvc mvc;

    @Before
    public void setUp() {
        GeneralController controller = new GeneralController();
        ReflectionTestUtils.setField(controller, "wjQuestionnaireMapper", mapper);
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    public void exposesOneSourceInstanceWithOriginalMetadataAndAllReturnedAnswers() throws Exception {
        when(mapper.queryLatestQuestionnaireData("test-questionnaire"))
                .thenReturn(Arrays.asList(answer("text answer", 0, "0"),
                        answer("option A", 2, "1"), answer("option B", 2, "1")));

        mvc.perform(post("/common/general/questionnaire/latest").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientCode\":\" test-questionnaire \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].idPatientSSM").value("source-instance"))
                .andExpect(jsonPath("$.data[0].createTime").value("2026-10-26 14:30:00"))
                .andExpect(jsonPath("$.data[0].ansType").value(0))
                .andExpect(jsonPath("$.data[0].choiceName").value("text answer"))
                .andExpect(jsonPath("$.data[1].choiceName").value("option A"))
                .andExpect(jsonPath("$.data[2].choiceName").value("option B"));
        verify(mapper).queryLatestQuestionnaireData("test-questionnaire");
    }

    @Test
    public void reportsNoQuestionnaireAsSuccessfulEmptyList() throws Exception {
        when(mapper.queryLatestQuestionnaireData("test-questionnaire")).thenReturn(Collections.emptyList());
        mvc.perform(post("/common/general/questionnaire/latest").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientCode\":\"test-questionnaire\"}"))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    public void doesNotDisguiseSourceFailureAsNoData() throws Exception {
        when(mapper.queryLatestQuestionnaireData("test-questionnaire"))
                .thenThrow(new IllegalStateException("source unavailable"));
        mvc.perform(post("/common/general/questionnaire/latest").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientCode\":\"test-questionnaire\"}"))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value(-1))
                .andExpect(jsonPath("$.msg").value("查询最新问卷失败"))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    public void rejectsBlankOrAbsentRequestBeforeQueryingSource() throws Exception {
        mvc.perform(post("/common/general/questionnaire/latest").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientCode\":\"  \"}"))
                .andExpect(jsonPath("$.success").value(false));
        mvc.perform(post("/common/general/questionnaire/latest").contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(false));
        verifyZeroInteractions(mapper);
    }

    private WjQuestionnaireRow answer(String value, int ansType, String selected) {
        WjQuestionnaireRow row = new WjQuestionnaireRow();
        row.setIdPatientSSM("source-instance");
        row.setIdPro("source-type");
        row.setFirstTitle("test questionnaire");
        row.setCreateTime("2026-10-26 14:30:00");
        row.setIdSub(ansType == 0 ? "1" : "2");
        row.setSubName("test question");
        row.setAnsType(ansType);
        row.setDisplayOrder(ansType);
        row.setIsSelected(selected);
        row.setChoiceName(value);
        return row;
    }
}
