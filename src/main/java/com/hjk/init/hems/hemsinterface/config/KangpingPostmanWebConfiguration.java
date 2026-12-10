package com.hjk.init.hems.hemsinterface.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@Profile("shijitan-dev")
@ConditionalOnProperty(name = "shijitan.kangping-postman.enabled", havingValue = "true")
public class KangpingPostmanWebConfiguration implements WebMvcConfigurer {
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/kangping-postman", "/kangping-postman/**")
                .addResourceLocations("classpath:/static/kangping-postman/")
                .setCachePeriod(0);
    }
}
