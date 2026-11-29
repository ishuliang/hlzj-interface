package com.hjk.init.hems.hemsinterface.domain.vo;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ReportStatusInfoVO.java
 * @Description 报告状态
 * @createTime 2024年10月14日 16:22:00
 */
@Data
public class ReportStatusInfoVO {

    /**
     * 报告编号
     */
    private String patientCode;


    /**
     * 分科状态 1=完成 0=未完成
     */
    private String departmentStatus;

    /**
     * 分科日期
     */
    private String departmentDate;

    /**
     * 初检状态 1=完成 0=未完成
     */
    private String firstCheckStatus;

    /**
     * 初检医生id
     */
    private String firstCheckDoctorId;

    /**
     * 初检日期
     */
    private String firstCheckDate;

    /**
     * 初检时间
     */
    private String firstCheckTime;

    /**
     * 终审状态 1=完成 0=未完成
     */
    private String finalCheckStatus;

    /**
     * 终审医生id
     */
    private String finalCheckDoctorId;

    /**
     * 终审日期
     */
    private String finalCheckDate;

    /**
     * 终审时间
     */
    private String finalCheckTime;
}
