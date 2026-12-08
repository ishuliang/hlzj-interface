package com.hjk.init.hems.hemsinterface.domain.bo;

import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlType;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-28 09:36
 */
@XmlRootElement(name = "REQUEST")
@XmlType(propOrder = { "serverId", "messageId", "param" })
public class SyncMainConclusionRequest {

    private Integer serverId;

    private String messageId;

    private SyncMainConclusionRequestParam param;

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

    public SyncMainConclusionRequestParam getParam() {
        return param;
    }

    @XmlElement(name = "PARALIST")
    public void setParam(SyncMainConclusionRequestParam param) {
        this.param = param;
    }
}
