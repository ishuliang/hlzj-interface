package com.hjk.init.hems.hemsinterface.domain.bo;


import com.fasterxml.jackson.annotation.JsonIgnore;
import com.hjk.init.hems.hemsinterface.domain.dto.DemonstrationSummaryAndSuggestion;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ApiModel(value = "ExaminationFormImportBO", description = "演示报告")
public class ExaminationFormImportBO {

    @ApiModelProperty("订单编号")
    private String orderCode;

    @ApiModelProperty("客户姓名")
    private String patientName;

    @ApiModelProperty("客户编号")
    private String patientCode;

    @ApiModelProperty("客户身份证号")
    private String patientIdCard;

    @ApiModelProperty("客户性别")
    private String patientGender;

    @ApiModelProperty("客户手机号")
    private String patientPhone;

    @ApiModelProperty("院区编码")
    private String hospitalCode;

    @ApiModelProperty("年龄")
    private String age;

    @ApiModelProperty("婚姻")
    private String marriage;

    @ApiModelProperty(value = "部门")
    private String department;

    @ApiModelProperty(value = "民族")
    private String nation;

    @ApiModelProperty(value = "客户级别")
    private Integer patientLevel;

    @ApiModelProperty("客户出生日期")
    private String patientBirthDate;

    @ApiModelProperty(value = "病史")
    private String medicalHistory;

    @ApiModelProperty("检查科室")
    private List<ExaminationFormDepartImportBO> hospitalDepartmentList;

    @ApiModelProperty("检查结论及建议")
    private List<DemonstrationSummaryAndSuggestion> summaryAndSuggestion;

    @ApiModelProperty("小结汇总")
    private String summary;

    @ApiModelProperty("文件名")
    private String fileName;

    @ApiModelProperty(value = "结论数据")
    private List<ConclusionAndSuggest> conclusionAndSuggest;

    @ApiModelProperty(value = "健康指导")
    private List<HealthGuidance> healthGuidance;

    @ApiModelProperty(value = "第三方医院体检人唯一标识")
    private String thirdUniquePatientNumber;

    @ApiModelProperty(value = "登记时间")
    private String registerTime;
    @ApiModelProperty(value = "登记人")
    private String registerName;


    @ApiModelProperty(value = "开始体检时间")
    private String startExamTime;

    @ApiModelProperty(value = "分科结束时间")
    private String checkFinishTime;

    @ApiModelProperty(value = "是否历年 0否 1是")
    private Integer isCalendarData;

    @ApiModelProperty(value = "医生初检结论")
    private List<DoctorConclusionAndSuggest> doctorConclusions;

    @ApiModelProperty("客户唯一编号")
    private String customerCode;

    @ApiModelProperty("分组id")
    private String idGroup;

    @ApiModelProperty("单位编号")
    private String orgId;

    @ApiModelProperty("单位名称")
    private String orgName;

    @ApiModelProperty("体检单位次数")
    private String orgVisitId;

    @ApiModelProperty("体检状态 -1=已执行 0=分科审核完 1=初检完 2=终审完")
    private String status;

    @ApiModelProperty(value = "套餐名称")
    private String suitName;

    @ApiModelProperty(value = "报告类型")
    private Integer reportType;

    @ApiModelProperty(value = "报告类型名称")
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


    @ApiModelProperty("总检时间")
    private String finalExamTime;

    @ApiModelProperty("体检类型")
    private String physicalTypes;

    @ApiModelProperty("体检类型")
    private String physicalTypesName;

    @ApiModelProperty("体检人照片")
    private String patientPic;
    @JsonIgnore
    private byte[] pic;
    @ApiModelProperty("初检医生签名")
    private String firstInspectionDoctorNamePic;
    @ApiModelProperty("终检医生签名")
    private String finalInspectionDoctorNamePic;

    @ApiModelProperty(value = "thirdReportMd5")
    private String thirdReportMd5;

    @ApiModelProperty(value = "分科数据是否有更新过")
    private Integer subjectDataUpdateFlag;

    @ApiModelProperty(value = "问卷")
    private List<HealthQuestion> healthQuestions;

    // 1=未初审 2=已初审
    private String  initialReviewStatus;
    //UrgentStatus：1=不加急 2=加急
    private String  urgentStatus;
}
