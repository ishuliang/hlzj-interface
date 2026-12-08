package com.hjk.init.hems.hemsinterface.service.donghua;

import cn.hutool.core.exceptions.ExceptionUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.DonghuaApiProperties;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.RequestSubmitNewResult;
import com.hjk.init.hems.hemsinterface.domain.bo.donghua.ThirdConstant;
import com.hjk.init.hems.hemsinterface.domain.tr.SysInterfaceLog;
import com.hjk.init.hems.hemsinterface.service.SysInterfaceLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.annotation.Resource;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.Date;

/**
 * 东华体软 PUB0132 WebService 调用器（方法 RequestSubmitNew）。
 * <p>
 * XML 处理统一使用 JDK 自带 JAXP(DOM)：请求报文用 DOM 构建、应答用 DOM 解析
 * （不再使用正则；{@code <![CDATA[ ]]>} 由 DOM 文本节点自动还原）。
 * <p>
 * 请求体：
 * <pre>
 * &lt;s0:RequestSubmitNew xmlns:s0="http://www.dhcc.com.cn"&gt;
 *   &lt;s0:RequestCode&gt;RP007&lt;/s0:RequestCode&gt;
 *   &lt;s0:RequestParam&gt;&lt;![CDATA[{"regNo":"",...}]]&gt;&lt;/s0:RequestParam&gt;
 * &lt;/s0:RequestSubmitNew&gt;
 * </pre>
 * 应答元素 {@code RequestSubmitNewResult}（CDATA 内为 JSON），即 {@link RequestSubmitNewResult}：
 * <pre>{"ResultCode":0,"ResultDesc":"成功","ResultList":[...]}</pre>
 * <p>
 * 日志（参考 HttpRequestUtil）：
 * · 默认：打印出入参 + 记录三方调用日志表 SysInterfaceLog（interface_name=调用方法名 RequestSubmitNew，
 *   interface_desc=中文业务描述，如「东华 查询分科结果(RP001)」）；
 * · NotPrintResponseBody 变体（响应体大时）：不打印响应，**也不写 sys_interface_log**。
 *
 * @author zlp
 * @description 东华 PUB0132 RequestSubmitNew SOAP 调用器
 */
@Slf4j
@Component("donghuaWebServiceClient")
public class DonghuaWebServiceClient {

    private static final int CONNECT_TIMEOUT = 5000;
    private static final int READ_TIMEOUT = 60000;

    /** SOAP 1.1 信封命名空间 */
    private static final String SOAP_ENVELOPE_NS = "http://schemas.xmlsoap.org/soap/envelope/";
    /** 应答结果元素名（按 localName 匹配，兼容任意命名空间前缀） */
    private static final String RESULT_LOCAL_NAME = "RequestSubmitNewResult";
    /** 调用方法名，写入 sys_interface_log.interface_name */
    static final String WS_METHOD_NAME = "RequestSubmitNew";

    @Resource
    private DonghuaApiProperties donghuaApiProperties;
    @Resource
    private SysInterfaceLogService sysInterfaceLogService;

    /**
     * WebService 完整地址：优先使用 hospital.api.ws-url 配置，否则 apiHost + WS_SERVICE_PATH
     */
    public String serviceUrl() {
        if (StrUtil.isNotBlank(donghuaApiProperties.getWsUrl())) {
            return donghuaApiProperties.getWsUrl();
        }
        return donghuaApiProperties.getApiHost() + ThirdConstant.WS_SERVICE_PATH;
    }

    /**
     * RequestCode → 中文业务描述，写入 sys_interface_log.interface_desc（文案取自《东华体软主检接口文档》章节名）
     */
    static String describeRequestCode(String requestCode) {
        if (StrUtil.isBlank(requestCode)) {
            return "东华 未知业务码";
        }
        switch (requestCode) {
            case ThirdConstant.RP_QUERY_FENKE_RESULT:
                return "东华 查询分科结果(RP001)";
            case ThirdConstant.RP_QUERY_STATION_LIST:
                return "东华 查询站点列表(RP002)";
            case ThirdConstant.RP_QUERY_CONCLUSION_LEVEL:
                return "东华 查询结论建议级别(RP003)";
            case ThirdConstant.RP_QUERY_CONCLUSION_LIB:
                return "东华 查询结论建议库(RP004)";
            case ThirdConstant.RP_PUSH_REPORT:
                return "东华 回传总检结果(RP005)";
            case ThirdConstant.RP_STATUS_CHANGE:
                return "东华 状态变更(RP006)";
            case ThirdConstant.RP_QUERY_REPORT_RECORDS:
                return "东华 查询总检记录(RP007)";
            default:
                return "东华 " + requestCode;
        }
    }

