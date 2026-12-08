package com.hjk.init.hems.hemsinterface.service.common.ocr;

import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrImagePayload;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URL;
import java.util.Base64;

@Slf4j
@Service
public class OcrImagePayloadService {

    public OcrImagePayload fromUrl(String imageUrl, String imageMode, long maxImageBytes) {
        OcrImagePayload payload = new OcrImagePayload();
        if (StrUtil.isBlank(imageUrl)) {
            log.warn("OCR图片载荷跳过，reason=IMAGE_URL_EMPTY");
            return payload;
        }
        log.info("OCR图片载荷开始，imageMode={}，imageUrl={}，maxImageBytes={}", imageMode, imageUrl, maxImageBytes);
        if ("url".equalsIgnoreCase(imageMode)) {
            payload.setImageUrl(imageUrl);
            payload.setBytes(0L);
            log.info("OCR图片载荷完成，imageMode=url，imageUrl={}，bytes=0", imageUrl);
            return payload;
        }
        try (InputStream inputStream = new URL(imageUrl).openStream()) {
            byte[] bytes = IOUtils.toByteArray(inputStream);
            if (maxImageBytes > 0 && bytes.length > maxImageBytes) {
                log.warn("OCR图片超过大小限制，imageUrl={}，bytes={}，maxImageBytes={}", imageUrl, bytes.length, maxImageBytes);
                return payload;
            }
            payload.setMimeType(resolveMimeType(imageUrl));
            payload.setBytes(bytes.length);
            payload.setImageUrl("data:" + payload.getMimeType() + ";base64,"
                    + Base64.getEncoder().encodeToString(bytes));
            log.info("OCR图片载荷完成，imageMode=base64，imageUrl={}，mimeType={}，bytes={}",
                    imageUrl, payload.getMimeType(), payload.getBytes());
            return payload;
        } catch (Exception e) {
            log.error("OCR图片下载失败，imageUrl={}，reason={}", imageUrl, e.getClass().getSimpleName());
            return payload;
        }
    }

    private String resolveMimeType(String imageUrl) {
        String lower = imageUrl.toLowerCase();
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/jpeg";
    }
}
