package com.hjk.init.hems.hemsinterface.domain.bo;

import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName QueryPatientCodeRequest.java
 * @Description 查询体检人编号
 * @createTime 2024年08月14日 14:17:00
 */
@Data
public class QueryPatientCodeRequest {

    /**
     * 开始分科完成时间
     */
    private String startTime;

    /**
     * 结束分科完成时间
     */
    private String endTime;

    /**
     * 状态 体检状态 -1=已执行 0=分科审核完 1=初检完 2=终审完
     */
    private Integer state;

    /**
     * 当前页
     */
    private Integer pageNum;

    /**
     * 每页大小
     */
    private Integer pageSize;

    /**
     * 体检人编号
     */
    private String patientCode;

    /**
     * 体检人编号集合
     */
    private List<String> patientCodes;

    /**
     * 体检人id
     */
    private String patientId;

    /**
     * 体检次数
     */
    private String visitId;

    /**
     * 单位id
     */
    private String orgId;

    /**
     * 单位体检次数
     */
    private String orgVisitId;

    @Schema(description = "开始分科完成时间")
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    private String startDate;

    @Schema(description = "结束分科完成时间")
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    private String endDate;

    @Schema(description = "分配状态 1=分科分配完成 2=初检分配完成")
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    private Integer assignState;
}
