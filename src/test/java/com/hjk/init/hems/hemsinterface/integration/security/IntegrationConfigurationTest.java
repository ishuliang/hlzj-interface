package com.hjk.init.hems.hemsinterface.integration.security;

import com.hjk.init.hems.hemsinterface.client.integration.PartnerClientFactory;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityConfiguration;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.controller.token.IntegrationTokenController;
import org.junit.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import static org.assertj.core.api.Assertions.assertThat;

public class IntegrationConfigurationTest {
    @Test
    public void bindsDeliveredYamlWithBothPartnerNamesAndAllSwitchesDisabledWithoutSecrets() throws Exception {
        org.springframework.core.env.StandardEnvironment environment = new org.springframework.core.env.StandardEnvironment();
        java.util.Map<String, Object> values = new java.util.HashMap<>();
        values.put("INTEGRATION_SECURITY_ENVIRONMENT", "test");
        environment.getPropertySources().addFirst(new org.springframework.core.env.MapPropertySource("test", values));
        org.springframework.boot.env.YamlPropertySourceLoader loader = new org.springframework.boot.env.YamlPropertySourceLoader();
        for (org.springframework.core.env.PropertySource<?> source : loader.load("security",
                new org.springframework.core.io.FileSystemResource("src/main/resources/application-integration-security.yml"))) {
            environment.getPropertySources().addLast(source);
        }
        IntegrationSecurityProperties properties = org.springframework.boot.context.properties.bind.Binder.get(environment)
                .bind("integration-security", org.springframework.boot.context.properties.bind.Bindable.of(IntegrationSecurityProperties.class)).get();
        SecurityRegistry registry = new SecurityRegistry(properties);
        assertThat(registry.policy("mainExam", true).isTokenEnabled()).isFalse();
        assertThat(registry.policy("thirdParty", false).isCryptoEnabled()).isFalse();
        assertThat(properties.getRoutes()).hasSize(2);
    }

    @Test
    public void globalSwitchOffStartsWithoutCredentials() {
        AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.getEnvironment().getPropertySources().addFirst(new org.springframework.core.env.MapPropertySource("test",
                new java.util.HashMap<String, Object>() {{
                    put("integration-security.enabled", "false");
                    put("integration-security.environment", "test");
                }}));
        context.register(WebConfiguration.class);
        try {
            context.refresh();
            assertThat(context.getBeansOfType(IntegrationTokenController.class)).isEmpty();
            assertThat(context.getBeansOfType(PartnerClientFactory.class)).isEmpty();
        } finally { context.close(); }
    }

    @Configuration @EnableWebMvc
    @Import({IntegrationSecurityConfiguration.class, IntegrationTokenController.class,
            com.hjk.init.hems.hemsinterface.config.token.TokenAuthenticationConfiguration.class,
            com.hjk.init.hems.hemsinterface.config.token.GlobalTokenSecurityConfiguration.class})
    public static class WebConfiguration { }
}
