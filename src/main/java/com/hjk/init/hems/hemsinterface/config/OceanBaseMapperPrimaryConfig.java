package com.hjk.init.hems.hemsinterface.config;

import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.WjViewDangerValueMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * OceanBase Mapper @Primary 委托配置。
 * <p>
 * 使用 {@code @Component}（lite模式）而非 {@code @Configuration}，
 * 避免 CGLIB 增强导致 {@code @Bean} 返回的 MyBatis JDK 代理被二次包装。
 * </p>
 *
 * @author zlp
 * @since 2026-07-22
 */
@Component
@ConditionalOnProperty(name = "hospital.wj.db-type", havingValue = "oceanbase")
public class OceanBaseMapperPrimaryConfig {

    @Resource(name = "oceanBaseExamDataMapper")
    private SyncExamDataMapper oceanBaseExamDataMapper;

    @Resource(name = "oceanBaseWjViewDangerValueMapper")
    private WjViewDangerValueMapper oceanBaseWjViewDangerValueMapper;

    @Bean
    @Primary
    public SyncExamDataMapper syncExamDataMapper() {
        return oceanBaseExamDataMapper;
    }

    @Bean
    @Primary
    public WjViewDangerValueMapper wjViewDangerValueMapper() {
        return oceanBaseWjViewDangerValueMapper;
    }
}
