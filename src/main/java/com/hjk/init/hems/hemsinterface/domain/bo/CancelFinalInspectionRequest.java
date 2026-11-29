package com.hjk.init.hems.hemsinterface.domain.bo;

import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlType;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-27 17:02
 */
@XmlRootElement(name = "REQUEST")
@XmlType(propOrder = { "serverId", "messageId", "param" })
public class CancelFinalInspectionRequest {

    private Integer serverId;

    private String messageId;

    private CancelFinalInspectionRequestParam param;

    public Integer getServerId() {
        return serverId;
    }

    @XmlElement(name = "SERVER_ID")
    public void setServerId(Integer serverId) {
        this.serverId = serverId;
    }

    public String getMessageId() {
        return messageId;
    }

    @XmlElement(name = "MESSAGE_ID")
    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public CancelFinalInspectionRequestParam getParam() {
        return param;
    }

    @XmlElement(name = "PARALIST")
    public void setParam(CancelFinalInspectionRequestParam param) {
        this.param = param;
    }
}
