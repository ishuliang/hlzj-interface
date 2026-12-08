package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import lombok.Data;
import javax.validation.constraints.NotBlank;

@Data
public class KangpingReportRangeRequest {
    @NotBlank
    private String startTime;
    @NotBlank
    private String endTime;
}
