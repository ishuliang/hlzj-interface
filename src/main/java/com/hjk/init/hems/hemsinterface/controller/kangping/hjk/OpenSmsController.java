package com.hjk.init.hems.hemsinterface.controller.kangping.hjk;

import com.hjk.init.hems.hemsinterface.common.Constants;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import javax.servlet.http.HttpServletRequest;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.helpers.DefaultHandler;

@Slf4j
@RestController

@org.springframework.context.annotation.Profile({"shijitan", "shijitan-dev"})
public class OpenSmsController {

    /**
     * 接收短信平台推送的 XML 状态报告，支持一次推送多条 statusbox 记录。
     * <p>入口仅记录报文长度；状态 10 表示发送成功，使用 info 日志记录脱敏手机号和状态时间；
     * 状态 20 表示发送失败，其他状态视为异常，均使用 error 日志记录手机号、状态及状态时间。
     * 当前仅记录日志，不执行业务处理；接收或解析异常时记录 error 日志，仍确认接收成功。</p>
     *
     * @param request 短信平台的 HTTP 回调请求，请求体为 UTF-8 编码的 returnsms XML 报文
     * @return 固定返回纯文本 {@code "1"}，表示接收成功，短信平台无需重试
     */

    @PostMapping(value = Constants.OPEN_SMS, produces = "text/plain;charset=UTF-8")
    public String receiveStatus(HttpServletRequest request) {
        try {
            String body = StreamUtils.copyToString(request.getInputStream(), StandardCharsets.UTF_8);
            log.debug("module=sms operation=statusCallback bodyLength={}", body.length());

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new DefaultHandler());
            Document document = builder.parse(new InputSource(new StringReader(body)));
            NodeList reports = document.getElementsByTagName("statusbox");
            for (int i = 0; i < reports.getLength(); i++) {
                Element report = (Element) reports.item(i);
                String mobile = text(report, "mobile").replaceAll("(?<=.{3}).(?=.{4})", "*");
                String status = text(report, "status");
                String receiveTime = text(report, "receivetime");
                String taskId = text(report, "taskid");
                String errorCode = text(report, "errorcode");
                String extNo = text(report, "extno");
                if ("10".equals(status)) {
                    log.info("短信发送成功，手机号={}，状态时间={}，状态={}，任务ID={}，网关返回值={}，扩展号={}",
                            mobile, receiveTime, status, taskId, errorCode, extNo);
                } else {
                    log.error("短信发送失败或状态异常，手机号={}，状态时间={}，状态={}，任务ID={}，网关返回值={}，扩展号={}",
                            mobile, receiveTime, status, taskId, errorCode, extNo);
                }
            }
        } catch (Exception failure) {
            log.error("短信状态推送接收或解析异常，当前仍返回接收成功", failure);
        }
        return "1";
    }

    private String text(Element report, String name) {
        NodeList nodes = report.getElementsByTagName(name);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().trim();
    }
}
