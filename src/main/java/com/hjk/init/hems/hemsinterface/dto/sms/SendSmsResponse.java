package com.hjk.init.hems.hemsinterface.dto.sms;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@SuppressWarnings("all")
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SendSmsResponse {
    private String returnstatus;
    private String message;
    private String remainpoint;
    @JsonProperty("taskID")
    private String taskId;
    private String successCounts;

    public boolean hasSuccess() {
        return "Success".equals(returnstatus);
    }

    public boolean hasFailed() {
        return "Fail".equals(returnstatus) || "Faild".equals(returnstatus);
    }
}
