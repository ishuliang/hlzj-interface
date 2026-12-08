package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.hjk.init.hems.hemsinterface.controller.shijitan.TestController;
import org.junit.Test;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.test.util.ReflectionTestUtils;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

public class KangpingReportControllerTest {
    @Test
    public void manualEndpointsDelegatePatientAndTimeRangeWithoutSecurityAnnotations() throws Exception {
        KangpingReportPullService service = mock(KangpingReportPullService.class);
        TestController controller = new TestController(service);
        controller.pullByPatientCode("P001");
        KangpingReportRangeRequest range = new KangpingReportRangeRequest();
        range.setStartTime("2026-12-01 08:00:00");
        range.setEndTime("2026-12-02 18:00:00");
        controller.pullByTimeRange(range);
        verify(service).pullByPatientCode("P001");
        verify(service).pull(range.getStartTime(), range.getEndTime());
        assertThat(TestController.class.getDeclaredMethods())
                .filteredOn(m -> m.getName().startsWith("pullBy"))
                .allSatisfy(m -> assertThat(m.getAnnotation(org.springframework.security.access.prepost.PreAuthorize.class)).isNull());
        assertThat(TestController.class.getAnnotation(org.springframework.context.annotation.Profile.class).value())
                .contains("shijitan", "shijitan-dev");
        assertThat(com.hjk.init.hems.hemsinterface.task.shijitan.KangpingReportTask.class
                .getMethod("pullReport").getAnnotation(Scheduled.class).fixedDelayString())
                .isEqualTo("${shijitan.report-pull.delay-ms:600000}");
    }
}
