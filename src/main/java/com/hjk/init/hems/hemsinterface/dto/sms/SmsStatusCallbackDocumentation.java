package com.hjk.init.hems.hemsinterface.dto.sms;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import lombok.Getter;
import lombok.Setter;

/** 仅用于生成 XML 回调的参数文档，实际报文仍由控制器解析。 */
@Getter
@Setter
@XmlRootElement(name = "returnsms")
@Schema(name = "SmsStatusCallback", description = "短信状态报告 XML，根节点为 returnsms")
public class SmsStatusCallbackDocumentation {
    @XmlElement(name = "statusbox")
    @Schema(description = "短信状态记录，可包含多条")
    private List<StatusBox> statusbox;

    @Getter
    @Setter
    @Schema(name = "SmsStatusReport", description = "单条短信状态报告")
    public static class StatusBox {
        @Schema(description = "对应的手机号码", example = "13800000000")
        private String mobile;

        @Schema(description = "同一批短信的任务 ID", example = "1212")
        private String taskid;

        @Schema(description = "状态报告：10 表示发送成功，20 表示发送失败", example = "10")
        private String status;

        @Schema(description = "状态报告时间，格式为 yyyy-MM-dd HH:mm:ss", example = "2018-02-02 22:12:11")
        private String receivetime;

        @Schema(description = "上级网关返回值，不同网关含义不同，仅供参考", example = "DELIVRD")
        private String errorcode;

        @Schema(description = "子号，即自定义扩展号，可为空", example = "01")
        private String extno;
    }
}
