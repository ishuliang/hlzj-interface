package com.hjk.init.hems.hemsinterface.domain.dto.common;



import lombok.Data;

@Data
public class KpCancelInspectionDTO {

    private String patientCode;

    private Integer idPatient;

    private String refuseReason;

    private String refuseDoctorId;

    private Integer idFinalExam;

    private String finalExamName;

    private String finalExamTime;

    private Integer idFinalJudgment;

    private String finalJudgmentName;

    private String finalJudgmentTime;

    private String status;

    private String healthSuggestTitleMark;

    private String operateId;

    private String operateName;

    private Integer reset;

    private String note;
}
