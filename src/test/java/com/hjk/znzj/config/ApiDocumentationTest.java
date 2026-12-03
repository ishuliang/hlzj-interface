package com.hjk.znzj.config;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@RunWith(SpringRunner.class)
@SpringBootTest(properties = {"api-docs.enabled=true", "api-token.enabled=true", "api-security.enabled=false",
        "api-token.token-service.signing-key=01234567890123456789012345678901"})
@AutoConfigureMockMvc
public class ApiDocumentationTest {
    @Autowired
    private MockMvc mvc;

    @Test
    public void servesUiAndBusinessSchemasWithoutToken() throws Exception {
        String html = mvc.perform(get("/doc.html")).andExpect(status().isOk())
                .andExpect(content().string(containsString("webjars/")))
                .andReturn().getResponse().getContentAsString();
        Matcher assets = Pattern.compile("(?:src|href)=[\"']?(webjars/[^\\s\"'>]+)").matcher(html);
        org.assertj.core.api.Assertions.assertThat(assets.find()).isTrue();
        assets.reset();
        while (assets.find()) {
            String path = assets.group(1);
            mvc.perform(get(path.startsWith("/") ? path : "/" + path)).andExpect(status().isOk());
        }
        mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk())
                .andExpect(jsonPath("$.urls[0].url").value("/v3/api-docs/business"));
        mvc.perform(get("/v3/api-docs/business"))
                // JSON 使用 UTF-8；旧版 MockMvc 对未声明 charset 的响应默认按 ISO-8859-1 解码。
                .andDo(result -> result.getResponse().setCharacterEncoding("UTF-8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").value("3.0.1"))
                .andExpect(jsonPath("$.paths['/HLOpenApi/Hjk'].post.summary").exists())
                .andExpect(jsonPath("$.paths['/HLOpenApi/Hjk'].post.requestBody.content['application/json'].schema['$ref']")
                        .value("#/components/schemas/BusinessRequestDocumentation"))
                .andExpect(jsonPath("$.components.schemas.BusinessRequestDocumentation.oneOf[0]['$ref']")
                        .value("#/components/schemas/MessageRequestDocumentation"))
                .andExpect(jsonPath("$.components.schemas.BusinessRequestDocumentation.discriminator.propertyName")
                        .value("BusinessMethod"))
                .andExpect(jsonPath("$.components.schemas.BusinessRequestDocumentation.discriminator.mapping.Message")
                        .value("#/components/schemas/MessageRequestDocumentation"))
                .andExpect(jsonPath("$.components.schemas.MessageRequestDocumentation.properties.BusinessMethod.enum[0]")
                        .value("Message"))
                .andExpect(jsonPath("$.components.schemas.MessageRequestDocumentation.properties.data['$ref']")
                        .value("#/components/schemas/MessageData"))
                .andExpect(jsonPath("$.components.schemas.MessageData.required").value(org.hamcrest.Matchers.hasItems("phone", "content")))
                .andExpect(jsonPath("$.paths['/HLOpenApi/Hjk'].post.requestBody.content['application/json'].examples.Message.value.BusinessMethod")
                        .value("Message"))
                .andExpect(jsonPath("$.paths['/HLOpenApi/OpenSms'].post.requestBody.content['application/xml']").exists())
                .andExpect(jsonPath("$.paths['/HLOpenApi/OpenSms'].post.requestBody.content['application/xml'].schema['$ref']")
                        .value("#/components/schemas/SmsStatusCallback"))
                .andExpect(jsonPath("$.components.schemas.SmsStatusCallback.xml.name").value("returnsms"))
                .andExpect(jsonPath("$.components.schemas.SmsStatusCallback.properties.statusbox.items['$ref']")
                        .value("#/components/schemas/SmsStatusReport"))
                .andExpect(jsonPath("$.components.schemas.SmsStatusReport.properties.length()").value(6))
                .andExpect(jsonPath("$.components.schemas.SmsStatusReport.properties.mobile.description").value("对应的手机号码"))
                .andExpect(jsonPath("$.components.schemas.SmsStatusReport.properties.status.description")
                        .value("状态报告：10 表示发送成功，20 表示发送失败"))
                .andExpect(jsonPath("$.paths['/api/auth/token'].post.requestBody.content['application/json'].schema['$ref']")
                        .value("#/components/schemas/TokenRequest"))
                .andExpect(jsonPath("$.components.schemas.TokenRequest.properties.client_id").exists())
                .andExpect(jsonPath("$.paths", not(hasKey("/api/token/test/expiry"))))
                .andExpect(jsonPath("$.components.securitySchemes.BearerToken.scheme").value("bearer"));
        mvc.perform(get("/business/requires-token")).andExpect(status().isUnauthorized());
    }
}
