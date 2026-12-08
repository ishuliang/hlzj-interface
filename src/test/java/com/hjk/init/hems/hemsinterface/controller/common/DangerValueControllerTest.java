package com.hjk.init.hems.hemsinterface.controller.common;

import lombok.extern.slf4j.Slf4j;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DangerValueController 集成测试
 *
 * 测试危急值同步接口
 */
@RunWith(SpringRunner.class)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Slf4j
@Transactional("trTransactionManager")
public class DangerValueControllerTest {

    @Autowired
    private MockMvc mockMvc;

    /**
     * 测试同步危急值接口
     */
    @Test
    public void testGetAndSaveDangerValue() throws Exception {
        log.info("开始测试: testGetAndSaveDangerValue");

        String jsonParam = "{\"idPatient\":2,\"patientThirdCode\":\"102412240012\"}";

        MvcResult result = mockMvc.perform(post("/common/dangerValue/getAndSaveDangerValue")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonParam))
                .andExpect(status().isOk())
                .andReturn();

        log.info("testGetAndSaveDangerValue 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testGetAndSaveDangerValue");
    }

    /**
     * 测试同步危急值接口 - 空patientThirdCode
     */
    @Test
    public void testGetAndSaveDangerValueWithNullPatientCode() throws Exception {
        log.info("开始测试: testGetAndSaveDangerValueWithNullPatientCode");

        String jsonParam = "{\"idPatient\":1,\"patientThirdCode\":null}";

        MvcResult result = mockMvc.perform(post("/common/dangerValue/getAndSaveDangerValue")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonParam))
                .andExpect(status().is(400))
                .andReturn();

        log.info("testGetAndSaveDangerValueWithNullPatientCode 响应: {}", result.getResponse().getContentAsString());
        log.info("完成测试: testGetAndSaveDangerValueWithNullPatientCode");
    }


}
