package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.KpPatientAuditInfo;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpVocaPatientMapper;
import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.when;

public class KpOpenServiceTest {
    private final KpVocaPatientMapper mapper = mock(KpVocaPatientMapper.class);
    private final KpOpenService service = new KpOpenService(mapper);

    @Test
    public void mapsLocalStatesToReportStatuses() {
        assertStatus("5", "1");
        assertStatus("7", "2");
        assertStatus("8", "5");
    }

    @Test
    public void rejectsBlankPatientCodeWithoutQuerying() {
        assertThat(service.selectStateByPatientCode(" ").getCode()).isEqualTo(-1);
        verifyZeroInteractions(mapper);
    }

    @Test
    public void rejectsMissingAndUnmappedStates() {
        when(mapper.selectState("P001")).thenReturn(null, "6");

        assertThat(service.selectStateByPatientCode("P001").getCode()).isEqualTo(-1);
        assertThat(service.selectStateByPatientCode("P001").getCode()).isEqualTo(-1);
    }

    private void assertStatus(String state, String status) {
        when(mapper.selectState("P001")).thenReturn(state);

        KangPingResponse<KpPatientAuditInfo> response = service.selectStateByPatientCode("P001");

        assertThat(response.getCode()).isEqualTo(200);
        assertThat(response.getRsp().getPatientCode()).isEqualTo("P001");
        assertThat(response.getRsp().getStatus()).isEqualTo(status);
    }
}
