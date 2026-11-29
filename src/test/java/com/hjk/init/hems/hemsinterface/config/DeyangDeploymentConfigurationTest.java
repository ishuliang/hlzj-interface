package com.hjk.init.hems.hemsinterface.config;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigFileApplicationListener;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class DeyangDeploymentConfigurationTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void packagedDeyangProfileShouldCallTheHospitalReportServer() {
        StandardEnvironment environment = loadConfiguration("classpath:/");

        assertEquals("zhenlang", environment.getProperty("hospital.name"));
        assertEquals("http://192.168.30.99:9000", environment.getProperty("hospital.api.url"));
    }

    @Test
    public void externalProfileShouldOverridePackagedValuesAndKeepOtherDefaults() throws Exception {
        File externalDirectory = temporaryFolder.newFolder("config");
        File externalProfile = new File(externalDirectory, "application-deyangshirenmin.yml");
        Files.write(externalProfile.toPath(),
                "hospital:\n  api:\n    url: http://override.invalid:9000\n"
                        .getBytes(StandardCharsets.UTF_8));

        StandardEnvironment environment = loadConfiguration(
                "classpath:/," + externalDirectory.toURI());

        assertEquals("http://override.invalid:9000", environment.getProperty("hospital.api.url"));
        assertEquals("zhenlang", environment.getProperty("hospital.name"));
    }

    private StandardEnvironment loadConfiguration(String locations) {
        StandardEnvironment environment = new StandardEnvironment();
        environment.setActiveProfiles("deyangshirenmin");
        environment.getPropertySources().addFirst(new MapPropertySource("testLocations",
                Collections.<String, Object>singletonMap("spring.config.location", locations)));
        new ConfigFileApplicationListener().postProcessEnvironment(environment, new SpringApplication());
        return environment;
    }
}
