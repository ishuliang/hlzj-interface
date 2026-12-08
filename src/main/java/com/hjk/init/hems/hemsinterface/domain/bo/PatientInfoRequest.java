package com.hjk.init.hems.hemsinterface.domain.bo;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
 * @ClassName PatientInfoRequest.java
 * @Description 体检人信息
 * @createTime 2024年03月04日 09:30:00
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(description = "体检人信息")
public class PatientInfoRequest implements Serializable {

    @ApiModelProperty(value = "订单编号")
    private String orderCode;

    @ApiModelProperty(value = "院区")
    private String hospitalCode;

    @ApiModelProperty(value = "院区名称")
    private String hospitalName;

    @ApiModelProperty(value = "体检人编号", required = true)
    @NotBlank(message = "体检人编号不能为空")
    private String patientCode;

    @ApiModelProperty(value = "用户姓名")
    private String patientName;

    @ApiModelProperty(value = "手机号")
    private String phone;

    @ApiModelProperty(value = "出生年月")
    private String birthday;

    @ApiModelProperty(value = "年龄（0-150）")
    private String age;

    @ApiModelProperty(value = "证件号码")
    private String idCard;

    @ApiModelProperty(value = "是否是vip 1=是，2=不是")
    private Integer isVip;

    @ApiModelProperty(value = "证件类型:1身份证、2台胞证、3军官证、4港澳通行证 5护照")
    private String cardType;

    @ApiModelProperty(value = "性别0:未知1:男2:女", required = true)
    @NotBlank(message = "性别不能为空")
    private String gender;

    @ApiModelProperty(value = "婚姻0:未婚1:已婚、2:未知", required = true)
    @NotBlank(message = "婚姻不能为空")
    private String married;

    @ApiModelProperty(value = "登记时间", required = true)
    @NotBlank(message = "登记时间不能为空")
    private String registerTime;

    @ApiModelProperty(value = "体检开始时间")
    private String startExamTime;

    @ApiModelProperty(value = "组织单位名")
    private String orgName;

    @ApiModelProperty(value = "在岗状态")
    private String positionStatus;

    @ApiModelProperty(value = "复检标志 0/null 首次体检 1 复检")
    private String isReExamSign;

    @ApiModelProperty(value = "分科结束时间")
    private String checkFinishTime;

    @ApiModelProperty(value = "部门")
    private String department;

    @ApiModelProperty(value = "单位部门名称")
    private String unitDepartName;

    @ApiModelProperty(value = "是否团检")
    private String isGroupExam;

    @ApiModelProperty(value = "民族")
    private String nation;

    @ApiModelProperty(value = "体检状态 -1=已执行0=分科审核完 1=初检完 2=终审完", required = true)
    @NotBlank(message = "是否已总检状态不能为空")
    private String status;

    @ApiModelProperty(value = "体检类型code: 健康检:physical:types:A 、入职检：physical:types:B、职业检：physical:types:C、婚前专项检查：physical:types:D、孕前专项检查：physical:types:E、婚前孕前专项检查：physical:types:F")
    private String physicalTypes;

    @ApiModelProperty(value = "体检类型名称")
    private String physicalTypesName;

    @ApiModelProperty("体检类型-仁济")
    private String physicalTypeName;

    @ApiModelProperty(value = "套餐code")
    private String suitCode;

    @ApiModelProperty(value = "分组code")
    private String groupCode;

    @ApiModelProperty(value = "任务code")
    private String taskCode;

    @ApiModelProperty(value = "体软任务名称，仅用于展示，不建立任务关联")
    private String taskName;

    /** 仅由体软查询转换设置，避免其他导入入口的缺省字段清空已有资料。 */
    @com.fasterxml.jackson.annotation.JsonIgnore
    @com.alibaba.fastjson.annotation.JSONField(deserialize = false)
    private Boolean patientDisplayInfoFromWj;

