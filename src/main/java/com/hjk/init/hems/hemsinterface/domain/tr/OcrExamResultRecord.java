package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;

@Data
@Table(name = "OcrExamResultRecord")
public class OcrExamResultRecord {

    @Id
    @Column(name = "ID_OcrExamResultRecord", insertable = false)
    private Integer idOcrExamResultRecord;

    @Column(name = "PatientCode")
    private String patientCode;
    @Column(name = "DeptCode")
    private String deptCode;
    @Column(name = "DeptName")
    private String deptName;
    @Column(name = "FeeItemCode")
    private String feeItemCode;
    @Column(name = "FeeItemName")
    private String feeItemName;
    @Column(name = "ExamItemCode")
    private String examItemCode;
    @Column(name = "ExamItemName")
    private String examItemName;
    @Column(name = "ImageUrl")
    private String imageUrl;
    @Column(name = "ImageType")
    private String imageType;
    @Column(name = "RuleVersion")
    private String ruleVersion;
    @Column(name = "CandidateRulesJson")
    private String candidateRulesJson;
    @Column(name = "MatchedRulesJson")
    private String matchedRulesJson;
    @Column(name = "ModelName")
    private String modelName;
    @Column(name = "PromptHash")
    private String promptHash;
    @Column(name = "RequestContextJson")
    private String requestContextJson;
    @Column(name = "RawResponseJson")
    private String rawResponseJson;
    @Column(name = "ParsedResultJson")
    private String parsedResultJson;
    @Column(name = "BeforeExamItemJson")
    private String beforeExamItemJson;
    @Column(name = "AfterExamItemJson")
    private String afterExamItemJson;
    @Column(name = "BeforeSummary")
    private String beforeSummary;
    @Column(name = "AfterSummary")
    private String afterSummary;
    @Column(name = "Matched")
    private Integer matched;
    @Column(name = "Confidence")
    private Double confidence;
    @Column(name = "SummaryAction")
    private String summaryAction;
    @Column(name = "ApplyStatus")
    private String applyStatus;
    @Column(name = "ErrorCode")
    private String errorCode;
    @Column(name = "ErrorMessage")
    private String errorMessage;
    @Column(name = "ElapsedMs")
    private Long elapsedMs;
    @Column(name = "CreateTime")
    private String createTime;
}
