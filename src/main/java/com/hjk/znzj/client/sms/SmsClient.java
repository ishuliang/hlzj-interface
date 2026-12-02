package com.hjk.znzj.client.sms;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.znzj.config.sms.SmsProperties;
import com.hjk.znzj.dto.sms.SendSmsRequest;
import com.hjk.znzj.dto.sms.SendSmsResponse;
import com.hjk.znzj.exception.SecurityFailure;
import com.hjk.znzj.exception.HjkException;
import com.hjk.znzj.util.integration.BoundedBody;
import com.hjk.znzj.util.integration.StrictJson;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import javax.annotation.PreDestroy;

import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpEntity;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.utils.URLEncodedUtils;
import org.apache.http.conn.ConnectTimeoutException;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;
@Slf4j
@Component
public class SmsClient {
    private static final String SEND_URL = "https://dx.ipyy.net/smsJson.aspx";
    private static final int MAX_RESPONSE_BYTES = 64 * 1024;

    private final SmsProperties properties;
    private final CloseableHttpClient httpClient;

    @Autowired
    public SmsClient(SmsProperties properties) {
        this(properties, HttpClients.custom()
                .setDefaultRequestConfig(RequestConfig.custom().setConnectTimeout(5000)
                        .setConnectionRequestTimeout(5000).setSocketTimeout(10000).build())
                .disableAutomaticRetries().disableRedirectHandling().disableCookieManagement().build());
    }

    SmsClient(SmsProperties properties, CloseableHttpClient httpClient) {
        this.properties = properties;
        this.httpClient = httpClient;
    }

    /** 返回已识别的受理或拒绝结果。无法确认结果时抛出 HjkException。 */
    public SendSmsResponse send(SendSmsRequest input) {
        if (!StringUtils.hasText(properties.getAccount()) || !StringUtils.hasText(properties.getPassword())) {
            throw new HjkException(503, "SMS_NOT_CONFIGURED", "短信平台账号或密码未配置");
        }

        String password = DigestUtils.md5DigestAsHex(properties.getPassword().getBytes(StandardCharsets.UTF_8))
                .toUpperCase(Locale.ROOT);
        HttpPost request = new HttpPost(SEND_URL);
        request.setHeader("Accept", "application/json");
        request.setEntity(new UrlEncodedFormEntity(Arrays.asList(
                new BasicNameValuePair("action", "send"),
                new BasicNameValuePair("userid", emptyIfNull(properties.getUserid())),
                new BasicNameValuePair("account", properties.getAccount()),
                new BasicNameValuePair("password", password),
                new BasicNameValuePair("mobile", input.getMobile()),
                new BasicNameValuePair("content", input.getContent()),
                new BasicNameValuePair("sendTime", emptyIfNull(input.getSendTime())),
                new BasicNameValuePair("extno", emptyIfNull(input.getExtno()))), StandardCharsets.UTF_8));

        logPostmanCurl(request, input);
        try (CloseableHttpResponse response = httpClient.execute(request)) {
            int status = response.getStatusLine().getStatusCode();
            if (status < 200 || status >= 300) {
                throw new HjkException(502, "SMS_UPSTREAM_HTTP_ERROR",
                        "短信平台返回 HTTP " + status + "，无法确认是否受理");
            }
            return readResponse(response.getEntity());
        } catch (ConnectTimeoutException | SocketTimeoutException failure) {
            log.error("调用短信平台超时", failure);
            throw new HjkException(504, "SMS_UPSTREAM_TIMEOUT", "调用短信平台超时，无法确认是否受理", failure);
        } catch (IOException failure) {
            log.error("与短信平台通信失败", failure);
            throw new HjkException(502, "SMS_UPSTREAM_IO_ERROR", "与短信平台通信失败，无法确认是否受理", failure);
        }
    }

    private void logPostmanCurl(HttpPost request, SendSmsRequest input) {
        if (true) {
            try {
                log.info("curl --request POST '{}' --header 'Accept: application/json' --header 'Content-Type: {}' --data-raw '{}'",
                        request.getURI().toASCIIString(), request.getEntity().getContentType().getValue(),
                        EntityUtils.toString(request.getEntity(), StandardCharsets.UTF_8));
            } catch (IOException failure) {
                log.warn("无法生成短信请求 cURL，异常类型={}", failure.getClass().getSimpleName());
            }
            return;
        }
        String visibleFields = URLEncodedUtils.format(Arrays.asList(
                new BasicNameValuePair("userid", emptyIfNull(properties.getUserid())),
                new BasicNameValuePair("sendTime", emptyIfNull(input.getSendTime())),
                new BasicNameValuePair("extno", emptyIfNull(input.getExtno()))), StandardCharsets.UTF_8);
        log.info("curl --request POST '{}' --header 'Accept: application/json' --header 'Content-Type: {}' "
                        + "--data-raw 'action=send&{}&account={{SMS_ACCOUNT}}"
                        + "&password={{SMS_PASSWORD_MD5}}&mobile={{SMS_MOBILE}}&content={{SMS_CONTENT}}'",
                request.getURI().toASCIIString(), request.getEntity().getContentType().getValue(), visibleFields);
    }

    private SendSmsResponse readResponse(HttpEntity entity) throws IOException {
        if (entity == null) {
            throw invalidResponse("响应体为空");
        }
        byte[] body;
        try {
            body = BoundedBody.read(entity.getContent(), MAX_RESPONSE_BYTES);
        } catch (SecurityFailure failure) {
            throw invalidResponse("响应体超过大小限制");
        }
        if (body.length == 0) {
            throw invalidResponse("响应体为空");
        }
        JsonNode json;
        try {
            json = StrictJson.read(body);
        } catch (SecurityFailure failure) {
            throw invalidResponse("响应体不是有效的 JSON");
        }
        if (!json.isObject()) {
            throw invalidResponse("响应体必须是 JSON 对象");
        }
        if (!json.path("returnstatus").isTextual() || !StringUtils.hasText(json.path("returnstatus").asText())) {
            throw invalidResponse("缺少有效的 returnstatus");
        }
        SendSmsResponse result;
        try {
            result = StrictJson.MAPPER.treeToValue(json, SendSmsResponse.class);
        } catch (JsonProcessingException failure) {
            throw invalidResponse("响应字段格式不正确");
        }
        if (!result.hasSuccess() && !result.hasFailed()) {
            throw invalidResponse("returnstatus 值无法识别");
        }
        return result;
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }

    private static HjkException invalidResponse(String reason) {
        return new HjkException(502, "SMS_INVALID_RESPONSE", "短信平台" + reason + "，无法确认是否受理");
    }

    @PreDestroy
    public void close() throws IOException {
        httpClient.close();
    }
}
