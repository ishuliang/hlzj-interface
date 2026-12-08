package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

/**
 * 天方达体检号查询返回DTO
 * 对应视图：futian_user.TJ_TDJB
 *
 * @author zlp
 * @since 2026/8/17
 */
@Data
public class TianfangdaPatientCodeDTO {

    /**
     * 分科开始时间 (TJRQ)
     */
    private String deptStartTime;

    /**
     * 分科完成时间 (FirstAuditDate)
     */
    private String deptFinishTime;

    /**
     * 是否终审 (UltimateReview)
     */
    private String isFinalAudit;

    /**
     * 是否总检 (SUMOVER)
     */
    private String isSumInspect;

    /**
     * 体检号 (DJLSH)
     */
    private String patientCode;

    /**
     * 人员编号 (RYBH)
     */
    private String personCode;
}
