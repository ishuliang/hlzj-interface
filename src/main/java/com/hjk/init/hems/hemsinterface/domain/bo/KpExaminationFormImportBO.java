package com.hjk.init.hems.hemsinterface.domain.bo;

import com.hjk.init.hems.hemsinterface.domain.dto.KpDemonstrationSummaryAndSuggestion;


import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder

public class KpExaminationFormImportBO {

    private String orderCode;

    private String patientName;

    private String patientCode;

    private String patientIdCard;

    private String patientGender;

    private String patientPhone;

    private String hospitalCode;

    private String age;

    private String marriage;

    private String department;

    private String nation;

    private Integer patientLevel;

    private String patientBirthDate;

    private String medicalHistory;

    private List<KpExaminationFormDepartImportBO> hospitalDepartmentList;

    private List<KpDemonstrationSummaryAndSuggestion> summaryAndSuggestion;

    private String summary;

    private String fileName;

    private List<ConclusionAndSuggest> conclusionAndSuggest;

    private List<HealthGuidance> healthGuidance;

    private String thirdUniquePatientNumber;

    private String registerTime;

    private String registerName;

    private String startExamTime;

    private String checkFinishTime;

    private Integer isCalendarData;

    private List<DoctorConclusionAndSuggest> doctorConclusions;

    private String customerCode;

    private String idGroup;

    private String orgId;

    private String orgName;

    private String orgVisitId;

    private String status;

    private String suitName;

    private Integer reportType;

    private String reportTypeName;

    /**
     * 初检医生id
     */
    private String firstExamCode;
    private String firstExamName;

    /**
     * 初检时间
     */
    private String firstExamTime;

    /**
     * 终检医生id
     */
    private String finalExamCode;
    private String finalExamName;

    private String finalExamTime;

    private String physicalTypes;

    private String physicalTypesName;

    private String patientPic;
    @JsonIgnore
    private byte[] pic;

    private String firstInspectionDoctorNamePic;

    private String finalInspectionDoctorNamePic;

    private String thirdReportMd5;

    private Integer subjectDataUpdateFlag;

    private List<HealthQuestion> healthQuestions;

    // 1=未初审 2=已初审
    private String  initialReviewStatus;
    //UrgentStatus：1=不加急 2=加急
    private String  urgentStatus;
}
