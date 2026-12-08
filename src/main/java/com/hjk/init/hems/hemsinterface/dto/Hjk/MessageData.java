package com.hjk.init.hems.hemsinterface.dto.Hjk;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MessageData {
    @Schema(description = "体检人名称", example = "张三")
    private String patientName;
    @Schema(description = "接收短信的手机号", required = true, example = "13800000000")
    private String phone;
    @Schema(description = "短信内容", required = true, example = "请及时完成上报。")
    private String content;
}
