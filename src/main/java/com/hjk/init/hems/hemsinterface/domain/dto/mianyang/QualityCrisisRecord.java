package com.hjk.init.hems.hemsinterface.domain.dto.mianyang;

import lombok.Data;

/** 绵阳重大阳性：以质控明细为主，补充未覆盖的通知主记录，异常ID用于原有操作。 */
@Data
public class QualityCrisisRecord {
    private Integer idCheckDetail;
    private Integer idPatient;
    private Integer idPatientExamItem;
    private Integer idWarning;
    private String abnormalType;
    private String abnormalWarning;
    private String examItemName;
    private Integer reportWarning;
    private String followUpState;
    private Integer sourceDeptId;
    private String sourceDeptName;
    private String qualityNote;
    private String planFollowTime;
    private String operateName;
    private String operateTime;
}
