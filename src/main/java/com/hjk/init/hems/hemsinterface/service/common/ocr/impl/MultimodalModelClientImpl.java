package com.hjk.init.hems.hemsinterface.service.common.ocr.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;
import com.hjk.init.hems.hemsinterface.service.common.ocr.MultimodalModelClient;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

@Slf4j
@Service
public class MultimodalModelClientImpl implements MultimodalModelClient {

    @Value("${hems.ocr.model-url:}")
    private String modelUrl;
    @Value("${hems.ocr.api-key:}")
    private String apiKey;
    @Value("${hems.ocr.timeout-ms:30000}")
    private Integer timeoutMs;

    @Override
    public OcrModelResult extract(OcrModelRequest request) {
        if (request == null || StrUtil.isBlank(modelUrl) || StrUtil.isBlank(apiKey)) {
            log.warn("OCR模型请求跳过，requestPresent={}，modelUrlConfigured={}，apiKeyConfigured={}",
                    request != null, StrUtil.isNotBlank(modelUrl), StrUtil.isNotBlank(apiKey));
            return unmatched();
        }
        long start = System.currentTimeMillis();
        log.info("OCR模型请求开始，modelUrlConfigured={}，modelName={}，maxTokens={}，timeoutMs={}，imageUrlType={}",
                StrUtil.isNotBlank(modelUrl), request.getModelName(), request.getMaxTokens(), timeoutMs,
                request.getImageUrl() != null && request.getImageUrl().startsWith("data:") ? "base64" : "url");
        HttpPost post = new HttpPost(modelUrl);
        post.setHeader("Content-Type", "application/json");
        post.setHeader("Authorization", "Bearer " + apiKey);
        post.setConfig(RequestConfig.custom()
                .setConnectTimeout(timeoutMs)
                .setConnectionRequestTimeout(timeoutMs)
                .setSocketTimeout(timeoutMs)
                .build());
        post.setEntity(new StringEntity(buildRequestBody(request), StandardCharsets.UTF_8));

        try (CloseableHttpClient client = HttpClients.createDefault();
             CloseableHttpResponse response = client.execute(post)) {
            int status = response.getStatusLine().getStatusCode();
            InputStream content = response.getEntity().getContent();
            String responseBody = IOUtils.toString(content, StandardCharsets.UTF_8.name());
            if (status != 200) {
                log.error("OCR模型响应非200，status={}，responseBody={}，elapsedMs={}",
                        status, responseBody == null ? "null" : responseBody.substring(0, Math.min(500, responseBody.length())),
                        System.currentTimeMillis() - start);
                return unmatched();
            }
            log.info("OCR模型请求完成，status={}，responseLength={}，elapsedMs={}",
                    status, responseBody == null ? 0 : responseBody.length(), System.currentTimeMillis() - start);
            OcrModelResult result = parseResponse(responseBody);
            log.info("OCR模型解析完成，matched={}，confidence={}，matchedRuleCount={}，examItemCount={}",
                    result.getMatched(), result.getConfidence(),
                    result.getMatchedRules() == null ? 0 : result.getMatchedRules().size(),
                    result.getExamItems() == null ? 0 : result.getExamItems().size());
            return result;
        } catch (Exception e) {
            log.error("OCR模型调用失败，reason={}，elapsedMs={}", e.getClass().getSimpleName(), System.currentTimeMillis() - start);
            return unmatched();
        }
    }

    public String buildRequestBody(OcrModelRequest request) {
        JSONObject root = new JSONObject();
        root.put("model", request.getModelName());
        root.put("stream", false);
        root.put("max_tokens", request.getMaxTokens());

        JSONArray messages = new JSONArray();
        JSONObject message = new JSONObject();
        message.put("role", "user");

        JSONArray content = new JSONArray();
        JSONObject text = new JSONObject();
        text.put("type", "text");
        text.put("text", request.getPrompt());
        content.add(text);

        JSONObject image = new JSONObject();
        image.put("type", "image_url");
        JSONObject imageUrl = new JSONObject();
        imageUrl.put("url", request.getImageUrl());
        image.put("image_url", imageUrl);
        content.add(image);

        message.put("content", content);
        messages.add(message);
        root.put("messages", messages);
        return root.toJSONString();
    }

    public OcrModelResult parseResponse(String responseBody) {
        try {
            JSONObject root = JSON.parseObject(responseBody);
            String content = root.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content");
            log.info("OCR模型原始响应content={}", content == null ? "null" : content.substring(0, Math.min(500, content.length())));
            String cleaned = stripMarkdown(content);
            // 修复非标准JSON格式
            cleaned = fixNonStandardJson(cleaned);
            return JSON.parseObject(cleaned, OcrModelResult.class);
        } catch (Exception e) {
            log.error("OCR模型响应解析失败，reason={}，responseBody={}",
                    e.getClass().getSimpleName(),
                    responseBody == null ? "null" : responseBody.substring(0, Math.min(64000, responseBody.length())));
            return unmatched();
        }
    }

    /**
     * 修复模型返回的非标准JSON格式
     * - confidence: "0.0-1.0" -> confidence: 0.0
     * - matched: "true/false" -> matched: false
     */
    private String fixNonStandardJson(String json) {
        if (json == null) return "";
        // 修复 confidence 字段为字符串的情况
        json = json.replaceAll("\"confidence\"\\s*:\\s*\"[^\"]*\"", "\"confidence\": 0.0");
        // 修复 matched 字段为 "true/false" 字符串的情况
        json = json.replaceAll("\"matched\"\\s*:\\s*\"true/false\"", "\"matched\": false");
        // 修复 matched 字段为 "true" 或 "false" 字符串的情况
        json = json.replaceAll("\"matched\"\\s*:\\s*\"true\"", "\"matched\": true");
        json = json.replaceAll("\"matched\"\\s*:\\s*\"false\"", "\"matched\": false");
        return json;
    }

    private String stripMarkdown(String content) {
        if (content == null) {
            return "";
        }
        return content.replace("```json", "")
                .replace("```JSON", "")
                .replace("```", "")
                .trim();
    }

    private OcrModelResult unmatched() {
        OcrModelResult result = new OcrModelResult();
        result.setMatched(false);
        result.setConfidence(0D);
        return result;
    }
}
