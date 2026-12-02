package com.hjk.znzj.config.sms;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "sms")
public class SmsProperties {
    private String account = "";
    private String password = "";
    private String userid = "";
    private String signature = "";
    /** 本地联调开关，开启后日志包含实际凭据、号码和正文。 */
    private boolean logRequestCurl = false;
    private String taskIdFile = "./data/sms-task-ids.jsonl";
}
