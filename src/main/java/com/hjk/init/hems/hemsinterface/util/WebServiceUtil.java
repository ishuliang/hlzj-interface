package com.hjk.init.hems.hemsinterface.util;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;

import javax.xml.bind.JAXBContext;
import javax.xml.bind.JAXBException;
import javax.xml.bind.Unmarshaller;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlValue;
import java.io.StringReader;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-19 10:10
 */
@Slf4j
public class WebServiceUtil {

    public static String requestWebService(String requestParam) {
        String url = "http://172.18.1.116:91/Service.asmx/MessageServerXML";
//        String url = "https://apifoxmock.com/m1/2994398-0-default/MessageServerXML"; // mock
        String formatRequestParam = requestParam.replaceAll("\\s+", "");
        try {
//            requestParam = "requestXML=" + URLEncoder.encode(requestParam, "UTF-8");
            requestParam = "requestXML=" + URLEncoder.encode(formatRequestParam, StandardCharsets.UTF_8.toString());
//            log.info("调用三方接口实际入参：" + requestParam);
            HttpResponse response = HttpRequest.post(url)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .body(requestParam)
                    .setConnectionTimeout(3000)
                    .execute();
            String responseBody = response.body();
            return responseBody;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    public static String requestTestWebService(String requestParam) {
        String url = "http://172.18.1.116:92/Service.asmx/MessageServerXML";
//        String url = "https://apifoxmock.com/m1/2994398-0-default/MessageServerXML"; // mock
        String formatRequestParam = requestParam.replaceAll("\\s+", "");
        try {
//            requestParam = "requestXML=" + URLEncoder.encode(requestParam, "UTF-8");
            requestParam = "requestXML=" + URLEncoder.encode(formatRequestParam, StandardCharsets.UTF_8.toString());
//            log.info("调用三方接口实际入参：" + requestParam);
            HttpResponse response = HttpRequest.post(url)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .body(requestParam)
                    .setConnectionTimeout(3000)
                    .execute();
            String responseBody = response.body();
            return responseBody;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static String extractContentFromXML(String xml) throws JAXBException {
        JAXBContext jaxbContext = JAXBContext.newInstance(StringWrapper.class);
        Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
        StringWrapper wrapper = (StringWrapper) unmarshaller.unmarshal(new StringReader(xml));
        return wrapper.getContent();
    }

    @XmlRootElement(name = "string", namespace = "http://tempuri.org/")
    public static class StringWrapper {
        private String content;

        @XmlValue
        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }

}
