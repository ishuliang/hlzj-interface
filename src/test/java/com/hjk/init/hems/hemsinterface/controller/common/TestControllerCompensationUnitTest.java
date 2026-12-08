package com.hjk.init.hems.hemsinterface.controller.common;

import com.hjk.init.hems.hemsinterface.service.common.PatientExamResultDataEntry;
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
import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@RunWith(MockitoJUnitRunner.class)
public class TestControllerCompensationUnitTest {

    @Mock
    private PatientExamResultDataEntry patientExamResultDataEntry;

    private MockMvc mockMvc;

    @Before
    public void setUp() {
        TestController controller = new TestController();
        ReflectionTestUtils.setField(controller, "patientExamResultDataEntry", patientExamResultDataEntry);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    public void compensatePatientOrgGroupCheckFinishTimeShouldAcceptPatientCodeList() throws Exception {
        PatientExamResultDataEntry.PatientCompensationResult result =
                new PatientExamResultDataEntry.PatientCompensationResult();
        result.setTotalCount(2);
        result.setMatchedCount(2);
        result.setUpdatedCount(2);
        result.setUnmatchedCount(0);
        when(patientExamResultDataEntry.compensatePatientOrgGroupCheckFinishTime(anyList())).thenReturn(result);

        mockMvc.perform(post("/common/test/compensatePatientOrgGroupCheckFinishTime")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[\"P001\",\"P002\"]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.updatedCount").value(2));

        verify(patientExamResultDataEntry)
                .compensatePatientOrgGroupCheckFinishTime(Arrays.asList("P001", "P002"));
    }
}
