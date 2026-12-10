package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hjk.init.hems.hemsinterface.client.shijitan.kangping.KangpingClient;
import com.hjk.init.hems.hemsinterface.controller.kangping.KpGeneralController;
import com.hjk.init.hems.hemsinterface.config.KpWeiningApiProperties;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.config.token.TokenProperties;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.KpThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.KpPatientExamResultRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.KpAuditDetail;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.KpPatientAuditInfo;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.KpRejectInfo;
import com.hjk.init.hems.hemsinterface.domain.dto.common.KpCancelInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.KpReportPushDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.RejectInitialInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpDictUser;
import com.hjk.init.hems.hemsinterface.domain.tr.shijitan.KpGeneralVocaPatient;
import com.hjk.init.hems.hemsinterface.domain.vo.KpDangerValueRequestVO;
import com.hjk.init.hems.hemsinterface.domain.vo.KpRejectInspectionRequestVO;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpDictUserMapper;
import com.hjk.init.hems.hemsinterface.mapper.tr.shijitan.KpGeneralVocaPatientMapper;
import com.hjk.init.hems.hemsinterface.util.KpHttpRequestUtil;
import com.hjk.init.hems.hemsinterface.util.KpRedisUtil;
import com.hjk.init.hems.hemsinterface.util.KpThreadLocalUtil;
import org.junit.After;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.client.RestTemplate;
import tk.mybatis.mapper.entity.Config;
import tk.mybatis.mapper.mapperhelper.EntityHelper;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class KpGeneralMigrationTest {
    @After
    public void clearRequestContext() {
        KpThreadLocalUtil.removeMsg();
    }

    @Test
    public void controllerRetainsAllOriginalRoutesAndUsesTheMigratedServices() throws Exception {
        KpGeneralController controller = new KpGeneralController();
        KpReportDataService report = mock(KpReportDataService.class);
        KpDangerValueService danger = mock(KpDangerValueService.class);
        KpGeneralExamDataService exam = mock(KpGeneralExamDataService.class);
        inject(controller, "reportDataService", report);
        inject(controller, "dangerValueService", danger);
        inject(controller, "examDataService", exam);

        String[] paths = {"getDangerValue", "rejectInitialInspection", "cancelFirstInspection",
                "cancelFinalInspection", "pushInitialReport", "pushReport", "open/final/inspection/reject",
                "dangerValue/sync", "dangerValue/cancel", "dangerValue/query", "initial/review/pass", "sync/report"};
        assertThat(Arrays.stream(KpGeneralController.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(PostMapping.class))
                .map(method -> method.getAnnotation(PostMapping.class).value()[0].replaceFirst("^/", ""))
                .collect(Collectors.toList())).containsExactlyInAnyOrder(paths);
        assertThat(Arrays.stream(KpGeneralController.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(GetMapping.class))
                .map(method -> method.getAnnotation(GetMapping.class).value()[0])
                .collect(Collectors.toList())).containsExactly("sync/report");

        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();
        for (String path : paths) {
            mvc.perform(post("/weining/general/" + path).contentType("application/json")
                            .content("{\"patientCode\":\"P1\"}"))
                    .andExpect(status().isOk());
        }
        mvc.perform(get("/weining/general/sync/report").param("patientCode", "P1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));

        verify(danger).getDangerValueByPatientId(any(KpDangerValueRequestVO.class));
        verify(danger).dangerValueSync(any(JSONObject.class));
        verify(danger).dangerValueCancel(any(JSONObject.class));
        verify(danger).dangerValueQuery(any(JSONObject.class));
        verify(report).rejectInitialInspection(any(RejectInitialInspectionDTO.class));
        verify(report).cancelFirstInspection(any(KpCancelInspectionDTO.class));
        verify(report).cancelFinalInspection(any(KpCancelInspectionDTO.class));
        verify(report).pushInitialReport(any(KpReportPushDTO.class));
        verify(report).pushFinalReport(any(KpReportPushDTO.class));
        verify(report).rejectInspection(any(KpRejectInspectionRequestVO.class));
        verify(report).initialReviewPass(any(JSONObject.class));
        verify(exam, times(2)).syncGeneralReport("P1");
    }

    @Test
    public void initialInspectionRejectionUsesLocalIdsAndZhongkeAuditBody() {
        KpReportDataService report = new KpReportDataService();
        KpGeneralVocaPatientMapper patients = mock(KpGeneralVocaPatientMapper.class);
        KpDictUserMapper users = mock(KpDictUserMapper.class);
        KangpingClient client = mock(KangpingClient.class);
        inject(report, "vocapatientMapper", patients);
        inject(report, "dictUserMapper", users);
        inject(report, "kangpingClient", client);

        RejectInitialInspectionDTO reject = new RejectInitialInspectionDTO();
        reject.setIdPatient(1);
        reject.setOperateId(2);
        reject.setRefuseReason("Incomplete result");
        assertThat(report.rejectInitialInspection(reject).getMessage()).endsWith(": 1");
        verifyZeroInteractions(users, client);

        KpGeneralVocaPatient patient = new KpGeneralVocaPatient();
        patient.setPatientCode("P1");
        when(patients.selectByPrimaryKey(1)).thenReturn(patient);
        assertThat(report.rejectInitialInspection(reject).getMessage()).endsWith(": 2");
        verifyZeroInteractions(client);

        KpDictUser doctor = new KpDictUser();
        doctor.setThirdIdUser("D1");
        when(users.selectByPrimaryKey(2)).thenReturn(doctor);
        when(client.postReportOperation(anyString(), any())).thenReturn(KangPingResponse.ok("OK"));

        assertThat(report.rejectInitialInspection(reject).getCode()).isEqualTo(200);
        ArgumentCaptor<KpPatientAuditInfo> body = ArgumentCaptor.forClass(KpPatientAuditInfo.class);
        verify(client).postReportOperation(eq("/open/report/status"), body.capture());
        assertThat(body.getValue().getPatientCode()).isEqualTo("P1");
        assertThat(body.getValue().getStatus()).isEqualTo("1");
        List<KpRejectInfo> rejectInfos = body.getValue().getAuditInfo().getRejectInfos();
        assertThat(rejectInfos).hasSize(1);
        KpRejectInfo info = rejectInfos.get(0);
        assertThat(info.getRejectOperateId()).isEqualTo("D1");
        assertThat(info.getRejectTime()).isNotBlank();
        assertThat(info.getRejectReson()).isEqualTo("Incomplete result");
        assertThat(KpThreadLocalUtil.getMsg()).isNull();
    }

    @Test
    public void originalCancellationMethodsRetainDoctorMappingAndBody() {
        EntityHelper.initEntityNameMap(KpDictUser.class, new Config());
        KpReportDataService report = new KpReportDataService();
        KpDictUserMapper users = mock(KpDictUserMapper.class);
        KpDictUser doctor = new KpDictUser();
        doctor.setThirdIdUser("D1");
        when(users.selectOneByExample(any())).thenReturn(doctor);
        KangpingClient client = mock(KangpingClient.class);
        when(client.postReportOperation(anyString(), any())).thenReturn(KangPingResponse.ok("OK"));
        inject(report, "dictUserMapper", users);
        inject(report, "kangpingClient", client);

        KpCancelInspectionDTO cancel = new KpCancelInspectionDTO();
        cancel.setRefuseDoctorId("D1");
        cancel.setPatientCode("P1");
        assertThat(report.cancelFirstInspection(cancel).getCode()).isEqualTo(200);
        assertThat(report.cancelFinalInspection(cancel).getCode()).isEqualTo(200);
        verify(client).postReportOperation(eq("/open/Initial/inspection/cancel"), same(cancel));
        verify(client).postReportOperation(eq("/open/final/inspection/cancel"), same(cancel));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void kangpingClientSendsZhongkeInspectionJsonToConfiguredThirdParty() throws Exception {
        IntegrationSecurityProperties config = new IntegrationSecurityProperties();
        IntegrationSecurityProperties.Partner partner = new IntegrationSecurityProperties.Partner();
        partner.setOperations(Collections.singletonList("thirdParty.generalReport"));
        partner.getOutbound().setBaseUrl("http://mock-third-party");
        config.getPartners().put("thirdParty", partner);
        ObjectProvider<SecurityRegistry> registries = mock(ObjectProvider.class);
        when(registries.getIfAvailable()).thenReturn(new SecurityRegistry(config, new TokenProperties()));

        ObjectMapper json = new ObjectMapper();
        KangpingClient client = new KangpingClient(partner.getOutbound(), false, registries,
                mock(ObjectProvider.class), mock(ObjectProvider.class), json);
        try {
            MockRestServiceServer server = MockRestServiceServer.createServer(
                    (RestTemplate) ReflectionTestUtils.getField(client, "restTemplate"));
            String path = "/open/report/status";
            server.expect(requestTo("http://mock-third-party" + path)).andExpect(method(HttpMethod.POST))
                    .andExpect(request -> {
                        JsonNode body = json.readTree(((MockClientHttpRequest) request).getBodyAsBytes());
                        assertThat(body.isObject()).isTrue();
                        assertThat(body.path("patientCode").asText()).isEqualTo("P1");
                        assertThat(body.path("status").isTextual()).isTrue();
                        assertThat(body.path("status").asText()).isEqualTo("1");
                        JsonNode audit = body.path("auditInfo");
                        assertThat(audit.path("firstCheckOperateId").asText(null)).isEmpty();
                        JsonNode rejection = audit.path("rejectInfos").get(0);
                        assertThat(rejection.path("rejectOperateId").asText()).isEqualTo("D1");
                        assertThat(rejection.path("rejectReson").asText()).isEqualTo("Incomplete result");
                    }).andRespond(withSuccess("{\"code\":200,\"rsp\":\"ok\"}", MediaType.APPLICATION_JSON));
            KpRejectInfo rejection = new KpRejectInfo();
            rejection.setRejectOperateId("D1");
            rejection.setRejectReson("Incomplete result");
            KpAuditDetail audit = new KpAuditDetail();
            audit.setRejectInfos(Collections.singletonList(rejection));
            KpPatientAuditInfo request = new KpPatientAuditInfo();
            request.setPatientCode("P1");
            request.setStatus("1");
            request.setAuditInfo(audit);
            assertThat(client.postReportOperation(path, request).getRsp()).isEqualTo("ok");
            server.verify();
        } finally {
            client.close();
        }
    }

    @Test
    public void dangerValueForwardingUsesTheOriginalJsonAndResponse() {
        KpDangerValueService danger = new KpDangerValueService();
        KpHttpRequestUtil http = mock(KpHttpRequestUtil.class);
        JSONObject data = new JSONObject();
        data.put("done", true);
        when(http.sendPost(anyString(), any(), any(), anyString(), eq(false))).thenReturn(success(data));
        inject(danger, "httpRequestUtil", http);
        inject(danger, "weiningApiProperties", properties());

        JSONObject payload = new JSONObject();
        payload.put("patientCode", "P1");
        ApiResponse result = danger.dangerValueSync(payload);
        assertThat(result.getData()).isEqualTo(data);
        verify(http).sendPost(eq("http://localhost/open/danger/value/sync"), same(payload),
                any(), anyString(), eq(false));
    }

    @Test
    public void originalReportSyncUsesRedisLockAndPageOfTen() throws Exception {
        KpGeneralExamDataService exam = new KpGeneralExamDataService();
        KpRedisUtil redis = mock(KpRedisUtil.class);
        KpHttpRequestUtil http = mock(KpHttpRequestUtil.class);
        when(redis.getLock(eq("weining:report:import:P1"), anyString(), eq(600))).thenReturn(true);
        when(http.sendPostNotPrintResponseBody(anyString(), any(), any(), anyString(), eq(false)))
                .thenReturn(success(null));
        inject(exam, "redisUtil", redis);
        inject(exam, "httpRequestUtil", http);
        inject(exam, "weiningApiProperties", properties());

        exam.syncGeneralReport("p1");

        ArgumentCaptor<KpPatientExamResultRequestParam> body =
                ArgumentCaptor.forClass(KpPatientExamResultRequestParam.class);
        verify(http).sendPostNotPrintResponseBody(eq("http://localhost/open/patient/exam/result/query"),
                body.capture(), any(), anyString(), eq(false));
        assertThat(body.getValue().getPatientCodes()).containsExactly("p1");
        assertThat(body.getValue().getPageSize()).isEqualTo(10);
        ArgumentCaptor<String> owner = ArgumentCaptor.forClass(String.class);
        verify(redis).getLock(eq("weining:report:import:P1"), owner.capture(), eq(600));
        verify(redis).releaseLock("weining:report:import:P1", owner.getValue());
    }

    private static KpWeiningApiProperties properties() {
        KpWeiningApiProperties properties = new KpWeiningApiProperties();
        properties.setApiHost("http://localhost");
        return properties;
    }

    private static KpThirdApiResponse<Object> success(Object data) {
        KpThirdApiResponse<Object> response = new KpThirdApiResponse<>();
        response.setCode(200);
        response.setRsp(data);
        return response;
    }

    private static void inject(Object target, String field, Object value) {
        ReflectionTestUtils.setField(target, field, value);
    }
}

