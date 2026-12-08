package com.hjk.init.hems.hemsinterface.config;

import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties.Direction;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** 仅在世纪坛部署中注册协议、业务端点和数据映射。 */
@Configuration
@Profile({"shijitan", "shijitan-dev"})
public class ShijitanConfiguration {
    @Bean
    @ConfigurationProperties(prefix = "api-security.partners.third-party.outbound")
    public Direction thirdPartyOutboundSettings() {
        return new Direction();
    }
}
