package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import lombok.Data;
import javax.validation.constraints.NotBlank;

@Data
public class KangpingReportRangeRequest {
    @NotBlank
    private String startTime;
    @NotBlank
    private String endTime;
    /** 体检号查询状态；未传或为空时使用 3。 */
    private Integer state;
}
