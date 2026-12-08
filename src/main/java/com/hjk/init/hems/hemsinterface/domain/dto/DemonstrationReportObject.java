package com.hjk.init.hems.hemsinterface.domain.dto;



import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


/**
 * 演示报告
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DemonstrationReportObject {

    /**
     * 客户姓名
     */
    private String patientName;

    /**
     * 客户编号
     */
    private String patientCode;

    /**
     * 客户身份证号
     */
    private String patientIdCard;

    /**
     * 客户性别
     */
    private String patientGender;

    /**
     * 客户手机号
     */
    private String patientPhone;

    /**
     * 年龄
     */
    private String age;

    /**
     * 婚姻
     */
    private String marriage;

    /**
     * 客户出生日期
     */
    private String patientBirthDate;

    /**
     * 病史
     */
    private String medicalHistory;

    /**
     * 组织id
     */
    private String orgId;

    /**
     * 组织名称
     */
    private String orgName;

    /**
     * 检查科室
     */
    private List<DemonstrationHospitalDepartment> hospitalDepartmentList;


    /**
     * 小结汇总
     */
    private String summary;

    /**
     * 文件名
     */
    private String fileName;

    /**
     * 结论数据
     */
    private List<ConclusionAndSuggest> conclusionAndSuggest;

    /**
     * 健康指导
     */
    private List<HealthGuidance> healthGuidance;

    /**
     * 第三方医院体检人唯一标识
     */
    private String thirdUniquePatientNumber;

    /**
     * 登记时间
     */
    private String registerTime;

    /**
     * 登记号
     */
    private String registrationNumber;

    /**
     * 终审日期
     */
    private String finalExamDate;

    /**
     * 体检类型
     * 体检类型code: 健康检:physical:types:A 、入职检：physical:types:B、职业检：physical:types:C、婚前专项检查：physical:types:D、孕前专项检查：physical:types:E、婚前孕前专项检查：physical:types:F
     */
    private String physicalTypes;

    /**
     * 第三方人员类型编码
     */
    private String thirdUserTypeCode;

    /**
     * 客户类型编码
     */
    private Integer patientLevelCode;

    /**
     * 报告分配医生id
     */
    private String reportAssignmentDoctorId;

    /**
     * 分科状态
     */
    private String status;
    /**
     * 院区编码
     */
    private String hospitalCode;

    /**
     * 体检类型
     */
    private String physicalTypeName;
    private String physicalType;
    /**
     * 人员类型
     */
    private String patientTypeName;

    /**
     * 初检报告分配时间
     */
    private String firstAssignmentTime;
    /**
     * 终审拒绝医生
     */
    private String finalRejectDoctor;
    /**
     * 终审拒绝原因
     */
    private String finalRejectReason;
    /**
     * 终审拒绝时间
     */
    private String finalRejectTime;
    /**
     * 首检时间
     */
    private String firstRegisterTime;

    // 三方报告md5
    private String thirdReportMd5;


    /**
     * 体检类型
     * @return
     */
    public String getPhysicalTypes() {
        switch (this.physicalTypes) {
            case "A":
                // 健康检
                return "physical:types:A";
            case "B":
                // 入职检
                return "physical:types:B";
            case "C":
                // 职业检
                return "physical:types:C";
            case "D":
                // 婚前专项检查
                return "physical:types:D";
            case "E":
                // 孕前专项检查
                return "physical:types:E";
            case "F":
                // 婚前孕前专项检查
                return "physical:types:F";
            default:
                return "";

        }
    }
}
