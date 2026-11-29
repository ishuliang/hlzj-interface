package com.hjk.init.hems.hemsinterface.controller.common;

import com.hjk.init.hems.hemsinterface.common.ResultData;
import com.hjk.init.hems.hemsinterface.domain.bo.ExportGeneralOperateParam;
import com.hjk.init.hems.hemsinterface.domain.bo.ReportStatusResponse;
import lombok.extern.slf4j.Slf4j;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.util.Arrays;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * GeneralController 集成测试
 *
 * 测试体软通用接口
 */
@RunWith(SpringRunner.class)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Slf4j
@Transactional("trTransactionManager")
public class GeneralControllerTest {

    @Autowired
    private MockMvc mockMvc;

    /**
     * 测试拉取主检报告状态接口
     */
    @Test
    public void testGetReportStatus() throws Exception {
        log.info("开始测试: testGetReportStatus");

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("patientCode", "TEST001");

        MvcResult result = mockMvc.perform(get("/common/general/getReportStatus")
                        .params(params)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testGetReportStatus 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testGetReportStatus");
    }

    /**
     * 测试拉取主检报告状态接口 - 空参数
     */
    @Test
    public void testGetReportStatusWithNullParam() throws Exception {
        log.info("开始测试: testGetReportStatusWithNullParam");

        MvcResult result = mockMvc.perform(get("/common/general/getReportStatus")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().is(400))
                .andReturn();

        log.info("testGetReportStatusWithNullParam 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testGetReportStatusWithNullParam");
    }

    /**
     * 测试拉取主检结论接口
     */
    @Test
    public void testGetIntelligentConclusions() throws Exception {
        log.info("开始测试: testGetIntelligentConclusions");

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("patientCode", "TEST001");

        MvcResult result = mockMvc.perform(get("/common/general/getIntelligentConclusions")
                        .params(params)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testGetIntelligentConclusions 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testGetIntelligentConclusions");
    }

    /**
     * 测试拉取主检结论接口 - 空参数
     */
    @Test
    public void testGetIntelligentConclusionsWithNullParam() throws Exception {
        log.info("开始测试: testGetIntelligentConclusionsWithNullParam");

        MvcResult result = mockMvc.perform(get("/common/general/getIntelligentConclusions")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().is(400))
                .andReturn();

        log.info("testGetIntelligentConclusionsWithNullParam 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testGetIntelligentConclusionsWithNullParam");
    }

    /**
     * 测试重跑报告接口
     */
    @Test
    public void testReRunReport() throws Exception {
        log.info("开始测试: testReRunReport");

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("patientCode", "102412240012");

        MvcResult result = mockMvc.perform(get("/common/general/reRunReport")
                        .params(params)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testReRunReport 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testReRunReport");
    }

    /**
     * 测试重跑报告接口 - 空参数
     */
    @Test
    public void testReRunReportWithNullParam() throws Exception {
        log.info("开始测试: testReRunReportWithNullParam");

        MvcResult result = mockMvc.perform(get("/common/general/reRunReport")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().is(400))
                .andReturn();

        log.info("testReRunReportWithNullParam 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testReRunReportWithNullParam");
    }

    /**
     * 测试拉取统计结果接口
     */
    @Test
    public void testGetStatisticsResult() throws Exception {
        log.info("开始测试: testGetStatisticsResult");

        ExportGeneralOperateParam param = new ExportGeneralOperateParam();
        // 设置必要的参数

        String jsonParam = "{\"startTime\":\"2024-01-01\",\"endTime\":\"2024-12-31\"}";

        MvcResult result = mockMvc.perform(post("/common/general/getStatisticsResult")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonParam))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testGetStatisticsResult 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testGetStatisticsResult");
    }

    /**
     * 测试同步报告接口
     */
    @Test
    public void testSyncReport() throws Exception {
        log.info("开始测试: testSyncReport");

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("patientCode", "102412240012");

        MvcResult result = mockMvc.perform(get("/common/general/sync/report")
                        .params(params)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testSyncReport 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testSyncReport");
    }

    /**
     * 测试同步图片接口
     */
    @Test
    public void testSyncImage() throws Exception {
        log.info("开始测试: testSyncImage");

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("patientCode", "102412240012");

        MvcResult result = mockMvc.perform(get("/common/general/sync/image")
                        .params(params)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testSyncImage 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testSyncImage");
    }
}
