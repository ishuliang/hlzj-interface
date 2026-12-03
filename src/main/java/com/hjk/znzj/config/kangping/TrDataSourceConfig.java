package com.hjk.znzj.config.kangping;

import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import tk.mybatis.spring.annotation.MapperScan;

/** 保留原项目 tr 数据源、Mapper 路径及 Bean 名，方便后续合并。 */
@Configuration
@EnableTransactionManagement
@ConditionalOnProperty(name = "kangping.data-entry.enabled", havingValue = "true")
@MapperScan(basePackages = "com.hjk.znzj.mapper.tr", sqlSessionFactoryRef = "trSqlSessionFactory")
public class TrDataSourceConfig {
    @Bean
    @ConfigurationProperties(prefix = "spring.datasource.tr")
    public DataSourceProperties trDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean(name = "trDatasource", destroyMethod = "close")
    public com.zaxxer.hikari.HikariDataSource trDatasource(
            @Qualifier("trDataSourceProperties") DataSourceProperties properties) {
        if (properties.getUrl() == null || properties.getUrl().trim().isEmpty()) {
            throw new IllegalStateException("启用康平入库前必须配置 spring.datasource.tr.url");
        }
        return properties.initializeDataSourceBuilder().type(com.zaxxer.hikari.HikariDataSource.class).build();
    }

    @Bean(name = "trSqlSessionFactory")
    public SqlSessionFactory trSqlSessionFactory(@Qualifier("trDatasource") DataSource dataSource) throws Exception {
        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setMapperLocations(new PathMatchingResourcePatternResolver()
                .getResources("classpath*:/mapper/tr/**/*.xml"));
        return factory.getObject();
    }

    @Bean(name = "trTransactionManager")
    public DataSourceTransactionManager trTransactionManager(@Qualifier("trDatasource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}
