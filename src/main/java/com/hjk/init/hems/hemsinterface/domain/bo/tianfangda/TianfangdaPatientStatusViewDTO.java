package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

/**
 * 天方达体检人状态视图查询DTO
 * 对应视图：futian_user.V_HL_AI_DJLSH_MXJG（每个体检号只取第一条）
 *
 * @author zlp
 * @since 2026/8/20
 */
@Data
public class TianfangdaPatientStatusViewDTO {

    /**
     * 体检号
     */
    private String patientCode;

    /**
     * 是否终审
     */
    private String isFinalAudit;

    /**
     * 是否总检
     */
    private String isSumInspect;

    /**
     * 初检医生编码
     */
    private String firstAuditDoc;

    /**
     * 初检医生名称
     */
    private String firstAuditDocName;

    /**
     * 初检时间
     */
    private String firstAuditDate;

    /**
     * 终检医生编码
     */
    private String generalAuditDoc;

    /**
     * 终检医生名称
     */
    private String generalAuditDocName;

    /**
     * 终检时间
     */
    private String generalAuditDate;
}
