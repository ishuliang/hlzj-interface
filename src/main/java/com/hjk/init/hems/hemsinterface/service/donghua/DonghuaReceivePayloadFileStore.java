package com.hjk.init.hems.hemsinterface.service.donghua;

import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.DonghuaApiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 接收报文落盘：把第三方推送的原始报文保存到临时目录，并返回其 HTTP 访问地址。
 * <p>目录：{@code hospital.api.receive-temp-dir}（默认 /usr/local/helianHome/staticfiles/donghua/receive），
 * 按 yyyyMMdd 分目录，文件名 {@code HHmmssSSS_体检号.json}；
 * URL：{@code hospital.api.receive-temp-url}（默认 file-url + /staticfiles/donghua/receive）+ /yyyyMMdd/文件名。
 * <p>文件保留 {@code hospital.api.receive-temp-retain-days}（默认 7）天，由定时任务调用 {@link #cleanExpired()} 清理。
 *
 * @author zlp
 */
@Slf4j
@Component("donghuaReceivePayloadFileStore")
public class DonghuaReceivePayloadFileStore {

    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HHmmssSSS");
    private static final long MILLIS_PER_DAY = 24L * 60 * 60 * 1000;

    @Resource
    private DonghuaApiProperties donghuaApiProperties;

    /**
     * 保存原始报文，返回 HTTP 访问地址；保存失败返回 null（不影响主流程）
     *
     * @param payload 原始报文（JSON 字符串）
     * @param hpNo    体检号（用于文件名；解析失败时可为空）
     */
    public String save(String payload, String hpNo) {
        try {
            LocalDateTime now = LocalDateTime.now();
            String day = now.format(DAY_FORMATTER);
            String time = now.format(TIME_FORMATTER);
            String safeHpNo = StrUtil.isBlank(hpNo) ? "unknown" : hpNo.replaceAll("[^0-9A-Za-z_-]", "");
            String fileName = time + "_" + safeHpNo + ".json";

            Path dir = Paths.get(donghuaApiProperties.getReceiveTempDir(), day);
            Files.createDirectories(dir);
            Path file = dir.resolve(fileName);
            Files.write(file, (payload == null ? "" : payload).getBytes(StandardCharsets.UTF_8));

            String url = StrUtil.removeSuffix(donghuaApiProperties.getReceiveTempUrl(), "/")
                    + "/" + day + "/" + fileName;
            log.info("接收报文已保存：{}", url);
            return url;
        } catch (Exception e) {
            log.error("保存接收报文失败", e);
            return null;
        }
    }

    /**
     * 删除超过保留天数的报文文件（并清理空目录），返回删除的文件数
     */
    public int cleanExpired() {
        int deleted = 0;
        Path base = Paths.get(donghuaApiProperties.getReceiveTempDir());
        int retainDays = donghuaApiProperties.getReceiveTempRetainDays();
        if (!Files.exists(base)) {
            return 0;
        }
        long deadline = System.currentTimeMillis() - retainDays * MILLIS_PER_DAY;
        try (Stream<Path> stream = Files.walk(base)) {
            List<Path> expiredFiles = stream
                    .filter(Files::isRegularFile)
                    .filter(path -> lastModified(path) < deadline)
                    .collect(Collectors.toList());
            for (Path file : expiredFiles) {
                try {
                    if (Files.deleteIfExists(file)) {
                        deleted++;
                    }
                } catch (IOException e) {
                    log.warn("删除过期报文失败：{}", file, e);
                }
            }
            deleteEmptyDirs(base);
        } catch (Exception e) {
            log.error("清理接收报文临时文件异常", e);
        }
        log.info("清理接收报文临时文件：目录={}，保留{}天，删除{}个", base, retainDays, deleted);
        return deleted;
    }

    private long lastModified(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (IOException e) {
            return Long.MAX_VALUE;
        }
    }

    private void deleteEmptyDirs(Path base) {
        try (Stream<Path> stream = Files.walk(base)) {
            List<Path> dirs = stream.filter(Files::isDirectory)
                    .filter(path -> !path.equals(base))
                    .sorted(Comparator.reverseOrder())
                    .collect(Collectors.toList());
            for (Path dir : dirs) {
                try (Stream<Path> children = Files.list(dir)) {
                    if (children.findAny().isPresent()) {
                        continue;
                    }
                }
                Files.deleteIfExists(dir);
            }
        } catch (Exception e) {
            log.warn("清理空目录失败：{}", base, e);
        }
    }
}
