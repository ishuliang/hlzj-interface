package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName TrReportInfoDTO.java
 * @Description 体软报告信息
 * @createTime 2024年09月04日 11:12:00
 */
@Data
public class TrReportInfoDTO {

    /**
     * 报告编号
     */
    private String patientCode;

    /**
     * 分科完成状态 0=未完成 1=完成
     */
    private Long departmentState;

    /**
     * 分科完成时间
     */
    private String departmentTime;

    /**
     * 初检完成状态 0=未完成 1=完成
     */
    private Long firstCheckState;

    /**
     * 初检完成时间
     */
    private String firstCheckTime;

    /**
     * 终检完成状态 0=未完成 1=完成
     */
    private Long finalCheckState;

    /**
     * 终检完成时间
     */
    private String finalCheckTime;

    /**
     * 0=未导入 1=已导入
     */
    private Long importState;

}
