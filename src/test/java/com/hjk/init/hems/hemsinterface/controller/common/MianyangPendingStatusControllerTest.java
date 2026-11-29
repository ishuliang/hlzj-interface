package com.hjk.init.hems.hemsinterface.controller.common;

import com.hjk.init.hems.hemsinterface.domain.dto.MianyangPendingStatusJob;
import com.hjk.init.hems.hemsinterface.service.common.MianyangPendingStatusService;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class MianyangPendingStatusControllerTest {
    @Test
    public void postOnlySubmitsAndGetReturnsCurrentSnapshot() throws Exception {
        MianyangPendingStatusService service = mock(MianyangPendingStatusService.class);
        MianyangPendingStatusController controller = new MianyangPendingStatusController();
        ReflectionTestUtils.setField(controller, "service", service);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();
        when(service.start()).thenReturn(MianyangPendingStatusJob.builder().jobId("J1").status("QUEUED").build());
        mvc.perform(post("/common/mianyang/pending-status-sync")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.jobId").value("J1")).andExpect(jsonPath("$.code").value(200));
        when(service.current()).thenReturn(MianyangPendingStatusJob.builder().status("RUNNING").processed(20).build());
        mvc.perform(get("/common/mianyang/pending-status-sync")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.processed").value(20));
        verify(service, times(1)).start();
        verify(service, times(1)).current();
    }
}
