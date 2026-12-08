package com.hjk.init.hems.hemsinterface.domain.dto;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import lombok.Data;

import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ReportAuditInfoDTO.java
 * @Description 报告审核信息
 *     "firstCheckAssignId": "string",
 *     "firstCheckAssignTIme": "string",
 *     "firstCheckOperateId": "string",
 *     "firstCheckOperateTime": "string",
 *     "finalCheckAssignId": "string",
 *     "finalCheckAssignTIme": "string",
 *     "finalCheckOperateId": "string",
 *     "finalCheckOperateTime": "string",
 *     "rejectInfos": [
 *       {
 *         "rejectOperateId": "string",
 *         "rejectTIme": "string",
 *         "rejectReson": "string"
 *       }
 *     ]
 * @createTime 2025年05月22日 11:12:00
 */
@Data
public class ReportAuditInfoDTO {

    /**
     * 初检审核人
     */
    private String firstCheckAssignId;

    /**
     * 初检审核时间
     */
    private String firstCheckAssignTime;

    /**
     * 初检操作人
     */
    private String firstCheckOperateId;

    /**
     * 初检操作时间
     */
    private String firstCheckOperateTime;

    /**
     * 终检审核人
     */
    private String finalCheckAssignId;

    /**
     * 终检审核时间
     */
    private String finalCheckAssignTime;

    /**
     * 终检操作人
     */
    private String finalCheckOperateId;

    /**
     * 终检操作时间
     */
    private String finalCheckOperateTime;

    /**
     * 审核拒绝信息
     */
    private ReportRejectInfoDTO rejectInfo;

}
