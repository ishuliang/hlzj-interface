package com.hjk.init.hems.hemsinterface.util;

import org.apache.commons.io.IOUtils;
import org.apache.http.NameValuePair;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpRequestBase;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.config.Registry;
import org.apache.http.config.RegistryBuilder;
import org.apache.http.conn.socket.ConnectionSocketFactory;
import org.apache.http.conn.socket.PlainConnectionSocketFactory;
import org.apache.http.conn.ssl.SSLConnectionSocketFactory;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.apache.http.message.BasicNameValuePair;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

import javax.net.ssl.*;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.security.KeyManagementException;
import java.security.KeyStore;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TimerTask;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class HttpPoolClientUtil {

    //最大连接数
    private final static int MaxTotal = 20;
    //最大并发数
    private final static int DefaultMaxPerRoute = 10;
    private final static int ConnectTimeout = 30000;
    private final static int ConnectionRequestTimeout = 30000;
    private final static int SocketTimeout = 30000;
    private final static int ReTryCount = 2;
    private final static long IdleTimeOut = 30000L;
    private final static String DefaultEncoding = "UTF-8";
    private static PoolingHttpClientConnectionManager manager;
    private static ScheduledExecutorService monitorExecutor;


    /**
     * @description:内部类单例httpClient
     **/
    public static class HttpClientHelper {
        public static CloseableHttpClient httpClient;
        private final static Object syncLock = new Object();

        static {
            synchronized (syncLock) {
                if (httpClient == null) {
                    setHttpclient();
                }
                //开启监控线程,对异常和空闲线程进行关闭
                monitorExecutor = Executors.newScheduledThreadPool(1);
                monitorExecutor.scheduleAtFixedRate(new TimerTask() {
                    @Override
                    public void run() {
                        //关闭异常连接
                        manager.closeExpiredConnections();
                        //关闭空闲连接
                        manager.closeIdleConnections(IdleTimeOut, TimeUnit.MILLISECONDS);
                    }
                }, IdleTimeOut, IdleTimeOut, TimeUnit.MILLISECONDS);
                System.out.println("===获取httpClient实例====" + httpClient.toString());
            }
        }
    }

    public static void setHttpclient() {
        HttpClientHelper.httpClient = HttpClients.custom()
                //设置连接池管理类
                .setConnectionManager(getClientConnectionManager())
                //设置默认请求配置信息
                .setDefaultRequestConfig(setRequestConfig(getRequestConfigBuilder()))
                //设置请求失败时是否重试，及重试次数
//                .setRetryHandler(new DefaultHttpRequestRetryHandler(ReTryCount, true))
                .setConnectionManagerShared(true)
                .build();
    }

    /**
     * @description:实例化连接池管理类
     **/
    public static PoolingHttpClientConnectionManager getClientConnectionManager() {
        try {
            SSLContext sslCtx = SSLContext.getInstance("TLS");
            KeyManager[] keymanagers = getKeymanagers();
            X509TrustManager customTm = getTrustManager();
            TrustManager[] trustManagers = customTm == null ? null : new TrustManager[]{customTm};
            sslCtx.init(keymanagers, trustManagers, null);
            SSLConnectionSocketFactory sslConnectionFactory = new SSLConnectionSocketFactory(sslCtx);
            Registry<ConnectionSocketFactory> registry = RegistryBuilder.<ConnectionSocketFactory>create().register("https", sslConnectionFactory).register("http", new PlainConnectionSocketFactory()).build();
            manager = new PoolingHttpClientConnectionManager(registry);
            //整个连接池最大连接数
            manager.setMaxTotal(MaxTotal);
            //每个目标服务，最大连接数
            manager.setDefaultMaxPerRoute(DefaultMaxPerRoute);
        } catch (NoSuchAlgorithmException | KeyManagementException e) {
            throw new RuntimeException(e);
        }
        return manager;
    }

    private static X509TrustManager getTrustManager() {
        try {
            Resource resource = new ClassPathResource("hlcacerts.jks");
            InputStream is = resource.getInputStream();
            TrustManagerFactory tmf = TrustManagerFactory
                    .getInstance(TrustManagerFactory.getDefaultAlgorithm());
            tmf.init((KeyStore) null);
            X509TrustManager defaultTm = null;
            for (TrustManager tm : tmf.getTrustManagers()) {
                if (tm instanceof X509TrustManager) {
                    defaultTm = (X509TrustManager) tm;
                    break;
                }
            }
            KeyStore myTrustStore = KeyStore.getInstance(KeyStore.getDefaultType());
            myTrustStore.load(is, "123456".toCharArray());
            is.close();
            tmf = TrustManagerFactory
                    .getInstance(TrustManagerFactory.getDefaultAlgorithm());
            tmf.init(myTrustStore);
            X509TrustManager myTm = null;
            for (TrustManager tm : tmf.getTrustManagers()) {
                if (tm instanceof X509TrustManager) {
                    myTm = (X509TrustManager) tm;
                    break;
                }
            }
            final X509TrustManager finalDefaultTm = defaultTm;
            final X509TrustManager finalMyTm = myTm;
            X509TrustManager customTm = new X509TrustManager() {
                @Override
                public X509Certificate[] getAcceptedIssuers() {
                    return finalDefaultTm.getAcceptedIssuers();
                }

                @Override
                public void checkServerTrusted(X509Certificate[] chain,
                                               String authType) throws CertificateException {
                    try {
                        finalMyTm.checkServerTrusted(chain, authType);
                    } catch (CertificateException e) {
                        finalDefaultTm.checkServerTrusted(chain, authType);
                    }
                }

                @Override
                public void checkClientTrusted(X509Certificate[] chain,
                                               String authType) throws CertificateException {
                    finalDefaultTm.checkClientTrusted(chain, authType);
                }
            };
            return customTm;
        } catch (Exception e) {

        }
        return null;
    }

    private static KeyManager[] getKeymanagers() {
        try {
            Resource resource = new ClassPathResource("yyecclientca.pfx");
            InputStream is = resource.getInputStream();
            KeyStore clientStore = KeyStore.getInstance("PKCS12");
            clientStore.load(is, "895423".toCharArray());
            is.close();
            KeyManagerFactory kmfactory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            kmfactory.init(clientStore, "895423".toCharArray());
            KeyManager[] keymanagers = kmfactory.getKeyManagers();
            return keymanagers;
        } catch (Exception e) {

        }
        return null;
    }

    private static RequestConfig setRequestConfig(RequestConfig.Builder builder) {
        return builder.build();
    }

    public static RequestConfig.Builder getRequestConfigBuilder() {
        RequestConfig.Builder builder = RequestConfig.custom();
        builder.setConnectTimeout(ConnectTimeout)
                .setConnectionRequestTimeout(ConnectionRequestTimeout)
                .setSocketTimeout(SocketTimeout);
        return builder;
    }

    public static RequestConfig.Builder getRequestConfigBuilder(int timeout) {
        RequestConfig.Builder builder = RequestConfig.custom();
        builder.setConnectTimeout(timeout)
                .setConnectionRequestTimeout(timeout)
                .setSocketTimeout(timeout);
        return builder;
    }

    /**
     * @description:doPost请求
     **/
    public static String doPost(String url, Map<String, String> params) {
        HttpPost post = new HttpPost(url);
        CloseableHttpClient httpClient = HttpClientHelper.httpClient;
        post.setConfig(setRequestConfig(getRequestConfigBuilder()));
        if (!(params == null || params.size() == 0)) {
            UrlEncodedFormEntity formEntity = getFormEntity(params);
            post.setEntity(formEntity);
        }
        CloseableHttpResponse response = null;
        InputStream content = null;
        try {
            response = httpClient.execute(post);
            if (response != null) {
                content = response.getEntity().getContent();
                return IOUtils.toString(content, DefaultEncoding);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            closeConnect(content, response);
        }
        return null;
    }

    public static String doPost(String url) {
        return doPost(url, null);
    }

    /**
     * @description：doGet请求
     **/
    public static String doGet(String url, Map<String, String> params) throws Exception {
        URIBuilder builder = new URIBuilder(url);
        if (!(params == null || params.size() == 0)) {
            params.forEach(builder::setParameter);
        }
        return doGet(builder.build().toString());
    }

    public static String doGet(String url) {
        HttpRequestBase get = new HttpGet(url);
        get.setConfig(setRequestConfig(getRequestConfigBuilder()));
        CloseableHttpClient httpClient = HttpClientHelper.httpClient;
        CloseableHttpResponse response = null;
        InputStream content = null;
        try {
            response = httpClient.execute(get);
            if (response != null) {
                content = response.getEntity().getContent();
                return IOUtils.toString(content, DefaultEncoding);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            closeConnect(content, response);
        }
        return null;
    }

    public static void closeConnect(InputStream in, CloseableHttpResponse reponse) {
        try {
            if (in != null) {
                in.close();
            }
            if (reponse != null) {
                reponse.close();
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * @description:构建form表单对象
     **/
    private static UrlEncodedFormEntity getFormEntity(Map<String, String> params) {
        UrlEncodedFormEntity formEntity = null;
        try {
            List<NameValuePair> pairList = new ArrayList<>();
            params.forEach((key, value) -> pairList.add(new BasicNameValuePair(key, value)));
            formEntity = new UrlEncodedFormEntity(pairList, DefaultEncoding);
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException(e);
        }
        return formEntity;
    }
}
