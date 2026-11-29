package com.hjk.init.hems.hemsinterface.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.apache.http.Header;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpUriRequest;
import org.apache.http.client.methods.RequestBuilder;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.protocol.HttpCoreContext;

import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.Map;

@Slf4j
public class HttpUtils {

    public final static int SocketTimeout = 30000;


    public static String get(String url) {
        return request(url, HttpGet.METHOD_NAME, "", null, null, SocketTimeout);
    }

    public static String get(String url, Map<String, String> params) {
        return request(url, HttpGet.METHOD_NAME, "", params, null, SocketTimeout);
    }

    public static String get(String url, Map<String, String> params, int timeout) {
        return request(url, HttpGet.METHOD_NAME, "", params, null, timeout);
    }

    public static String get(String url, String body, int timeout) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "text/plain");
        return request(url, HttpGet.METHOD_NAME, body, null, headers, timeout);
    }

    public static String get(String url, Map<String, String> params, Map<String, String> headers, int timeout) {
        return request(url, HttpGet.METHOD_NAME, "", params, headers, timeout);
    }

    public static String request(String url, String method, String body, Map<String, String> params, Map<String, String> headers, int timeout) {
        log.info("request: url:{}, params:{}", url, params);
        if (StringUtil.isNullOrEmpty(url)) {
            log.error("请求出错，url不能为空");
            return null;
        }
        if (StringUtil.isNullOrEmpty(method)) {
            log.error("请求出错，请求类型不能为空");
            return null;
        }
        RequestBuilder requestBuilder = RequestBuilder.create(method);
        requestBuilder.setCharset(Charset.forName("UTF-8"));
        if (params != null) {
            for (Map.Entry<String, String> param : params.entrySet()) {
                requestBuilder.addParameter(param.getKey(), param.getValue());
            }
        }
        if (headers != null) {
            for (Map.Entry<String, String> header : headers.entrySet()) {
                requestBuilder.addHeader(header.getKey(), header.getValue());
            }
        }
        CloseableHttpClient client = HttpPoolClientUtil.HttpClientHelper.httpClient;
        InputStream inputStream = null;
        CloseableHttpResponse response = null;
        try {
            URL u = new URL(url);
            URI uri = new URI(u.getProtocol(), null, u.getHost(), u.getPort(), u.getPath(), u.getQuery(), u.getRef());
            requestBuilder.setUri(uri);
            StringEntity se = new StringEntity(body, Charset.forName("UTF-8"));
            requestBuilder.setEntity(se);
            requestBuilder.setConfig(HttpPoolClientUtil.getRequestConfigBuilder(timeout).build());
            HttpUriRequest request = requestBuilder.build();
            response = client.execute(request, new HttpCoreContext());
            if (response != null) {
                inputStream = response.getEntity().getContent();
                Header[] headers1 = response.getHeaders("Content-type");
                if (headers1 == null || headers1.length < 1) {
                    return null;
                }
                String contentType = String.valueOf(headers1[0]);
                if (contentType.indexOf("GBK") > -1) {
                    return IOUtils.toString(inputStream, "GBK");
                } else {
                    return IOUtils.toString(inputStream, "UTF-8");
                }
            }
        } catch (IllegalStateException e) {
            HttpPoolClientUtil.setHttpclient();
            log.error("", e);
            return null;
        } catch (Exception e) {
            log.error("", e);
            return null;
        } finally {
            HttpPoolClientUtil.closeConnect(inputStream, response);
        }
        return null;
    }

}
