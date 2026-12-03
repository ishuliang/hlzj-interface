package com.hjk.znzj.client.kangping;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.hjk.znzj.config.kangping.KangpingApiProperties;
import com.hjk.znzj.domain.bo.PatientCodeResponse;
import com.hjk.znzj.domain.bo.kangping.QueryReportNoRequestParam;
import com.hjk.znzj.domain.bo.ThirdApiResponse;
import com.hjk.znzj.domain.bo.PatientInfoDataResponse;
import com.hjk.znzj.domain.bo.kangping.PatientExamResultRequestParam;
import com.hjk.znzj.config.integration.SecurityRegistry;
import com.hjk.znzj.client.integration.PartnerTransport;
import com.hjk.znzj.exception.SecurityFailure;
import com.hjk.znzj.model.integration.DirectionPolicy;
import com.hjk.znzj.model.token.AccessToken;
import com.hjk.znzj.service.crypto.EnvelopeService;
import com.hjk.znzj.service.token.OutboundTokenProvider;
import com.hjk.znzj.util.integration.BoundedBody;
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
import org.springframework.web.client.HttpClientErrorException;

@Component
public class KangpingClient {
    private static final String QUERY_REPORT_NO_PATH = "/open/patient/exam/id";
    private final KangpingApiProperties properties;
    private final CloseableHttpClient httpClient;
    private final RestTemplate restTemplate;
    private final ObjectProvider<SecurityRegistry> securityRegistries;
    private final ObjectProvider<EnvelopeService> envelopeServices;
    private final ObjectProvider<OutboundTokenProvider> tokenProviders;

    public KangpingClient(KangpingApiProperties properties, ObjectProvider<SecurityRegistry> securityRegistries,
                          ObjectProvider<EnvelopeService> envelopeServices,
                          ObjectProvider<OutboundTokenProvider> tokenProviders) throws Exception {
        this.properties = properties;
        this.securityRegistries = securityRegistries;
        this.envelopeServices = envelopeServices;
        this.tokenProviders = tokenProviders;
        HttpClientBuilder builder = HttpClients.custom()
                .setDefaultRequestConfig(RequestConfig.custom()
                        .setConnectTimeout(properties.getConnectTimeout())
                        .setConnectionRequestTimeout(properties.getConnectTimeout())
                        .setSocketTimeout(properties.getReadTimeout()).build())
                .disableAutomaticRetries().disableRedirectHandling().disableCookieManagement();
        if (properties.isIgnoreSslVerify()) {
            builder.setSSLContext(SSLContexts.custom().loadTrustMaterial(null, (chain, authType) -> true).build())
                    .setSSLHostnameVerifier(NoopHostnameVerifier.INSTANCE);
        }
        this.httpClient = builder.build();
        this.restTemplate = new RestTemplate(new HttpComponentsClientHttpRequestFactory(httpClient));
    }

    public ThirdApiResponse<List<PatientCodeResponse>> queryReportNo(QueryReportNoRequestParam request) {
        return post("thirdParty.queryReportNo", QUERY_REPORT_NO_PATH, request,
                new ParameterizedTypeReference<ThirdApiResponse<List<PatientCodeResponse>>>() { });
    }

    public ThirdApiResponse<PatientInfoDataResponse> getPatientInfoRequestList(PatientExamResultRequestParam request) {
        return post("thirdParty.queryPatientExamResult", "/open/patient/exam/result/query", request,
                new ParameterizedTypeReference<ThirdApiResponse<PatientInfoDataResponse>>() { });
    }

