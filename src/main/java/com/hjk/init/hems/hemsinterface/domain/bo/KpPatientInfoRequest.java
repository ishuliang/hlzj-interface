package com.hjk.init.hems.hemsinterface.domain.bo;




import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;
import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName KpPatientInfoRequest.java
 * @Description 体检人信息
 * @createTime 2024年03月04日 09:30:00
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor

public class KpPatientInfoRequest implements Serializable {

    private String orderCode;

    private String hospitalCode;

    private String hospitalName;

    @NotBlank(message = "体检人编号不能为空")
    private String patientCode;

    private String patientName;

    private String phone;

    private String birthday;

    private String age;

    private String idCard;

    private Integer isVip;

    private String cardType;

    @NotBlank(message = "性别不能为空")
    private String gender;

    @NotBlank(message = "婚姻不能为空")
    private String married;

    @NotBlank(message = "登记时间不能为空")
    private String registerTime;

    private String startExamTime;

    private String orgName;

    private String positionStatus;

    private String isReExamSign;

    private String checkFinishTime;

    private String department;

    private String unitDepartName;

    private String isGroupExam;

    private String nation;

    @NotBlank(message = "是否已总检状态不能为空")
    private String status;

    private String physicalTypes;

    private String physicalTypesName;

    private String physicalTypeName;

    private String suitCode;

    private String groupCode;

    private String taskCode;

    private String taskName;

    /** 仅由体软查询转换设置，避免其他导入入口的缺省字段清空已有资料。 */
    @com.fasterxml.jackson.annotation.JsonIgnore
    @com.alibaba.fastjson.annotation.JSONField(deserialize = false)
    private Boolean patientDisplayInfoFromWj;

    /** 区分源扩展记录不存在和记录存在但体检类型为空。 */
    private Boolean physicalInfoPresent;

    private Integer patientLevel;

    private String registerUserId;

    private String registerName;

    private String suspend;

    private OrgInfoRequest orgInfo;

    private OrgTaskInfoRequest orgTaskInfo;

    private List<KpDeptInfoRequest> deptInfos;

    private List<ConclusionAndSuggest> conclusionAndSuggest;

    private List<HealthGuidance> healthGuidance;

    private String medicalHistory;

    private List<HealthQuestion> healthQuestions;

    private String patientId;

    private String thirdUniquePatientNumber;

    private String uniquePatientNumber;

    private Integer isCalendarData;

    private List<DoctorConclusionAndSuggest> doctorConclusions;

    private Integer pe_visit_id;

    private String teamName;

    private Integer specialReportType;

    private String specialReportTypeName;

    /**
     * 初检医生id
     */

    private String firstExamCode;

    /**
     * 初检时间
     */
    @com.fasterxml.jackson.annotation.JsonAlias("firstExamlTime")
    private String firstExamTime;

    /**
     * 终检医生id
     */
    private String finalExamCode;

    /**
     * 终检时间
     */
    private String finalExamTime;
    /**
     * 终检时间-苏大一三方厂商拼接错误.
     */
    private String fianlExamTime;

    /**
     * 项目类型 1只有疾病评估项目 2包含营养评估项目
     */
    private String itemType;

    /**
     * 报告类型 门诊、住院
     */
    private String pe_source;

    private String preExamName;

    private String firstInspectionTime;

    private String firstInspectionDoctorId;

    private String firstInspectionDoctorName;

    private String finalInspectionTime;

    private String finalInspectionDoctorId;

    private String finalInspectionDoctorName;

    private String patientPic;

    private byte[] pic;

    private String patientDept;

    private String firstInspectionDoctorNamePic;

    private String finalInspectionDoctorNamePic;

    private String healthResult;

    private String healthSuggest;

    private String thirdReportMd5;

    private Integer subjectDataUpdateFlag;

    // 分组名称
    private String groupName;

    // 1=未初审 2=已初审
    private String  initialReviewStatus;
    //UrgentStatus：1=不加急 2=加急
    private String  urgentStatus;

}
