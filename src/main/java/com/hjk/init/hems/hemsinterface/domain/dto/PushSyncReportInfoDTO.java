package com.hjk.init.hems.hemsinterface.domain.dto;

import com.alibaba.fastjson.annotation.JSONField;
import com.hjk.init.hems.hemsinterface.domain.ReportConclusionAndSuggest;
import lombok.Data;

import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName PushSyncReportInfoDTO.java
 * @Description 推送同步报告信息
 * @createTime 2025年05月22日 11:09:00
 */
@Data
public class PushSyncReportInfoDTO {

    /**
     * 体检编号
     */
    private String patientCode;

    /**
     * 体检次数
     */
    private String times;

    /**
     * 报告状态，报告状态 初检中、已初检、终检中、终检完
     */
    private String status;

    /**
     * 操作类型：初检打回分科、开始初检、完成初检、终审退回初检、开始终检、完成终检
     */
    private String operateType;

    /**
     * 操作时间
     */
    @JSONField(format = "yyyy-MM-dd HH:mm:ss")
    private String operateTime;

    /**
     * 操作人id
     */
    private String operateId;

    /**
     * 审核信息
     */
    private ReportAuditInfoDTO auditInfo;

    /**
     * 结论和建议
     */
    List<ReportConclusionAndSuggest> conclusionAndSuggests;
}
