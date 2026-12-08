package com.hjk.init.hems.hemsinterface.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class MapperClasspathContractTest {

    private static final String MAPPER_PACKAGE_PATH =
            "com/hjk/init/hems/hemsinterface/mapper/wj/";

    @Test
    void shouldOnlyKeepDatabaseSpecificSyncMapperContracts() {
        ClassLoader classLoader = getClass().getClassLoader();

        assertNotNull(classLoader.getResource(
                MAPPER_PACKAGE_PATH + "common/SyncExamDataMapper.class"));
        assertNotNull(classLoader.getResource(
                MAPPER_PACKAGE_PATH + "common/WjViewDangerValueMapper.class"));
        assertNull(classLoader.getResource(
                MAPPER_PACKAGE_PATH + "SyncExamDataMapper.class"));
        assertNull(classLoader.getResource(
                MAPPER_PACKAGE_PATH + "WjViewDangerValueMapper.class"));
    }
}