    /**
     * 调用 RequestSubmitNew 并解析应答为 {@link RequestSubmitNewResult}（打印出入参 + 记录日志表）；失败/无应答返回 null
     */
    public RequestSubmitNewResult requestSubmitNew(String requestCode, Object requestParam) {
        return requestSubmitNew(requestCode, requestParam, true);
    }

    /**
     * 调用 RequestSubmitNew 并解析应答（不打印响应体，适用于响应较大的接口；同时不写 sys_interface_log）
     */
    public RequestSubmitNewResult requestSubmitNewNotPrintResponseBody(String requestCode, Object requestParam) {
        return requestSubmitNew(requestCode, requestParam, false);
    }

    /**
     * 调用 RequestSubmitNew 并解析应答
     *
     * @param printResponse 是否打印响应体（false 时不打印，避免超大响应刷日志）
     */
    public RequestSubmitNewResult requestSubmitNew(String requestCode, Object requestParam, boolean printResponse) {
        String resultText = requestSubmitNewRaw(requestCode, requestParam, printResponse);
        if (StrUtil.isBlank(resultText)) {
            return null;
        }
        try {
            return JSON.parseObject(resultText, RequestSubmitNewResult.class);
        } catch (Exception e) {
            log.error("东华 RequestSubmitNew({}) 应答JSON解析失败: {}", requestCode, resultText, e);
            return null;
        }
    }

    /**
     * 调用 RequestSubmitNew，返回 RequestSubmitNewResult 元素的原始 JSON 文本（打印出入参 + 记录日志表）；异常/无应答返回 null
     */
    public String requestSubmitNewRaw(String requestCode, Object requestParam) {
        return requestSubmitNewRaw(requestCode, requestParam, true);
    }

    /**
     * 调用 RequestSubmitNew，不打印响应体（同时不写 sys_interface_log）
     */
    public String requestSubmitNewRawNotPrintResponseBody(String requestCode, Object requestParam) {
        return requestSubmitNewRaw(requestCode, requestParam, false);
    }

    /**
     * 调用 RequestSubmitNew 核心实现：DOM 构建报文、按需打印出入参、按需记录 SysInterfaceLog
     * <p>日志策略（与 HttpRequestUtil 一致）：
     * printResponse=true → 打印出入参 + 记录/更新 sys_interface_log；
     * printResponse=false（NotPrintResponseBody 变体）→ 只打印请求，**不打印响应且不写 sys_interface_log**。</p>
     */
    protected String requestSubmitNewRaw(String requestCode, Object requestParam, boolean printResponse) {
        String url = serviceUrl();
        String paramJson = requestParam == null ? "{}" : JSON.toJSONString(requestParam,
                SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty);
        String envelope = buildEnvelope(requestCode, paramJson);
        String soapAction = ThirdConstant.WS_SOAP_ACTION;
        String logMessage = "东华 " + WS_METHOD_NAME + "(" + requestCode + ")";
        String responseBody = "";
        HttpResponse httpResponse = null;
        // 不打印响应时同样不落 sys_interface_log（参考 HttpRequestUtil.sendPostNotPrintResponseBody）
        // sys_interface_log 字段约定：interface_name=调用方法名；interface_desc=中文业务描述
        SysInterfaceLog syslog = null;
        if (printResponse) {
            syslog = sysInterfaceLogService.insertLog(url, describeRequestCode(requestCode), paramJson);
            syslog.setInterfaceName(WS_METHOD_NAME);
        }
        try {
            log.info("{}， url：【{}】，请求参数：{}", logMessage, url, paramJson);
            httpResponse = HttpRequest.post(url)
                    .header("Content-Type", "text/xml; charset=utf-8")
                    .header("SOAPAction", "\"" + soapAction + "\"")
                    .body(envelope)
                    .setConnectionTimeout(CONNECT_TIMEOUT)
                    .setReadTimeout(READ_TIMEOUT)
                    .execute();
            responseBody = httpResponse.body();
            if (printResponse) {
                log.info("{}， url：【{}】，响应参数：{}", logMessage, url, responseBody);
                syslog.setReturnMsg(responseBody);
            } else {
                log.info("{}， url：【{}】，响应体较大，不打印响应(不写日志表)", logMessage, url);
            }
            return extractRequestSubmitNewResult(responseBody);
        } catch (Exception e) {
            if (syslog != null) {
                syslog.setErrorType(2);
                syslog.setIsState(3);
                syslog.setErrorMsg(ExceptionUtil.stacktraceToString(e));
            }
            log.error("{}，url: 【{}】调用异常: {}", logMessage, url, responseBody);
            log.error("异常堆栈", e);
            return null;
        } finally {
            if (syslog != null) {
                syslog.setEndTime(new Date());
                sysInterfaceLogService.updateLog(syslog);
            }
            if (httpResponse != null) {
                httpResponse.close();
            }
        }
    }

