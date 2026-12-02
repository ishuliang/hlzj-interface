package com.hjk.znzj.repository.sms;

import com.hjk.znzj.config.sms.SmsProperties;
import com.hjk.znzj.util.integration.StrictJson;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import org.springframework.stereotype.Repository;

@Repository
public class SmsTaskIdStore {
    private final Path file;

    public SmsTaskIdStore(SmsProperties properties) {
        file = Paths.get(properties.getTaskIdFile()).toAbsolutePath().normalize();
        if (file.getParent() == null) {
            throw new IllegalArgumentException("sms.task-id-file 必须指向文件");
        }
    }

    public synchronized void save(String taskId) throws IOException {
        Files.createDirectories(file.getParent());
        String line = StrictJson.MAPPER.writeValueAsString(taskId) + "\n";
        Files.write(file, line.getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE,
                StandardOpenOption.APPEND, StandardOpenOption.SYNC);
    }
}
