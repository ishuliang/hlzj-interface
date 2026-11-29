package com.hjk.init.hems.hemsinterface.client.integration;

import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.exceptions.integration.SecurityFailure;
import com.hjk.init.hems.hemsinterface.util.integration.BoundedBody;
import java.io.IOException;
import java.net.URI;
import java.util.Map;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ByteArrayEntity;
import org.apache.http.entity.ContentType;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;

public final class ApachePartnerTransport implements PartnerTransport, AutoCloseable {
    private final CloseableHttpClient client = HttpClients.custom().disableAutomaticRetries()
            .disableRedirectHandling().disableCookieManagement().disableContentCompression().build();

    @Override
    public Reply post(URI uri, Map<String, String> headers, byte[] body, int maxResponseBytes, DirectionPolicy policy) {
        HttpPost request = new HttpPost(uri);
        request.setConfig(RequestConfig.custom()
                .setConnectTimeout(policy.getSettings().getConnectTimeoutMillis())
                .setConnectionRequestTimeout(policy.getSettings().getConnectTimeoutMillis())
                .setSocketTimeout(policy.getSettings().getReadTimeoutMillis()).build());
        request.setEntity(new ByteArrayEntity(body, ContentType.APPLICATION_JSON));
        headers.forEach(request::setHeader);
        try (CloseableHttpResponse response = client.execute(request)) {
            byte[] result = response.getEntity() == null ? new byte[0]
                    : BoundedBody.read(response.getEntity().getContent(), maxResponseBytes);
            return new Reply(response.getStatusLine().getStatusCode(), result);
        } catch (IOException | SecurityFailure failure) {
            throw new SecurityFailure(502, "DOWNSTREAM_ERROR", "目标系统调用失败或结果未知");
        }
    }

    @Override
    public void close() throws IOException {
        client.close();
    }
}