    /** 区分源扩展记录不存在和记录存在但体检类型为空。 */
    private Boolean physicalInfoPresent;

    @ApiModelProperty(value = "客户级别, 1vip 2普通")
    private Integer patientLevel;

    @ApiModelProperty(value = "登记员工号")
    private String registerUserId;

    @ApiModelProperty(value = "登记员工姓名")
    private String registerName;

    @ApiModelProperty(value = "是否挂起0 未挂起，默认值 1挂起但当前已正常 2 挂起")
    private String suspend;

    @ApiModelProperty(value = "单位信息")
    private OrgInfoRequest orgInfo;

    @ApiModelProperty(value = "单位体检任务信息")
    private OrgTaskInfoRequest orgTaskInfo;

    @ApiModelProperty(value = "分科数据", required = true)
    private List<DeptInfoRequest> deptInfos;

    @ApiModelProperty(value = "结论数据")
    private List<ConclusionAndSuggest> conclusionAndSuggest;

    @ApiModelProperty(value = "健康指导")
    private List<HealthGuidance> healthGuidance;

    @ApiModelProperty(value = "病史")
    private String medicalHistory;

    @ApiModelProperty(value = "问卷")
    private List<HealthQuestion> healthQuestions;

    @ApiModelProperty(value = "第三方医院体检人唯一标识")
    private String patientId;

    @ApiModelProperty(value = "第三方医院体检人唯一标识")
    private String thirdUniquePatientNumber;

    @ApiModelProperty(value = "档案号-唯一标识")
    private String uniquePatientNumber;

    @ApiModelProperty(value = "是否历年 0否 1是")
    private Integer isCalendarData;

    @ApiModelProperty(value = "医生初检结论")
    private List<DoctorConclusionAndSuggest> doctorConclusions;

    @ApiModelProperty(value = "体检次数")
    private Integer pe_visit_id;

    @ApiModelProperty(value = "套餐名称")
    private String teamName;

    @ApiModelProperty(value = "特殊报告类型")
    private Integer specialReportType;

    @ApiModelProperty(value = "特殊报告类型名称")
    private String specialReportTypeName;

    /**
     * 初检医生id
     */
    @ApiModelProperty(value = "初检医生id")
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

    @ApiModelProperty(value = "初审医生姓名")
    private String preExamName;
    @ApiModelProperty(value = "初检时间")
    private String firstInspectionTime;
    @ApiModelProperty(value = "初检医生id")
    private String firstInspectionDoctorId;
    @ApiModelProperty(value = "初检医生姓名")
    private String firstInspectionDoctorName;
    @ApiModelProperty(value = "终检时间")
    private String finalInspectionTime;
    @ApiModelProperty(value = "终检医生id")
    private String finalInspectionDoctorId;
    @ApiModelProperty(value = "终检医生姓名")
    private String finalInspectionDoctorName;
    @ApiModelProperty(value = "体检人照片")
    private String patientPic;

    @ApiModelProperty(value = "体检人照片二进制数据")
    private byte[] pic;

    @ApiModelProperty(value = "体检人部门信息")
    private String patientDept;
    @ApiModelProperty(value = "初检医生签名图片")
    private String firstInspectionDoctorNamePic;
    @ApiModelProperty(value = "终检医生签名图片")
    private String finalInspectionDoctorNamePic;

    @ApiModelProperty(value = "蝶美-结论")
    private String healthResult;

    @ApiModelProperty(value = "蝶美-建议")
    private String healthSuggest;

    @ApiModelProperty(value = "thirdReportMd5")
    private String thirdReportMd5;

    @ApiModelProperty(value = "分科数据更新标识 1:更新 0:不更新")
    private Integer subjectDataUpdateFlag;

    // 分组名称
    private String groupName;

    // 1=未初审 2=已初审
    private String  initialReviewStatus;
    //UrgentStatus：1=不加急 2=加急
    private String  urgentStatus;

}
