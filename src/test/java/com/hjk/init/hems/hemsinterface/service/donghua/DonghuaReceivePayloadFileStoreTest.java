package com.hjk.init.hems.hemsinterface.service.donghua;

import com.hjk.init.hems.hemsinterface.domain.bo.donghua.DonghuaApiProperties;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * 接收报文落盘组件单测：save() 写文件并返回 HTTP 地址；cleanExpired() 按保留天数清理
 */
public class DonghuaReceivePayloadFileStoreTest {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");

    private DonghuaReceivePayloadFileStore store;
    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("donghua-receive-test");
        DonghuaApiProperties props = new DonghuaApiProperties();
        setField(props, "receiveTempDir", tempDir.toString());
        setField(props, "receiveTempUrl", "http://test-host/staticfiles/donghua/receive");
        setField(props, "receiveTempRetainDays", 7);

        store = new DonghuaReceivePayloadFileStore();
        setField(store, "donghuaApiProperties", props);
    }

    @After
    public void tearDown() throws Exception {
        if (tempDir != null && Files.exists(tempDir)) {
            try (Stream<Path> stream = Files.walk(tempDir)) {
                stream.sorted(Comparator.reverseOrder()).forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (Exception ignore) {
                    }
                });
            }
        }
    }

    @Test
    public void saveShouldWriteFileAndReturnHttpUrl() throws Exception {
        String payload = "{\"HPNo\":\"1100133214\",\"name\":\"测试主检\"}";
        String url = store.save(payload, "1100133214");

        Assert.assertNotNull(url);
        Assert.assertTrue("URL 前缀", url.startsWith("http://test-host/staticfiles/donghua/receive/"));
        Assert.assertTrue("文件名含体检号", url.endsWith("_1100133214.json"));

        // 依据 URL 反推本地路径并校验内容
        String relative = url.substring("http://test-host/staticfiles/donghua/receive/".length());
        Path file = tempDir.resolve(relative);
        Assert.assertTrue("文件已落盘", Files.exists(file));
        Assert.assertEquals(payload, new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
    }

    @Test
    public void saveShouldUseUnknownWhenHpNoBlank() {
        String url = store.save("{\"bad\":true}", null);
        Assert.assertNotNull(url);
        Assert.assertTrue("体检号为空时文件名用 unknown", url.endsWith("_unknown.json"));
    }

    @Test
    public void cleanExpiredShouldDeleteOnlyExpiredFiles() throws Exception {
        // 过期文件（8 天前）
        Path oldDayDir = Files.createDirectories(tempDir.resolve("20200101"));
        Path oldFile = oldDayDir.resolve("000000000_old.json");
        Files.write(oldFile, "old".getBytes(StandardCharsets.UTF_8));
        Files.setLastModifiedTime(oldFile,
                FileTime.fromMillis(System.currentTimeMillis() - 8L * 24 * 3600 * 1000));

        // 新文件（保留期内）
        String freshUrl = store.save("{\"HPNo\":\"1\"}", "1");
        Path freshFile = tempDir.resolve(freshUrl.substring("http://test-host/staticfiles/donghua/receive/".length()));

        int deleted = store.cleanExpired();

        Assert.assertTrue("应删除过期文件", deleted >= 1);
        Assert.assertFalse("过期文件已删除", Files.exists(oldFile));
        Assert.assertTrue("保留期内文件不受影响", Files.exists(freshFile));
        Assert.assertTrue("文件名按日期目录组织", freshUrl.contains("/" + LocalDateTime.now().format(DAY) + "/"));
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
