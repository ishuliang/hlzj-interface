package com.hjk.init.hems.hemsinterface.client.shijitan.kangping;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties.Direction;
import org.springframework.beans.factory.annotation.Value;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientCodeRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoDataResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientExamResultRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.SyncUserDictRequestParam;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictRspVO;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.client.integration.PartnerTransport;
import com.hjk.init.hems.hemsinterface.exceptions.SecurityFailure;
import com.hjk.init.hems.hemsinterface.exceptions.KangpingException;
import com.hjk.init.hems.hemsinterface.exceptions.TokenException;
import com.hjk.init.hems.hemsinterface.domain.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.domain.token.AccessToken;
import com.hjk.init.hems.hemsinterface.service.crypto.EnvelopeService;
import com.hjk.init.hems.hemsinterface.service.token.OutboundTokenProvider;
import com.hjk.init.hems.hemsinterface.util.integration.BoundedBody;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import javax.annotation.PreDestroy;

import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ByteArrayEntity;
import org.apache.http.entity.ContentType;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.ssl.SSLContexts;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientResponseException;
import org.slf4j.MDC;

@Component
@lombok.extern.slf4j.Slf4j
@org.springframework.context.annotation.Profile({"shijitan", "shijitan-dev"})
public class KangpingClient {
    // The partner accepts only the fields defined by its JSON contract.
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties({"startTime", "endTime", "pageNum", "pageSize", "patientCode",
            "patientCodes", "patientId", "visitId", "orgId", "orgVisitId"})
    private interface ReportNumberFields {
    }

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties({"patientId", "visitId", "idOrg", "orgVisitId"})
    private interface ExamResultFields {
    }

    private static final String QUERY_REPORT_NO_PATH = "/open/patient/exam/id";
    private final Direction outbound;
    private final boolean tokenEnabled;
    private final CloseableHttpClient httpClient;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<SecurityRegistry> securityRegistries;
    private final ObjectProvider<EnvelopeService> envelopeServices;
    private final ObjectProvider<OutboundTokenProvider> tokenProviders;

    public KangpingClient(Direction outbound,
                          @Value("${api-token.outbound.thirdParty.enabled:false}") boolean tokenEnabled,
                          ObjectProvider<SecurityRegistry> securityRegistries,
                          ObjectProvider<EnvelopeService> envelopeServices,
                          ObjectProvider<OutboundTokenProvider> tokenProviders, ObjectMapper objectMapper) throws Exception {
        this.outbound = outbound;
        this.tokenEnabled = tokenEnabled;
        this.securityRegistries = securityRegistries;
        this.envelopeServices = envelopeServices;
        this.tokenProviders = tokenProviders;
        this.objectMapper = objectMapper.copy()
                .addMixIn(QueryPatientCodeRequest.class, ReportNumberFields.class)
                .addMixIn(PatientExamResultRequestParam.class, ExamResultFields.class)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        HttpClientBuilder builder = HttpClients.custom()
                .setDefaultRequestConfig(RequestConfig.custom()
                        .setConnectTimeout(outbound.getConnectTimeoutMillis())
                        .setConnectionRequestTimeout(outbound.getConnectTimeoutMillis())
                        .setSocketTimeout(outbound.getReadTimeoutMillis()).build())
                .disableAutomaticRetries().disableRedirectHandling().disableCookieManagement();
        if (outbound.isIgnoreSslVerify()) {
            builder.setSSLContext(SSLContexts.custom().loadTrustMaterial(null, (chain, authType) -> true).build())
                    .setSSLHostnameVerifier(NoopHostnameVerifier.INSTANCE);
        }
        this.httpClient = builder.build();
        this.restTemplate = new RestTemplate(new HttpComponentsClientHttpRequestFactory(httpClient));
    }

    public KangPingResponse<List<PatientCodeResponse>> queryReportNo(QueryPatientCodeRequest request) {
        return post("thirdParty.queryReportNo", QUERY_REPORT_NO_PATH, request,
                new ParameterizedTypeReference<KangPingResponse<List<PatientCodeResponse>>>() {
                });
    }

    public KangPingResponse<PatientInfoDataResponse> getPatientInfoRequestList(PatientExamResultRequestParam request) {
        return post("thirdParty.queryPatientExamResult", "/open/patient/exam/result/query", request,
                new ParameterizedTypeReference<KangPingResponse<PatientInfoDataResponse>>() {
                });
    }

    public KangPingResponse<UserDictRspVO> queryUserInfo(SyncUserDictRequestParam request) {
        return post("thirdParty.queryUserInfo", "/open/dict/user", request,
                new ParameterizedTypeReference<KangPingResponse<UserDictRspVO>>() {
                });
    }

    public KangPingResponse<Object> postReportOperation(String path, Object request) {
        // 保留通用主检接口对空字符串字段和 null 字段的序列化约定。
        String json = JSON.toJSONString(request, SerializerFeature.WriteMapNullValue,
                SerializerFeature.WriteNullStringAsEmpty);
        return post("thirdParty.generalReport", path, json.getBytes(StandardCharsets.UTF_8),
                new ParameterizedTypeReference<KangPingResponse<Object>>() {
                });
    }

    private <T> T post(String operation, String path, Object request, ParameterizedTypeReference<T> responseType) {
        byte[] requestBody;
        try {
            requestBody = objectMapper.writeValueAsBytes(request);
        } catch (IOException failure) {
            throw new KangpingException(500, 500, "体软请求 JSON 序列化失败");
        }
        return post(operation, path, requestBody, responseType);
    }

