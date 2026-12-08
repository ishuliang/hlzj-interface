package com.hjk.init.hems.hemsinterface.dto.sms;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SendSmsRequest {
    private String mobile;
    private String content;
    private String sendTime;
    private String extno;
}
