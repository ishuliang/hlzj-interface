package com.hjk.init.hems.hemsinterface;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.validation.annotation.Validated;
import tk.mybatis.spring.annotation.MapperScan;

import java.util.Arrays;

@Slf4j
@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class, SecurityAutoConfiguration.class,
        UserDetailsServiceAutoConfiguration.class})
@Validated
@MapperScan(basePackages = "com.hjk.init.**.mapper.**")
public class HemsInterfaceApplication implements EnvironmentAware {

    public static void main(String[] args) {
        SpringApplication.run(HemsInterfaceApplication.class, args);
    }

    /**
     * Set the {@code Environment} that this component runs in.
     *
     * @param environment
     */
    @Override
    public void setEnvironment(Environment environment) {
        //打印当前环境
        log.info("当前环境：{}", Arrays.toString(environment.getActiveProfiles()));
    }
}