    /**
     * 用 DOM 构建 document/literal 的 SOAP1.1 Envelope（RequestSubmitNew）
     */
    protected String buildEnvelope(String requestCode, String paramJson) {
        try {
            Document document = newDocumentBuilder().newDocument();
            Element envelope = document.createElementNS(SOAP_ENVELOPE_NS, "soap:Envelope");
            envelope.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, "xmlns:soap", SOAP_ENVELOPE_NS);
            envelope.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, "xmlns:s0", ThirdConstant.WS_NAMESPACE);

            Element body = document.createElementNS(SOAP_ENVELOPE_NS, "soap:Body");
            Element request = document.createElementNS(ThirdConstant.WS_NAMESPACE, "s0:RequestSubmitNew");

            Element code = document.createElementNS(ThirdConstant.WS_NAMESPACE, "s0:RequestCode");
            code.setTextContent(requestCode == null ? "" : requestCode);
            Element param = document.createElementNS(ThirdConstant.WS_NAMESPACE, "s0:RequestParam");
            appendCData(document, param, paramJson);

            request.appendChild(code);
            request.appendChild(param);
            body.appendChild(request);
            envelope.appendChild(body);
            document.appendChild(envelope);

            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
            StringWriter writer = new StringWriter();
            transformer.transform(new DOMSource(document), new StreamResult(writer));
            return writer.toString();
        } catch (Exception e) {
            throw new IllegalStateException("构建 RequestSubmitNew SOAP 报文失败", e);
        }
    }

    /**
     * 用 DOM 解析 SOAP 应答，取出 RequestSubmitNewResult 的文本内容。
     * <p>CDATA 段会作为文本节点自动合并，无需手工剥离；按 localName 匹配，兼容命名空间前缀。</p>
     * <p>包级可见，便于单元测试。</p>
     */
    String extractRequestSubmitNewResult(String soapBody) {
        if (StrUtil.isBlank(soapBody)) {
            return null;
        }
        try {
            Document document = newDocumentBuilder().parse(new InputSource(new StringReader(soapBody)));
            NodeList nodes = document.getElementsByTagNameNS("*", RESULT_LOCAL_NAME);
            if (nodes.getLength() == 0) {
                nodes = document.getElementsByTagName(RESULT_LOCAL_NAME);
            }
            if (nodes.getLength() == 0) {
                return null;
            }
            Node node = nodes.item(0);
            String content = node.getTextContent();
            return content == null ? null : content.trim();
        } catch (Exception e) {
            log.error("东华 SOAP 应答 XML 解析失败: {}", StrUtil.maxLength(soapBody, 500), e);
            return null;
        }
    }

    /**
     * 安全写入 CDATA：内容若含 "]]>" 会拆分为多段 CDATA，避免 DOMException
     */
    private void appendCData(Document document, Element element, String content) {
        String text = content == null ? "" : content;
        if (text.contains("]]>")) {
            // 将 ]]> 拆分为 ]]]]><![CDATA[>
            text = text.replace("]]>", "]]]]><![CDATA[>");
        }
        element.appendChild(document.createCDATASection(text));
    }

    /**
     * 关闭外部实体的 DOM 解析器（防 XXE），并开启命名空间感知
     */
    private DocumentBuilder newDocumentBuilder() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        setFeatureQuietly(factory, XMLConstants.FEATURE_SECURE_PROCESSING, true);
        setFeatureQuietly(factory, "http://apache.org/xml/features/disallow-doctype-decl", true);
        setFeatureQuietly(factory, "http://xml.org/sax/features/external-general-entities", false);
        setFeatureQuietly(factory, "http://xml.org/sax/features/external-parameter-entities", false);
        setFeatureQuietly(factory, "http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        factory.setExpandEntityReferences(false);
        return factory.newDocumentBuilder();
    }

    private void setFeatureQuietly(DocumentBuilderFactory factory, String feature, boolean value) {
        try {
            factory.setFeature(feature, value);
        } catch (Exception ignore) {
            // 部分解析器不支持该 feature，忽略
        }
    }
}
