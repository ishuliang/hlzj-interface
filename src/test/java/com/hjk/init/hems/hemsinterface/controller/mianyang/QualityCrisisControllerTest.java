package com.hjk.init.hems.hemsinterface.controller.mianyang;

import com.hjk.init.hems.hemsinterface.domain.dto.mianyang.QualityCrisisRecord;
import com.hjk.init.hems.hemsinterface.service.mianyang.QualityCrisisService;
import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Collections;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class QualityCrisisControllerTest {
    private MockMvc mvc;

    @Before
    public void setUp() {
        QualityCrisisService service = mock(QualityCrisisService.class);
        QualityCrisisRecord record = new QualityCrisisRecord();
        record.setIdCheckDetail(1);
        record.setIdWarning(11);
        when(service.list(99)).thenReturn(Collections.singletonList(record));
        QualityCrisisController controller = new QualityCrisisController();
        ReflectionTestUtils.setField(controller, "qualityCrisisService", service);
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    public void returnsTypedQualityDetails() throws Exception {
        mvc.perform(post("/mianyang/general/getQualityCrisisList").param("idPatient", "99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[0].idCheckDetail").value(1))
                .andExpect(jsonPath("$.data[0].idWarning").value(11));
    }

    @Test
    public void requiresNumericPatientId() throws Exception {
        mvc.perform(post("/mianyang/general/getQualityCrisisList")).andExpect(status().isBadRequest());
        mvc.perform(post("/mianyang/general/getQualityCrisisList").param("idPatient", "bad"))
                .andExpect(status().isBadRequest());
    }
}