    private <T> T post(String operation, String path, Object request, ParameterizedTypeReference<T> responseType) {
        if (!StringUtils.hasText(properties.getUrl())) {
            throw new SecurityFailure(503, "KANGPING_NOT_CONFIGURED", "未配置 kangping.api.url");
        }
        String baseUrl = properties.getUrl().replaceAll("/+$", "");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("application", "json", StandardCharsets.UTF_8));
        // 沿用原项目的空字符串序列化及 JSON 解析，兼容体软未声明 JSON Content-Type 的响应。
        String body = JSON.toJSONString(request, SerializerFeature.WriteMapNullValue,
                SerializerFeature.WriteNullStringAsEmpty);
        byte[] requestBody = body.getBytes(StandardCharsets.UTF_8);
        DirectionPolicy policy = securityPolicy(operation, baseUrl);
        EnvelopeService envelopes = null;
        if (properties.isSm4Enabled()) {
            envelopes = envelopeServices.getIfAvailable();
            if (envelopes == null || !policy.isCryptoEnabled()) {
                throw new SecurityFailure(503, "KANGPING_SM4_NOT_CONFIGURED", "启用三方 SM4 必须配置并开启 api-security");
            }
            requestBody = envelopes.encrypt(policy, requestBody);
        }
        OutboundTokenProvider tokens = null;
        AccessToken access = null;
        if (properties.isTokenEnabled()) {
            tokens = tokenProviders.getIfAvailable();
            if (tokens == null || !policy.isTokenEnabled()) {
                throw new SecurityFailure(503, "KANGPING_TOKEN_NOT_CONFIGURED", "请开启并配置三方出站 Token");
            }
            access = tokens.get(policy, this::postToken);
            headers.set("Authorization", access.type + " " + access.value);
        }
        ResponseEntity<byte[]> response;
        try {
            response = restTemplate.exchange(baseUrl + path, HttpMethod.POST,
                    new HttpEntity<>(requestBody, headers), byte[].class);
        } catch (HttpClientErrorException failure) {
            if (failure.getStatusCode().value() == 401 && tokens != null) {
                // 对方提前吊销 Token 时丢弃缓存，下一次业务调用重新认证。
                tokens.invalidate(policy, access);
                throw new SecurityFailure(502, "DOWNSTREAM_AUTH_ERROR", "康平拒绝访问 Token，缓存已清除");
            }
            throw failure;
        }
        if (envelopes != null) {
            try {
                if (response.getBody() == null) {
                    throw SecurityFailure.crypto();
                }
                byte[] plaintext = envelopes.decrypt(policy, response.getBody());
                return JSON.parseObject(new String(plaintext, StandardCharsets.UTF_8), responseType.getType());
            } catch (SecurityFailure failure) {
                throw new SecurityFailure(502, "KANGPING_SM4_RESPONSE_INVALID", "三方响应解密或报文校验失败");
            }
        }
        if (response.getBody() == null) {
            return null;
        }
        MediaType contentType = response.getHeaders().getContentType();
        Charset charset = contentType != null && contentType.getCharset() != null
                ? contentType.getCharset() : StandardCharsets.UTF_8;
        return JSON.parseObject(new String(response.getBody(), charset), responseType.getType());
    }

    private DirectionPolicy securityPolicy(String operation, String baseUrl) {
        if (!properties.isSm4Enabled() && !properties.isTokenEnabled()) {
            return null;
        }
        SecurityRegistry registry = securityRegistries.getIfAvailable();
        if (registry == null) {
            throw new SecurityFailure(503, "KANGPING_SECURITY_NOT_CONFIGURED", "请开启并配置 api-security");
        }
        DirectionPolicy policy;
        try {
            registry.operation("thirdParty", operation);
            policy = registry.policy("thirdParty", false);
        } catch (IllegalArgumentException invalidConfiguration) {
            throw new SecurityFailure(503, "KANGPING_SECURITY_NOT_CONFIGURED", "未配置康平三方出站安全策略");
        }
        if (!baseUrl.equals(policy.getSettings().getBaseUrl().replaceAll("/+$", ""))) {
            throw new SecurityFailure(503, "KANGPING_SECURITY_NOT_CONFIGURED", "三方安全策略的服务地址与康平地址不一致");
        }
        return policy;
    }

    /** Token 请求使用原始 JSON，不加 SM4 或业务 Token，沿用康平的 SSL/超时配置。 */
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
            throw new SecurityFailure(502, "DOWNSTREAM_AUTH_ERROR", "调用康平 Token 接口失败");
        }
    }

    @PreDestroy
    public void close() throws IOException {
        httpClient.close();
    }
}
