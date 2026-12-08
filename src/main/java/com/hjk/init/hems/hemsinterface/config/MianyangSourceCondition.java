package com.hjk.init.hems.hemsinterface.config;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

/** 复用已配置的绵阳体软库身份；不为通用医院新增全局开关。 */
public class MianyangSourceCondition implements Condition {
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        if (!"common".equals(context.getEnvironment().getProperty("hospital.name"))
                || !Boolean.parseBoolean(context.getEnvironment().getProperty("spring.datasource.wj.enabled", "true"))) {
            return false;
        }
        String url = context.getEnvironment().getProperty("spring.datasource.wj.url", "");
        if (!url.startsWith("jdbc:sqlserver://")) {
            return false;
        }
        for (String property : url.split(";")) {
            String[] pair = property.split("=", 2);
            if (pair.length == 2 && "databaseName".equalsIgnoreCase(pair[0].trim())) {
                return "hems_myzx".equalsIgnoreCase(pair[1].trim());
            }
        }
        return false;
    }
}
