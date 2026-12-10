package com.hjk.init.hems.hemsinterface.config;

import com.alibaba.druid.pool.DruidDataSource;
import com.alibaba.druid.spring.boot3.autoconfigure.DruidDataSourceBuilder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@Configuration
@ConditionalOnProperty(prefix = "spring.datasource.sqlserver", name = "enabled", havingValue = "true")
public class SqlServerDataSourceConfig {

    @Bean(name = "sqlServerDataSource", destroyMethod = "close")
    @ConfigurationProperties(prefix = "spring.datasource.sqlserver")
    public DruidDataSource sqlServerDataSource() {
        return DruidDataSourceBuilder.create().build();
    }

    @Bean(name = "sqlServerJdbcTemplate")
    public JdbcTemplate sqlServerJdbcTemplate(@Qualifier("sqlServerDataSource") DataSource sqlServerDataSource) {
        return new JdbcTemplate(sqlServerDataSource);
    }
}
