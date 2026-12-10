package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import lombok.Data;
import javax.validation.constraints.NotBlank;

@Data
public class KangpingReportRangeRequest {
    @NotBlank
    private String startTime;
    @NotBlank
    private String endTime;
    /** 报告状态字典值：1、2、3、5；未传或为空时默认为 1。 */
    private Integer state;
}
