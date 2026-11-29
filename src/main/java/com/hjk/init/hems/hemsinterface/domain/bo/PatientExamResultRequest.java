package com.hjk.init.hems.hemsinterface.domain.bo;

import lombok.Data;

import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlType;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-19 09:42
 */
@XmlRootElement(name = "REQUEST")
@XmlType(propOrder = { "serverId", "messageId", "param" })
public class PatientExamResultRequest {

    private Integer serverId;

    private String messageId;

    private PatientExamResultRequestParam param;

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

    public PatientExamResultRequestParam getParam() {
        return param;
    }

    @XmlElement(name = "PARALIST")
    public void setParam(PatientExamResultRequestParam param) {
        this.param = param;
    }
}
