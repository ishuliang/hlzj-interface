package com.hjk.init.hems.hemsinterface.domain.bo;

import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-19 10:18
 */
@XmlRootElement(name = "RESPONSE")
public class CommonResultResponse {

    private String status;

    private String message;

    private String result;

    @XmlElement(name = "STATUS")
    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @XmlElement(name = "ERROR_MESSAGE")
    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    @XmlElement(name = "RESPONSE_RESULT")

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }
}
