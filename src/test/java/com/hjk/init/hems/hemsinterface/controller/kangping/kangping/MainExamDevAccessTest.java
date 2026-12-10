package com.hjk.init.hems.hemsinterface.controller.kangping;

import com.hjk.init.hems.hemsinterface.HemsInterfaceApplication;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.ExamDataService;
import com.hjk.init.hems.hemsinterface.domain.bo.SyncUserDictRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictRspVO;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictVO;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@RunWith(SpringRunner.class)
@ActiveProfiles("shijitan-dev")
@SpringBootTest(classes = HemsInterfaceApplication.class, properties = {
        "api-security.crypto-test-enabled=true", "api-token.inbound.thirdParty.required=true",
        "api-security.partners.thirdParty.outbound.crypto.enabled=true",
        "spring.datasource.tr.url=${TR_TEST_DB_URL}", "spring.datasource.tr.username=${TR_TEST_DB_USERNAME}",
        "spring.datasource.tr.password=${TR_TEST_DB_PASSWORD}",
        "spring.datasource.tr.driver-class-name=com.p6spy.engine.spy.P6SpyDriver"})
@AutoConfigureMockMvc
public class MainExamDevAccessTest {
    @Autowired private MockMvc mvc;
    @Autowired private SecurityRegistry registry;
    @MockBean private ExamDataService examData;

    @Test
    public void mainExamPostsPlainJsonWhileThirdPartyUsesTokenAndSm4() throws Exception {
        KangPingResponse<java.util.List<PatientCodeResponse>> emptyReports = new KangPingResponse<>();
        emptyReports.setCode(200);
        emptyReports.setRsp(Collections.emptyList());
        when(examData.queryReportNo(any())).thenReturn(emptyReports);
        mvc.perform(post("/kangping/test/queryReportNo").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.rsp").isArray()).andExpect(jsonPath("$.rsp").isEmpty());
        mvc.perform(post("/kangping/test/dataEntry").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mvc.perform(post("/kangping/test/encryptMockEnvelope").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/crypto/test/third-party").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        assertThat(registry.policy("thirdParty", false).isTokenEnabled()).isTrue();
        assertThat(registry.policy("thirdParty", false).isCryptoEnabled()).isTrue();
    }

    @Test
    public void mainExamReadsPagedUserDictionary() throws Exception {
        UserDictVO user = new UserDictVO();
        user.setHospitalCode("H001");
        user.setUserCode("U001");
        user.setUserName("示例医生");
        user.setState("1");
        UserDictRspVO page = new UserDictRspVO();
        page.setPageNum(1);
        page.setPageSize(20);
        page.setPageTotal("1");
        page.setRows(Collections.singletonList(user));
        KangPingResponse<UserDictRspVO> response = new KangPingResponse<>();
        response.setCode(200);
        response.setMessage("操作成功");
        response.setRsp(page);
        when(examData.queryUserInfo(any(SyncUserDictRequestParam.class))).thenReturn(response);

        mvc.perform(post("/kangping/test/userInfo").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pageNum\":1,\"pageSize\":20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rsp.pageNum").value(1))
                .andExpect(jsonPath("$.rsp.pageSize").value(20))
                .andExpect(jsonPath("$.rsp.pageTotal").value("1"))
                .andExpect(jsonPath("$.rsp.rows[0].hospitalCode").value("H001"))
                .andExpect(jsonPath("$.rsp.rows[0].userCode").value("U001"))
                .andExpect(jsonPath("$.rsp.rows[0].userName").value("示例医生"))
                .andExpect(jsonPath("$.rsp.rows[0].state").value("1"));
        org.mockito.ArgumentCaptor<SyncUserDictRequestParam> request =
                org.mockito.ArgumentCaptor.forClass(SyncUserDictRequestParam.class);
        verify(examData).queryUserInfo(request.capture());
        assertThat(request.getValue().getPageNum()).isEqualTo(1);
        assertThat(request.getValue().getPageSize()).isEqualTo(20);
        registry.operation("mainExam", "mainExam.queryUserInfo");
        registry.operation("thirdParty", "thirdParty.queryUserInfo");
    }
}
