package com.hjk.znzj.controller.hjk;

import com.hjk.znzj.client.sms.SmsClient;
import com.hjk.znzj.common.Constants;
import com.hjk.znzj.dto.sms.SendSmsRequest;
import com.hjk.znzj.dto.sms.SendSmsResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.AfterClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@RunWith(SpringRunner.class)
@SpringBootTest(properties = {"api-token.enabled=true", "api-security.enabled=false",
        "sms.signature=腾飞科技",
        "api-token.token-service.signing-key=01234567890123456789012345678901",
        "api-token.clients[0].client-id=test", "api-token.clients[0].client-secret=test-secret"})
@AutoConfigureMockMvc
@ContextConfiguration(initializers = HjkControllerTest.TaskFileConfiguration.class)
public class HjkControllerTest {
    private static Path taskFile;

    @Autowired
    private MockMvc mvc;
    @MockBean
    private SmsClient client;

    @Test
    public void allowsSmsStatusCallbackWithoutToken() throws Exception {
        mvc.perform(post(Constants.OPEN_SMS).contentType(MediaType.APPLICATION_XML)
                        .content("<returnsms/>"))
                .andExpect(status().isOk()).andExpect(content().string("1"));
        mvc.perform(get(Constants.OPEN_SMS)).andExpect(status().isUnauthorized());
    }

    @Test
    public void allowsSmsPostWithoutTokenAndReturnsHjkResponse() throws Exception {
        SendSmsResponse response = new SendSmsResponse();
        response.setReturnstatus("Success");
        response.setTaskId("1504080852350206");
        when(client.send(any(SendSmsRequest.class))).thenReturn(response);

        mvc.perform(post(Constants.HJK).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"BusinessMethod\":\"Message\",\"BusinessCode\":\"12345\",\"DepartType\":\"01\","
                                + "\"data\":{\"patientName\":\"体检人名称\","
                                + "\"phone\":\"15802370086\",\"content\":\"请及时完成上报。\"}}"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"code\":\"200\",\"message\":\"成功\",\"alertMsg\":\"\","
                        + "\"rsp\":{\"returnstatus\":\"Success\",\"taskID\":\"1504080852350206\"}}", true));
        ArgumentCaptor<SendSmsRequest> sent = ArgumentCaptor.forClass(SendSmsRequest.class);
        verify(client).send(sent.capture());
        assertThat(sent.getValue().getMobile()).isEqualTo("15802370086");
        assertThat(sent.getValue().getContent()).isEqualTo("请及时完成上报。【腾飞科技】");
        assertThat(sent.getValue().getSendTime()).isNull();
    }

    @Test
    public void returnsBadGatewayWhenSmsPlatformRejectsSend() throws Exception {
        SendSmsResponse response = new SendSmsResponse();
        response.setMessage("账户余额不足");
        when(client.send(any(SendSmsRequest.class))).thenReturn(response);
        byte[] savedTaskIds = Files.readAllBytes(taskFile);

        for (String failedStatus : new String[]{"Fail", "Faild"}) {
            response.setReturnstatus(failedStatus);
            mvc.perform(post(Constants.HJK).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"BusinessMethod\":\"Message\",\"data\":{\"phone\":\"15802370086\","
                                    + "\"content\":\"请及时完成上报。\"}}"))
                    .andExpect(status().isBadGateway())
                    .andExpect(jsonPath("$.code").value("-1"))
                    .andExpect(jsonPath("$.message").value("账户余额不足"))
                    .andExpect(jsonPath("$.rsp.returnstatus").value(failedStatus))
                    .andExpect(jsonPath("$.alertMsg").value(""));
        }
        assertThat(Files.readAllBytes(taskFile)).isEqualTo(savedTaskIds);
    }

    @Test
    public void rejectsInvalidSmsAndKeepsTokenRequiredOnOtherRoutes() throws Exception {
        mvc.perform(post(Constants.HJK).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("BusinessMethod 不能为空"));
        mvc.perform(post(Constants.HJK).header("Authorization", "Bearer invalid token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"BusinessMethod\":\"Other\",\"data\":[{\"recordId\":12345}]}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.message").value("不支持的 BusinessMethod"));
        mvc.perform(post(Constants.HJK).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"BusinessMethod\":\"Message\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("400"));
        mvc.perform(post(Constants.HJK).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"BusinessMethod\":\"Message\",\"data\":{\"phone\":[\"15802370086\"]}}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("400"));
        mvc.perform(post(Constants.HJK).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("{\"code\":\"400\",\"message\":\"请求体必须是有效的 JSON 对象\","
                        + "\"rsp\":\"\",\"alertMsg\":\"\"}", true));
        mvc.perform(get(Constants.HJK)).andExpect(status().isUnauthorized());
        mvc.perform(post("/HLOpenApi/Other")).andExpect(status().isUnauthorized());
        verifyZeroInteractions(client);
    }

    @AfterClass
    public static void deleteTaskFile() throws IOException {
        if (taskFile != null) {
            Files.deleteIfExists(taskFile);
        }
    }

    public static class TaskFileConfiguration implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        @Override
        public void initialize(ConfigurableApplicationContext context) {
            try {
                taskFile = Files.createTempFile("sms-task-ids-", ".jsonl");
            } catch (IOException failure) {
                throw new IllegalStateException(failure);
            }
            TestPropertyValues.of("sms.task-id-file=" + taskFile).applyTo(context);
        }
    }
}
