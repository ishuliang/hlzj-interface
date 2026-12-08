package com.hjk.init.hems.hemsinterface.controller.common;

import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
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
 * TestController 集成测试
 *
 * 测试体软测试接口
 */
@RunWith(SpringRunner.class)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Slf4j
@Transactional("trTransactionManager")
public class TestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    /**
     * 测试同步人员字典
     */
    @Test
    public void testSyncUserDictList() throws Exception {
        log.info("开始测试: testSyncUserDictList");

        MvcResult result = mockMvc.perform(get("/common/test/syncUserDictList")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testSyncUserDictList 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testSyncUserDictList");
    }

    /**
     * 测试同步结论字典
     */
    @Test
    public void testSyncConclusionDictList() throws Exception {
        log.info("开始测试: testSyncConclusionDictList");

        MvcResult result = mockMvc.perform(get("/common/test/syncConclusionDictList")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testSyncConclusionDictList 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testSyncConclusionDictList");
    }

    /**
     * 测试同步报告数据列表
     */
    @Test
    public void testSyncExamDataList() throws Exception {
        log.info("开始测试: testSyncExamDataList");

        String patientCodes = JSON.toJSONString(Arrays.asList("TEST001", "TEST002"));

        MvcResult result = mockMvc.perform(post("/common/test/syncExamDataList")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patientCodes))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testSyncExamDataList 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testSyncExamDataList");
    }

    /**
     * 测试同步报告数据单个
     */
    @Test
    public void testSyncExamData() throws Exception {
        log.info("开始测试: testSyncExamData");

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("patientCode", "TEST001");

        MvcResult result = mockMvc.perform(get("/common/test/syncExamData")
                        .params(params)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testSyncExamData 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testSyncExamData");
    }

    /**
     * 测试定时同步报告数据
     */
    @Test
    public void testSyncExamDataListSchedule() throws Exception {
        log.info("开始测试: testSyncExamDataListSchedule");

        MvcResult result = mockMvc.perform(get("/common/test/syncExamDataListSchedule")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testSyncExamDataListSchedule 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testSyncExamDataListSchedule");
    }

    /**
     * 测试按时间拉取报告
     */
    @Test
    public void testSyncExamDataListByTime() throws Exception {
        log.info("开始测试: testSyncExamDataListByTime");

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("offsetDays", "7");

        MvcResult result = mockMvc.perform(get("/common/test/syncExamDataListByTime")
                        .params(params)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testSyncExamDataListByTime 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testSyncExamDataListByTime");
    }

    /**
     * 测试同步患者信息
     */
    @Test
    public void testSyncPatientInfo() throws Exception {
        log.info("开始测试: testSyncPatientInfo");

        MvcResult result = mockMvc.perform(get("/common/test/syncPatientInfo")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testSyncPatientInfo 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testSyncPatientInfo");
    }

    /**
     * 测试导出报告数据
     */
    @Test
    public void testExportReportData() throws Exception {
        log.info("开始测试: testExportReportData");

        String patientCodes = JSON.toJSONString(Arrays.asList("TEST001", "TEST002"));

        MvcResult result = mockMvc.perform(post("/common/test/exportReportData")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patientCodes))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testExportReportData 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testExportReportData");
    }

    /**
     * 测试导入报告数据
     */
    @Test
    public void testImportReportData() throws Exception {
        log.info("开始测试: testImportReportData");

        // 创建模拟文件
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.xlsx",
                MediaType.APPLICATION_OCTET_STREAM_VALUE,
                "test content".getBytes()
        );

        MvcResult result = mockMvc.perform(multipart("/common/test/importReportData")
                        .file(file))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testImportReportData 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testImportReportData");
    }

    /**
     * 测试同步结论字典
     */
    @Test
    public void testSyncDictConclusion() throws Exception {
        log.info("开始测试: testSyncDictConclusion");

        String jsonParam = "[{\"conclusionName\":\"测试结论\",\"conclusionCode\":\"TEST001\"}]";

        MvcResult result = mockMvc.perform(post("/common/test/sysnDictConclusion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonParam))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testSyncDictConclusion 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testSyncDictConclusion");
    }

    /**
     * 测试同步结论字典 - 空列表
     */
    @Test
    public void testSyncDictConclusionWithEmptyList() throws Exception {
        log.info("开始测试: testSyncDictConclusionWithEmptyList");

        String jsonParam = "[]";

        MvcResult result = mockMvc.perform(post("/common/test/sysnDictConclusion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonParam))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testSyncDictConclusionWithEmptyList 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testSyncDictConclusionWithEmptyList");
    }
}
