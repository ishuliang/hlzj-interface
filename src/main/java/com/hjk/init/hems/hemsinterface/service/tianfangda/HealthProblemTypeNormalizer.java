package com.hjk.init.hems.hemsinterface.service.tianfangda;

import java.util.Objects;

/**
 * 天方达体软只接收三个健康问题分类：1=主要，2=次要，3=其他。
 * 库内 4 与 3 都归为其他；空值和其他取值归为次要。
 */
public final class HealthProblemTypeNormalizer {

    private HealthProblemTypeNormalizer() {
    }

    public static Integer normalize(Integer healthProblemType) {
        if (Objects.equals(healthProblemType, 1)) {
            return 1;
        }
        if (Objects.equals(healthProblemType, 3) || Objects.equals(healthProblemType, 4)) {
            return 3;
        }
        return 2;
    }
}