    private <T> T post(String operation, String path, byte[] requestBody, ParameterizedTypeReference<T> responseType) {
        if (!StringUtils.hasText(outbound.getBaseUrl())) {
            throw new KangpingException(503, 503, "未配置 api-security.partners.thirdParty.outbound.base-url");
        }
        String baseUrl = outbound.getBaseUrl().replaceAll("/+$", "");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("application", "json", StandardCharsets.UTF_8));
        String body = new String(requestBody, StandardCharsets.UTF_8);
        String traceId = MDC.get("integrationTraceId");
        if (traceId == null) {
            traceId = java.util.UUID.randomUUID().toString();
        }
        log.info("traceId={} 接口={} 阶段=调用三方请求明文 请求地址={} 明文body={}",
                traceId, operation, baseUrl + path, body);
        DirectionPolicy policy = securityPolicy(operation, baseUrl);
        EnvelopeService envelopes = null;
        if (policy != null && policy.isCryptoEnabled()) {
            envelopes = envelopeServices.getIfAvailable();
            if (envelopes == null) {
                throw new KangpingException(503, 503, "启用三方 SM4 必须配置并开启 api-security");
            }
            requestBody = envelopes.encrypt(policy, requestBody);
            log.info("traceId={} 接口={} 阶段=调用三方请求密文 请求地址={} ",
                    traceId, operation, baseUrl + path);
        }
        OutboundTokenProvider tokens = null;
        AccessToken access = null;
        if (tokenEnabled) {
            tokens = tokenProviders.getIfAvailable();
            if (tokens == null || !policy.isTokenEnabled()) {
                throw new TokenException(503, "KANGPING_TOKEN_NOT_CONFIGURED", "请开启并配置三方出站 Token");
            }
            access = tokens.get(policy, this::postToken);
            headers.set("Authorization", access.type + " " + access.value);
        }
        ResponseEntity<byte[]> response;
        try {
            response = restTemplate.exchange(baseUrl + path, HttpMethod.POST,
                    new HttpEntity<>(requestBody, headers), byte[].class);
        } catch (RestClientResponseException failure) {
            log.warn("traceId={} 接口={} 阶段=三方接口返回错误 状态码={} 响应报文={}",
                    traceId, operation, failure.getRawStatusCode(), failure.getResponseBodyAsString());
            if (failure.getRawStatusCode() == 401 && tokens != null) {
                // 对方提前吊销 Token 时丢弃缓存，下一次业务调用重新认证。
                tokens.invalidate(policy, access);
                throw new TokenException(502, "DOWNSTREAM_AUTH_ERROR", "康平拒绝访问 Token，缓存已清除");
            }
            throw failure;
        }
        if (envelopes != null) {
            try {
                if (response.getBody() == null) {
                    throw SecurityFailure.crypto();
                }
                byte[] plaintext = envelopes.decrypt(policy, response.getBody());
                log.info("traceId={} 接口={} 阶段=三方响应解密完成 ",
                        traceId, operation);
                return readResponse(new String(plaintext, StandardCharsets.UTF_8), responseType);
            } catch (SecurityFailure failure) {
                log.warn("traceId={} 接口={} 阶段=三方响应解密失败 错误={}",
                        traceId, operation, failure.body());
                throw new SecurityFailure(502, "KANGPING_SM4_RESPONSE_INVALID", "三方响应解密或报文校验失败");
            }
        }
        if (response.getBody() == null) {
            return null;
        }
        MediaType contentType = response.getHeaders().getContentType();
        Charset charset = contentType != null && contentType.getCharset() != null
                ? contentType.getCharset() : StandardCharsets.UTF_8;
        return readResponse(new String(response.getBody(), charset), responseType);
    }

    private <T> T readResponse(String json, ParameterizedTypeReference<T> responseType) {
        try {
            return objectMapper.readValue(json, objectMapper.getTypeFactory().constructType(responseType.getType()));
        } catch (IOException failure) {
            throw new KangpingException(502, 502, "体软响应 JSON 格式无效");
        }
    }

    private DirectionPolicy securityPolicy(String operation, String baseUrl) {
        SecurityRegistry registry = securityRegistries.getIfAvailable();
        if (registry == null) {
            if (!tokenEnabled) {
                return null;
            }
            throw new KangpingException(503, 503, "请开启并配置 api-security");
        }
        DirectionPolicy policy;
        try {
            registry.operation("thirdParty", operation);
            policy = registry.policy("thirdParty", false);
        } catch (IllegalArgumentException invalidConfiguration) {
            throw new KangpingException(503, 503, "未配置康平三方出站安全策略");
        }
        if (!baseUrl.equals(policy.getSettings().getBaseUrl().replaceAll("/+$", ""))) {
            throw new KangpingException(503, 503, "三方安全策略的服务地址与康平地址不一致");
        }
        return policy;
    }

    /**
     * Token 请求使用原始 JSON，不加 SM4 或业务 Token，沿用康平的 SSL/超时配置。
     */
    private PartnerTransport.Reply postToken(URI uri, Map<String, String> headers, byte[] body,
                                             int maxResponseBytes, DirectionPolicy policy) {
        HttpPost request = new HttpPost(uri);
        request.setEntity(new ByteArrayEntity(body, ContentType.APPLICATION_JSON));
        headers.forEach(request::setHeader);
        try (CloseableHttpResponse response = httpClient.execute(request)) {
            byte[] result = response.getEntity() == null ? new byte[0]
                    : BoundedBody.read(response.getEntity().getContent(), maxResponseBytes);
            return new PartnerTransport.Reply(response.getStatusLine().getStatusCode(), result);
        } catch (IOException failure) {
            throw new TokenException(502, "DOWNSTREAM_AUTH_ERROR", "调用康平 Token 接口失败");
        }
    }

    @PreDestroy
    public void close() throws IOException {
        httpClient.close();
    }
}
