package com.hjk.init.hems.hemsinterface.controller.tiaoding;

import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.ExaminationFormImportBO;
import com.hjk.init.hems.hemsinterface.service.tiaoding.ExamDataService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;


@ExtendWith(SpringExtension.class)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("tiaodingdev")
@Slf4j
//@Transactional("trTransactionManager")
public class TestControllerTest {

    @Resource
    private ExamDataService examDataService;

    @Test
    void syncReportList() {

        String filePath = "E:\\helian-project-bak\\interface\\src\\main\\resources\\json";

        Path path = Paths.get(filePath);

        if (!Files.exists(path) || !Files.isDirectory(path)) {
            log.error("目录不存在");
            return;
        }
        List<Path> jsonFiles = null;
        try {
            jsonFiles = Files.list(path).filter(f -> f.toString().endsWith(".json")).collect(Collectors.toList());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        for (Path jsonFile : jsonFiles) {
            String content = null;
            try {
                content = new String(Files.readAllBytes(jsonFile), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            ExaminationFormImportBO examinationFormImportBO = JSON.parseObject(content, ExaminationFormImportBO.class);
            try {
                examDataService.exportData(examinationFormImportBO);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
    }
}
