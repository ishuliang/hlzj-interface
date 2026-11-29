package com.hjk.init.hems.hemsinterface.domain.dto.beijing;

import lombok.Data;

import java.util.List;

/**
 * 体软通知主检参数
 */
@Data
public class TrInspectionParam {

    /**
     * 体检编号
     */
    private String patientCode;

    /**
     * 体检次数
     */
    private String times;

    /**
     * 报告状态 分检中、初检中、已初检、终检中、已终检
     */
    private String status;

    /**
     * 操作类型：初检打回分科、完成初检、终审退回初检、完成终检
     */
    private String operateType;

    /**
     * 操作时间
     */
    private String operateTime;

    /**
     * 操作人id
     */
    private String operateId;


    /**
     * 结论信息
     */
    private List<TrInspectionConclusionParam> conclusions;

    /**
     * 审核信息
     */
    private TrAuditInfo trAuditInfo;


}
