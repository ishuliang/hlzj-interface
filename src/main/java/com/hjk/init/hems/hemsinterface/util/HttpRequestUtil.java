package com.hjk.init.hems.hemsinterface.util;

import cn.hutool.core.exceptions.ExceptionUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.hjk.init.hems.hemsinterface.common.ResponseResult;
import com.hjk.init.hems.hemsinterface.domain.tr.SysInterfaceLog;
import com.hjk.init.hems.hemsinterface.service.SysInterfaceLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.net.ssl.*;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.Date;


/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-12-16 10:37
 */
@Slf4j
@Component
public class HttpRequestUtil {
    @Resource
    private SysInterfaceLogService sysInterfaceLogService;

    private final static int ConnectTimeout = 5000;
    private final static int ReadTimeout = 60000;

    private static SSLContext sslContext;
    {

    }
    @PostConstruct
    public void init() {
        try {
            sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, new TrustManager[]{TRUST_ALL_MANAGER}, new SecureRandom());
            log.info("SSLContext 初始化成功");
        } catch (Exception e) {
            log.error("SSL 初始化失败", e);
            throw new RuntimeException("SSL 初始化失败", e);
        }
    }

    public static ResponseResult request(String url, String requestBody) {
        try {
            HttpResponse response = HttpRequest.post(url)
                    .header("Content-Type", "application/json")
                    .body(requestBody)
                    .setConnectionTimeout(ConnectTimeout)
                    .setReadTimeout(ReadTimeout)
                    .execute();
            return new ResponseResult(200, response.body(), null);
        } catch (Exception e) {
            log.info("http请求异常：" + e.getMessage());
            return new ResponseResult(-1, e.getMessage(), null);
        }
    }

    public <R, T> T sendPost(String url, R requestBody, TypeReference<T> resp, String logMessage){
        return sendPost(url, requestBody, resp, logMessage, ReadTimeout);
    }

    /**
     * 带自定义读取超时时间的 POST 请求
     *
     * @param readTimeout 读取超时时间（毫秒）
     */
    public <R, T> T sendPost(String url, R requestBody, TypeReference<T> resp, String logMessage, int readTimeout){
        String responseBody = "";
        HttpResponse httpResponse = null;
        T responseVO;
        String body = JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty);
        SysInterfaceLog syslog = sysInterfaceLogService.insertLog(url, logMessage, body);
        try {
            log.info("{}， url：【{}】，请求参数：{}", logMessage, url, body);
            httpResponse = HttpRequest.post(url)
                    .header("Content-Type", "application/json")
                    .body(body)
                    .setConnectionTimeout(ConnectTimeout)
                    .setReadTimeout(readTimeout)
                    .execute();
            responseBody = httpResponse.body();
            log.info("{}， url：【{}】，响应参数：{}", logMessage, url, responseBody);
            responseVO = JSON.parseObject(responseBody, resp);
            syslog.setReturnMsg(responseBody);
            return responseVO;
        }catch (Exception e){
            syslog.setErrorType(2);
            syslog.setIsState(3);
            syslog.setErrorMsg(ExceptionUtil.stacktraceToString(e));
            log.error("{}，url: 【{}】调用异常: {}", logMessage, url, responseBody);
            log.error("异常堆栈", e);
            throw e;
        }finally {
            syslog.setEndTime(new Date());
            sysInterfaceLogService.updateLog(syslog);
            if (httpResponse != null){
                httpResponse.close();
            }
        }
    }

    public <R, T> T sendPostNotPrintResponseBody(String url, R requestBody, TypeReference<T> resp, String logMessage){
        String responseBody = "";
        HttpResponse httpResponse = null;
        T responseVO;
        try {
            String body = JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty);
            log.info("{}， url：【{}】，请求参数：{}", logMessage, url, body);
            httpResponse = HttpRequest.post(url)
                    .header("Content-Type", "application/json")
                    .body(body)
                    .setConnectionTimeout(ConnectTimeout)
                    .setReadTimeout(ReadTimeout)
                    .execute();
            responseBody = httpResponse.body();
            // log.info("{}， url：【{}】，响应参数：{}", logMessage, url, responseBody);
            responseVO = JSON.parseObject(responseBody, resp);
            return responseVO;
        }catch (Exception e){
            log.error("{}，url: 【{}】，响应参数：{}，调用异常: {}", logMessage, url, responseBody, responseBody);
            log.error("异常堆栈", e);
            throw e;
        }finally {
            if (httpResponse != null){
                httpResponse.close();
            }
        }
    }

    // ============ 以下为 SSL 扩展方法，支持跳过证书验证（自签名场景） ============

    /**
     * 带 SSL 证书验证控制的 POST 请求
     *
     * @param ignoreSsl true 时跳过 SSL 证书验证（适用于自签名证书），false 时使用默认验证
     */
    public <R, T> T sendPost(String url, R requestBody, TypeReference<T> resp, String logMessage, boolean ignoreSsl) {
        return sendPost(url, requestBody, resp, logMessage, ignoreSsl, ReadTimeout);
    }

    /**
     * 带 SSL 证书验证控制和自定义读取超时时间的 POST 请求
     *
     * @param ignoreSsl   true 时跳过 SSL 证书验证（适用于自签名证书），false 时使用默认验证
     * @param readTimeout 读取超时时间（毫秒）
     */
    public <R, T> T sendPost(String url, R requestBody, TypeReference<T> resp, String logMessage, boolean ignoreSsl, int readTimeout) {
        if (!ignoreSsl) {
            return sendPost(url, requestBody, resp, logMessage, readTimeout);
        }
        String responseBody = "";
        HttpResponse httpResponse = null;
        T responseVO;
        String body = JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty);
        SysInterfaceLog syslog = sysInterfaceLogService.insertLog(url, logMessage, body);
        try {
            log.info("{}， url：【{}】，请求参数：{}", logMessage, url, body);
            httpResponse = HttpRequest.post(url)
                    .header("Content-Type", "application/json")
                    .body(body)
                    .setConnectionTimeout(ConnectTimeout)
                    .setReadTimeout(readTimeout)
                    .setSSLSocketFactory(sslContext.getSocketFactory())
                    .setHostnameVerifier(TRUST_ALL_HOSTNAME_VERIFIER)
                    .execute();
            responseBody = httpResponse.body();
            log.info("{}， url：【{}】，响应参数：{}", logMessage, url, responseBody);
            responseVO = JSON.parseObject(responseBody, resp);
            syslog.setReturnMsg(responseBody);
            return responseVO;
        } catch (Exception e) {
            syslog.setErrorType(2);
            syslog.setIsState(3);
            syslog.setErrorMsg(ExceptionUtil.stacktraceToString(e));
            log.error("{}，url: 【{}】调用异常: {}", logMessage, url, responseBody);
            log.error("异常堆栈", e);
            throw e;
        } finally {
            syslog.setEndTime(new Date());
            sysInterfaceLogService.updateLog(syslog);
            if (httpResponse != null) {
                httpResponse.close();
            }
        }
    }

    /**
     * 带 SSL 证书验证控制的 POST 请求（不打印响应体）
     *
     * @param ignoreSsl true 时跳过 SSL 证书验证（适用于自签名证书），false 时使用默认验证
     */
    public <R, T> T sendPostNotPrintResponseBody(String url, R requestBody, TypeReference<T> resp, String logMessage, boolean ignoreSsl) {
        if (!ignoreSsl) {
            return sendPostNotPrintResponseBody(url, requestBody, resp, logMessage);
        }
        String responseBody = "";
        HttpResponse httpResponse = null;
        T responseVO;
        try {
            String body = JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty);
            log.info("{}， url：【{}】，请求参数：{}", logMessage, url, body);
            httpResponse = HttpRequest.post(url)
                    .header("Content-Type", "application/json")
                    .body(body)
                    .setConnectionTimeout(ConnectTimeout)
                    .setReadTimeout(ReadTimeout)
                    .setSSLSocketFactory(sslContext.getSocketFactory())
                    .setHostnameVerifier(TRUST_ALL_HOSTNAME_VERIFIER)
                    .execute();
            responseBody = httpResponse.body();
            responseVO = JSON.parseObject(responseBody, resp);
            return responseVO;
        } catch (Exception e) {
            log.error("{}，url: 【{}】，响应参数：{}，调用异常: {}", logMessage, url, responseBody, responseBody);
            log.error("异常堆栈", e);
            throw e;
        } finally {
            if (httpResponse != null) {
                httpResponse.close();
            }
        }
    }


    /**
     * POST 请求，请求体为**已序列化的原始 JSON 字符串**（不再二次包装），用于报文原样透传场景。
     * <p>
     * 与 {@link #sendPost} 的区别：{@code sendPost} 会把入参对象再序列化一次，
     * 而本方法直接把调用方给的报文字符串作为 body 发送。
     *
     * @param url        请求地址
     * @param rawJsonBody 原始 JSON 报文字符串
     * @param resp       响应类型
     * @param logMessage 日志描述
     * @param ignoreSsl  是否跳过 SSL 校验
     */
    public <T> T sendPostRaw(String url, String rawJsonBody, TypeReference<T> resp, String logMessage, boolean ignoreSsl) {
        String responseBody = "";
        HttpResponse httpResponse = null;
        try {
            log.info("{}， url：【{}】，请求参数：{}", logMessage, url, rawJsonBody);
            HttpRequest request = HttpRequest.post(url)
                    .header("Content-Type", "application/json")
                    .body(rawJsonBody)
                    .setConnectionTimeout(ConnectTimeout)
                    .setReadTimeout(ReadTimeout);
            if (ignoreSsl) {
                request.setSSLSocketFactory(sslContext.getSocketFactory())
                        .setHostnameVerifier(TRUST_ALL_HOSTNAME_VERIFIER);
            }
            httpResponse = request.execute();
            responseBody = httpResponse.body();
            return JSON.parseObject(responseBody, resp);
        } catch (Exception e) {
            log.error("{}，url: 【{}】，响应参数：{}，调用异常: {}", logMessage, url, responseBody, responseBody);
            throw e;
        } finally {
            if (httpResponse != null) {
                httpResponse.close();
            }
        }
    }

    private static final X509TrustManager TRUST_ALL_MANAGER = new X509TrustManager() {
        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType) {
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType) {
        }

        @Override
        public X509Certificate[] getAcceptedIssuers() {
            return new X509Certificate[0];
        }
    };

    private static final HostnameVerifier TRUST_ALL_HOSTNAME_VERIFIER = (hostname, session) -> true;
}
