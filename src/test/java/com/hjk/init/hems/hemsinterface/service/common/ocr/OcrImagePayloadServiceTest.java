package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrImagePayload;
import org.junit.Test;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class OcrImagePayloadServiceTest {

    @Test
    public void urlModeShouldReturnOriginalUrl() {
        OcrImagePayloadService service = new OcrImagePayloadService();

        OcrImagePayload payload = service.fromUrl("http://example.com/a.jpg", "url", 1024);

        assertEquals("http://example.com/a.jpg", payload.getImageUrl());
        assertEquals(0L, payload.getBytes());
    }

    @Test
    public void base64ModeShouldRejectBlankUrl() {
        OcrImagePayloadService service = new OcrImagePayloadService();

        OcrImagePayload payload = service.fromUrl("", "base64", 1024);

        assertTrue(payload.getImageUrl() == null || payload.getImageUrl().isEmpty());
    }

    @Test
    public void base64ModeShouldConvertLocalImageUrl() throws Exception {
        File image = File.createTempFile("ocr-image-", ".png");
        image.deleteOnExit();
        try (FileOutputStream outputStream = new FileOutputStream(image)) {
            outputStream.write(new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47});
        }
        OcrImagePayloadService service = new OcrImagePayloadService();

        OcrImagePayload payload = service.fromUrl(image.toURI().toURL().toString(), "base64", 1024);

        assertTrue(payload.getImageUrl().startsWith("data:image/png;base64,"));
        assertEquals("image/png", payload.getMimeType());
        assertEquals(4L, payload.getBytes());
    }

    @Test
    public void base64ModeShouldRejectOversizedImage() throws Exception {
        File image = File.createTempFile("ocr-image-large-", ".jpg");
        image.deleteOnExit();
        try (FileOutputStream outputStream = new FileOutputStream(image)) {
            outputStream.write(new byte[]{1, 2, 3, 4});
        }
        OcrImagePayloadService service = new OcrImagePayloadService();

        OcrImagePayload payload = service.fromUrl(image.toURI().toURL().toString(), "base64", 3);

        assertTrue(payload.getImageUrl() == null || payload.getImageUrl().isEmpty());
    }
}
