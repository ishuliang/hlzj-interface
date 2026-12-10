package com.hjk.init.hems.hemsinterface.controller.kangping;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityConfiguration;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.config.token.GlobalTokenSecurityConfiguration;
import com.hjk.init.hems.hemsinterface.config.token.IntegrationMethodSecurityConfiguration;
import com.hjk.init.hems.hemsinterface.config.token.TokenAuthenticationConfiguration;
import com.hjk.init.hems.hemsinterface.service.crypto.EnvelopeService;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.KpDangerValueService;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.KpGeneralExamDataService;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.KpReportDataService;
import java.nio.charset.StandardCharsets;
import javax.servlet.Filter;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;
import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@RunWith(Parameterized.class)
public class KpGeneralSecurityTest {
    @Parameterized.Parameters(name = "{0}")
    public static String[] profiles() {
        return new String[] {"shijitan", "shijitan-dev"};
    }

    @Parameterized.Parameter
    public String profile;

    private static final String PATH = "/weining/general/sync/report";
    private static final String TOKEN = "test-general-token-012345678901234567890";
    private static final String OTHER_TOKEN = "test-other-token-012345678901234567890";

    @Test
    public void generalRoutesRequireTokenAndPostUsesEncryptedJson() throws Exception {
        try (AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext()) {
            context.setServletContext(new MockServletContext());
            context.getEnvironment().setActiveProfiles(profile);
            new YamlPropertySourceLoader().load(profile, new ClassPathResource("application-" + profile + ".yml"))
                    .forEach(context.getEnvironment().getPropertySources()::addLast);
            TestPropertyValues.of(
                    "api-token.enabled=true",
                    "api-token.inbound.mainExam.required=false",
                    "api-token.test-tokens-enabled=true",
                    "api-token.token-service.signing-key=01234567890123456789012345678901",
                    "api-token.clients[0].client-id=main-exam",
                    "api-token.clients[0].client-secret=test-secret",
                    "api-token.clients[0].permissions[0]=hl",
                    "api-token.clients[0].test-token=" + TOKEN,
                    "api-token.clients[1].client-id=third-party",
                    "api-token.clients[1].client-secret=test-secret",
                    "api-token.clients[1].permissions[0]=thirdParty",
                    "api-token.clients[1].test-token=" + OTHER_TOKEN,
                    "api-token.outbound.thirdParty.enabled=false",
                    "api-security.partners.mainExam.inbound.crypto.key-hex=0123456789abcdef0123456789abcdef")
                    .applyTo(context);
            KpGeneralExamDataService exam = mock(KpGeneralExamDataService.class);
            context.addBeanFactoryPostProcessor(factory -> {
                factory.registerSingleton("examDataService", exam);
                factory.registerSingleton("reportDataService", mock(KpReportDataService.class));
                factory.registerSingleton("dangerValueService", mock(KpDangerValueService.class));
            });
            context.register(WebConfiguration.class, KpGeneralController.class,
                    GlobalTokenSecurityConfiguration.class, TokenAuthenticationConfiguration.class,
                    IntegrationMethodSecurityConfiguration.class, IntegrationSecurityConfiguration.class);
            context.refresh();
            MockMvc mvc = MockMvcBuilders.webAppContextSetup(context)
                    .addFilters(context.getBean("springSecurityFilterChain", Filter.class),
                            context.getBean("integrationSecurityFilterRegistration",
                                    org.springframework.boot.web.servlet.FilterRegistrationBean.class).getFilter())
                    .build();

            EnvelopeService envelopes = context.getBean(EnvelopeService.class);
            SecurityRegistry registry = context.getBean(SecurityRegistry.class);
            byte[] request = envelopes.encryptMockRequest(registry.policy("mainExam", true),
                    "{\"patientCode\":\"P001\"}".getBytes(StandardCharsets.UTF_8));

            mvc.perform(get(PATH).param("patientCode", "P001")).andExpect(status().isUnauthorized());
            mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(request))
                    .andExpect(status().isUnauthorized());
            mvc.perform(get(PATH).param("patientCode", "P001").header("Authorization", "Bearer " + OTHER_TOKEN))
                    .andExpect(status().isForbidden());
            mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(request)
                            .header("Authorization", "Bearer " + OTHER_TOKEN))
                    .andExpect(status().isForbidden());
            mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("{}")
                            .header("Authorization", "Bearer " + TOKEN))
                    .andExpect(status().isBadRequest());
            verifyZeroInteractions(exam);

            byte[] response = mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(request)
                            .header("Authorization", "Bearer " + TOKEN))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.ciphertext").exists())
                    .andReturn().getResponse().getContentAsByteArray();
            byte[] plain = envelopes.decryptMock(registry.policy("mainExam", true), response);
            assertThat(new ObjectMapper().readTree(plain).path("code").asInt()).isEqualTo(200);
            verify(exam).syncGeneralReport("P001");
        }
    }

    @EnableWebMvc
    static class WebConfiguration {
    }
}
