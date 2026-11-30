package com.hjk.local;

import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityConfiguration;
import com.hjk.init.hems.hemsinterface.config.token.GlobalTokenSecurityConfiguration;
import com.hjk.init.hems.hemsinterface.config.token.IntegrationMethodSecurityConfiguration;
import com.hjk.init.hems.hemsinterface.config.token.TokenAuthenticationConfiguration;
import com.hjk.init.hems.hemsinterface.controller.token.IntegrationTokenController;
import com.hjk.init.hems.hemsinterface.controller.token.test.TokenTestController;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.context.annotation.Import;

/** Minimal application context for local Token testing, without database components. */
@SpringBootConfiguration
@EnableAutoConfiguration(exclude = DataSourceAutoConfiguration.class)
@Import({IntegrationSecurityConfiguration.class, TokenAuthenticationConfiguration.class,
        GlobalTokenSecurityConfiguration.class, IntegrationMethodSecurityConfiguration.class,
        IntegrationTokenController.class, TokenTestController.class})
public class LocalTokenApplication {
}
