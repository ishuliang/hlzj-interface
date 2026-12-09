package com.hjk.init.hems.hemsinterface.domain.bo;

import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import org.junit.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.StreamUtils;
import static org.assertj.core.api.Assertions.assertThat;

public class PatientInfoMappingTest {
    @Test
    public void fullThirdPartyResponseMapsWithJackson() throws Exception {
        String json;
        try (java.io.InputStream input = new ClassPathResource("shijitan/patient-info-response.json").getInputStream()) {
            json = StreamUtils.copyToString(input, StandardCharsets.UTF_8);
        }
        // 默认拒绝未知字段，确保样例中的所有层级均有字段承接。
        KangPingResponse<PatientInfoDataResponse> response = new ObjectMapper().readValue(json,
                new com.fasterxml.jackson.core.type.TypeReference<KangPingResponse<PatientInfoDataResponse>>() { });
        assertThat(response.getCode()).isEqualTo(200);
        assertThat(response.getRsp().getHasMore()).isTrue();
        PatientInfoRequest patient = response.getRsp().getRows().get(0);
        assertThat(patient.getUnitDepartName()).isEqualTo("国防司");
        assertThat(patient.getGroupName()).isEqualTo("男组");
        assertThat(patient.getIsGroupExam()).isEqualTo("1");
        assertThat(patient.getFirstExamTime()).isEqualTo("2026-12-04 10:00:00");
        assertThat(patient.getFianlExamTime()).isEqualTo("2026-12-04 11:00:00");
        assertThat(patient.getOrgInfo().getIdOrg()).isEqualTo("1001");
        assertThat(patient.getOrgInfo().getOrgShortName()).isEqualTo("单位简称");
        assertThat(patient.getOrgTaskInfo().getTaskId()).isEqualTo("T001");
        DeptInfoRequest dept = patient.getDeptInfos().get(0);
        assertThat(dept.getDeptItemCheckUrls().get(0).getDeptCheckFileUrl()).isEqualTo("/dept.pdf");
        ExamItemInfoRequest exam = dept.getFeeItemInfos().get(0).getExamItemInfos().get(0);
        assertThat(exam.getExamItemOperateId()).isEqualTo("1001");
        assertThat(exam.getExamItemSignId()).isEqualTo("1002");
        assertThat(exam.getExamItemCheckUrls().get(0).getExamCheckFileUrl()).isEqualTo("/exam.pdf");
        assertThat(patient.getHealthQuestions().get(0).getQuestionnaireTopicList().get(0).getAnswer())
                .isEqualTo("C.一周一次");
        assertThat(new ObjectMapper().readValue("{\"firstExamTime\":\"original\"}", PatientInfoRequest.class).getFirstExamTime())
                .isEqualTo("original");
        assertThat(new ObjectMapper().readValue("{\"IsCheck\":\"2\"}", DeptInfoRequest.class).getIsCheck())
                .isEqualTo("2");
        DeptInfoRequest deptAlias = new ObjectMapper().readValue("{\"isCheck\":\"2\"}", DeptInfoRequest.class);
        assertThat(deptAlias.getIsCheck()).isEqualTo("2");
        assertThat(new ObjectMapper().readTree(new ObjectMapper().writeValueAsString(deptAlias)).path("IsCheck").asText())
                .isEqualTo("2");
    }
}
