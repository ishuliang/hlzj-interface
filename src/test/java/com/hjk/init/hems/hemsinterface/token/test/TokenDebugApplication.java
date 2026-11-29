package com.hjk.init.hems.hemsinterface.token.test;

import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.config.token.GlobalTokenSecurityConfiguration;
import com.hjk.init.hems.hemsinterface.config.token.IntegrationMethodSecurityConfiguration;
import com.hjk.init.hems.hemsinterface.config.token.TokenAuthenticationConfiguration;
import com.hjk.init.hems.hemsinterface.controller.token.IntegrationTokenController;
import com.hjk.init.hems.hemsinterface.controller.token.test.TokenTestController;
import java.util.Collections;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.context.PropertyPlaceholderAutoConfiguration;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.DispatcherServletAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.ServletWebServerFactoryAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** Local Token debugging entry point; intentionally has no component scan or global auto-configuration. */
@Configuration
@EnableConfigurationProperties(IntegrationSecurityProperties.class)
@ImportAutoConfiguration({PropertyPlaceholderAutoConfiguration.class, ServletWebServerFactoryAutoConfiguration.class,
        DispatcherServletAutoConfiguration.class, JacksonAutoConfiguration.class,
        HttpMessageConvertersAutoConfiguration.class, WebMvcAutoConfiguration.class,
        ValidationAutoConfiguration.class, SecurityFilterAutoConfiguration.class})
@Import({GlobalTokenSecurityConfiguration.class, IntegrationMethodSecurityConfiguration.class,
        TokenAuthenticationConfiguration.class, IntegrationTokenController.class, TokenTestController.class})
public class TokenDebugApplication {
    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(TokenDebugApplication.class);
        // Use a separate config name so application.yml cannot activate the hospital profile.
        application.setDefaultProperties(Collections.singletonMap("spring.config.name", "token-debug"));
        application.setAdditionalProfiles("token-debug");
        application.run(args);
    }

    @Bean
    public SecurityRegistry tokenDebugRegistry(IntegrationSecurityProperties properties) {
        return new SecurityRegistry(properties);
    }
}
