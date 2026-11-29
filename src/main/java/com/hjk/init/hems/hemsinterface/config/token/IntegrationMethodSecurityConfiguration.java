package com.hjk.init.hems.hemsinterface.config.token;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;

@Configuration
@ConditionalOnProperty(name = "integration-security.enabled", havingValue = "true")
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class IntegrationMethodSecurityConfiguration {
}
