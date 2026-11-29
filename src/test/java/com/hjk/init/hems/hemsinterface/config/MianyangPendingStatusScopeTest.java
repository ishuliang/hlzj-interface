package com.hjk.init.hems.hemsinterface.config;

import com.hjk.init.hems.hemsinterface.controller.common.MianyangPendingStatusController;
import com.hjk.init.hems.hemsinterface.mapper.tr.MianyangPendingStatusMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.MianyangPendingStatusSourceMapper;
import com.hjk.init.hems.hemsinterface.service.common.MianyangPendingStatusClient;
import com.hjk.init.hems.hemsinterface.service.common.MianyangPendingStatusService;
import org.junit.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class MianyangPendingStatusScopeTest {
    @Test
    public void onlyMianyangSourceRegistersFeatureAndNeverRunsOnCallerThread() {
        assertScope("common", "true", "hems_myzx", true);
        assertScope("common", "true", "HEMS_MyZx", true);
        assertScope("common", "true", "hems_hxyy", false);
        assertScope("common", "true", "hems_myzx_other", false);
        assertScope("zhenlang", "true", "hems_myzx", false);
        assertScope("common", "false", "hems_myzx", false);
        assertScope("common", "true", "", false);
    }

    private void assertScope(String hospital, String enabled, String database, boolean exists) {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            Map<String, Object> properties = new HashMap<>();
            properties.put("hospital.name", hospital);
            properties.put("spring.datasource.wj.enabled", enabled);
            properties.put("spring.datasource.wj.url", "jdbc:sqlserver://127.0.0.1:1433;DatabaseName=" + database);
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("scope", properties));
            context.getBeanFactory().registerSingleton("mapper", mock(MianyangPendingStatusMapper.class));
            context.getBeanFactory().registerSingleton("sourceMapper", mock(MianyangPendingStatusSourceMapper.class));
            context.register(MianyangPendingStatusConfig.class, MianyangPendingStatusClient.class,
                    MianyangPendingStatusService.class, MianyangPendingStatusController.class);
            context.refresh();
            assertEquals(exists, context.containsBean("mianyangPendingStatusService"));
            assertEquals(exists, context.containsBean("mianyangPendingStatusController"));
            assertEquals(exists, context.containsBean("mianyangPendingStatusExecutor"));
            if (exists) {
                ThreadPoolTaskExecutor executor = context.getBean("mianyangPendingStatusExecutor", ThreadPoolTaskExecutor.class);
                assertTrue(executor.getThreadPoolExecutor().getRejectedExecutionHandler() instanceof ThreadPoolExecutor.AbortPolicy);
                verifyZeroInteractions(context.getBean(MianyangPendingStatusMapper.class));
            }
        }
    }
}
