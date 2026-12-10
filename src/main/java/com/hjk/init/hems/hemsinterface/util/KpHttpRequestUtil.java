package com.hjk.init.hems.hemsinterface.util;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import javax.net.ssl.HttpsURLConnection;

@Slf4j
@Component
@Profile({"shijitan", "shijitan-dev"})
public class KpHttpRequestUtil {
    public <R, T> T sendPost(String url, R requestBody, TypeReference<T> response, String action, boolean ignoreSsl) {
        return sendPostNotPrintResponseBody(url, requestBody, response, action, ignoreSsl);
    }

    public <R, T> T sendPostNotPrintResponseBody(String url, R requestBody, TypeReference<T> response,
                                                String action, boolean ignoreSsl) {
        if (!URI.create(url).isAbsolute()) {
            throw new IllegalStateException("未配置康平通用接口地址");
        }
        String body = JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue,
                SerializerFeature.WriteNullStringAsEmpty);
        HttpRequest request = HttpRequest.post(url).header("Content-Type", "application/json")
                .body(body).setConnectionTimeout(5000).setReadTimeout(60000);
        if (!ignoreSsl) {
            request.setSSLSocketFactory(HttpsURLConnection.getDefaultSSLSocketFactory())
                    .setHostnameVerifier(HttpsURLConnection.getDefaultHostnameVerifier());
        }
        try (HttpResponse result = request.execute()) {
            log.info("体软接口={} HTTP状态={}", action, result.getStatus());
            return JSON.parseObject(result.body(), response);
        }
    }
}
