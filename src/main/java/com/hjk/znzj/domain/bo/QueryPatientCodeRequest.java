package com.hjk.znzj.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Data;

/** 保留原查询接口入参；报告编号查询使用 startTime、endTime 和 state。 */
@Data
public class QueryPatientCodeRequest {
    @Schema(description = "开始分科完成时间")
    private String startDate;
    @Schema(description = "结束分科完成时间")
    private String endDate;
    @Schema(description = "体检状态 1=分科审核完 2=初检完 3=终审完")
    private Integer state;
    @Schema(description = "分配状态 1=分科分配完成 2=初检分配完成")
    private Integer assignState;

}
