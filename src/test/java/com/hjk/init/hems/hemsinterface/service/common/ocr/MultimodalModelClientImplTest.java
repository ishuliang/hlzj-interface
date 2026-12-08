package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;
import com.hjk.init.hems.hemsinterface.service.common.ocr.impl.MultimodalModelClientImpl;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MultimodalModelClientImplTest {

    @Test
    public void shouldBuildOpenAiCompatibleRequestBodyWithoutApiKey() {
        MultimodalModelClientImpl client = new MultimodalModelClientImpl();
        OcrModelRequest request = request();

        String body = client.buildRequestBody(request);

        assertTrue(body.contains("\"model\":\"Qwen/Qwen3.5-27B-3\""));
        assertTrue(body.contains("\"stream\":false"));
        assertTrue(body.contains("\"max_tokens\":1024"));
        assertTrue(body.contains("\"type\":\"text\""));
        assertTrue(body.contains("\"type\":\"image_url\""));
        assertTrue(body.contains("data:image/jpeg;base64,abc"));
        assertFalse(body.contains("Bearer"));
        assertFalse(body.contains("secret"));
    }

    @Test
    public void shouldEscapeSpecialCharactersInRequestBody() {
        MultimodalModelClientImpl client = new MultimodalModelClientImpl();
        OcrModelRequest request = request();
        request.setPrompt("请抽取\"T值\"\nsummary=a\\b");
        request.setImageUrl("http://example.com/a\"b.jpg?token=x\\y");

        String body = client.buildRequestBody(request);
        JSONObject root = JSON.parseObject(body);
        JSONObject message = root.getJSONArray("messages").getJSONObject(0);
        String prompt = message.getJSONArray("content").getJSONObject(0).getString("text");
        String imageUrl = message.getJSONArray("content").getJSONObject(1)
                .getJSONObject("image_url").getString("url");

        assertEquals("请抽取\"T值\"\nsummary=a\\b", prompt);
        assertEquals("http://example.com/a\"b.jpg?token=x\\y", imageUrl);
    }

    @Test
    public void shouldParseJsonFromModelResponse() {
        MultimodalModelClientImpl client = new MultimodalModelClientImpl();
        String response = "{\"choices\":[{\"message\":{\"content\":\"{\\\"matched\\\":true,\\\"confidence\\\":0.9}\"}}]}";

        OcrModelResult result = client.parseResponse(response);

        assertTrue(result.getMatched());
        assertEquals(0.9D, result.getConfidence(), 0.001D);
    }

    @Test
    public void shouldParseMarkdownWrappedJsonFromModelResponse() {
        MultimodalModelClientImpl client = new MultimodalModelClientImpl();
        String response = "{\"choices\":[{\"message\":{\"content\":\"```json\\n{\\\"matched\\\":true,\\\"confidence\\\":0.8}\\n```\"}}]}";

        OcrModelResult result = client.parseResponse(response);

        assertTrue(result.getMatched());
        assertEquals(0.8D, result.getConfidence(), 0.001D);
    }

    @Test
    public void shouldReturnUnmatchedForInvalidJson() {
        MultimodalModelClientImpl client = new MultimodalModelClientImpl();

        OcrModelResult result = client.parseResponse("not json");

        assertFalse(Boolean.TRUE.equals(result.getMatched()));
        assertEquals(0D, result.getConfidence(), 0.001D);
    }

    private OcrModelRequest request() {
        OcrModelRequest request = new OcrModelRequest();
        request.setPrompt("只返回JSON");
        request.setImageUrl("data:image/jpeg;base64,abc");
        request.setModelName("Qwen/Qwen3.5-27B-3");
        request.setMaxTokens(1024);
        return request;
    }
}
