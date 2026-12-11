package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;

import lombok.Data;

import javax.persistence.*;

@Data
@Table(name = "VocaPatient")
public class KpVocaPatient {
    @Id
    @Column(name = "ID_Patient", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idPatient;

    @Column(name = "PatientCode")
    private String patientCode;

    @Column(name = "patientThirdCode")
    private String patientThirdCode;

    @Column(name = "PatientName")
    private String patientName;

    @Column(name = "Sex")
    private String sex;

    @Column(name = "Age")
    private String age;

    @Column(name = "Marriage")
    private String marriage;

    @Column(name = "Phone")
    private String phone;

    @Column(name = "IdentityCard")
    private String identityCard;

    @Column(name = "GroupName")
    private String groupName;

    @Column(name = "RegisterName")
    private String registerName;

    @Column(name = "RegisterTime")
    private String registerTime;

    @Column(name = "OrgName")
    private String orgName;

    @Column(name = "TaskName")
    private String taskName;

    @Column(name = "StartExamTime")
    private String startExamTime;

    @Column(name = "FinalExamTime")
    private String finalExamTime;

    @Column(name = "DepartMent")
    private String department;

    @Column(name = "UnitDepartName")
    private String unitDepartName;

    @Column(name = "FirstExamCode")
    private String firstExamCode;

    @Column(name = "firstExamlTime")
    private String firstExamlTime;

    @Column(name = "FinalExamCode")
    private String finalExamCode;

    @Column(name = "fianlExamTime")
    private String fianlExamTime;

    @Column(name = "IS_State")
    private Integer isState;

    @Column(name = "canPushReport")
    private Integer canPushReport;

    @Column(name = "isRunning")
    private Integer isRunning;

    @Column(name = "ThirdReportMd5")
    private String thirdReportMd5;



    @Column(name = "BriefCode")
    private String briefCode;



    @Column(name = "Birthday")
    private String birthday;

    @Column(name = "Address")
    private String address;

    @Column(name = "DetailAddress")
    private String detailAddress;

    @Column(name = "ID_ResePatient")
    private Integer idResePatient;

    @Column(name = "ID_Org")
    private Integer idOrg;



    @Column(name = "ID_Task")
    private Integer idTask;



    @Column(name = "IS_DefaultTask")
    private Boolean isDefaultTask;

    @Column(name = "ID_Group")
    private Integer idGroup;



    @Column(name = "ID_Suit")
    private Integer idSuit;

    @Column(name = "SuitName")
    private String suitName;


    @Column(name = "ID_ExamType")
    private Integer idExamType;

    @Column(name = "ExamTypeName")
    private String examTypeName;

    @Column(name = "ID_PatientLevel")
    private Integer idPatientLevel;

    @Column(name = "ID_Register")
    private Integer idRegister;



    /**
     * 初审医生id
     */
    @Column(name = "ID_PreFinalExam")
    private Integer idPreFinalExam;

    /**
     * 初审医生姓名
     */
    @Column(name = "PreFinalExamName")
    private String preFinalExamName;

    @Column(name = "ID_FinalExam")
    private Integer idFinalExam;

    @Column(name = "FinalExamName")
    private String finalExamName;


    @Column(name = "ID_FinalJudgment")
    private Integer idFinalJudgment;

    @Column(name = "FinalJudgmentName")
    private String finalJudgmentName;

    @Column(name = "FinalJudgmentTime")
    private String finalJudgmentTime;

    @Column(name = "ID_Report")
    private Integer idReport;

    @Column(name = "ReportName")
    private String reportName;

    @Column(name = "ReportTime")
    private String reportTime;

    @Column(name = "StartFinalExamTime")
    private String startFinalExamTime;

    @Column(name = "ID_OrgSheet")
    private Integer idOrgSheet;

    @Column(name = "IS_Recovery")
    private String isRecovery;

    @Column(name = "ID_Recovery")
    private Integer idRecovery;

    @Column(name = "RecoveryName")
    private String recoveryName;

    @Column(name = "RecoveryTime")
    private String recoveryTime;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private String operateTime;

    @Column(name = "Note")
    private String note;

    //推荐人姓名
    @Column(name = "Referee")
    private String referee;

    //与推荐人的关系
    @Column(name = "RefereeRelation")
    private String refereeRelation;

    /**
     * 关联客户 替检人才有
     */
    @Column(name = "PatientRelative")
    private Integer patientRelative;


    /**
     * 关联客户名 替检人才有
     */
    @Column(name = "PatientNameRelative")
    private String patientNameRelative;


    /**
     *  0正常数据，1参与结账，进团体报告，2参与结账，不进团体报告，3不参与结账
     */
    @Column(name = "IS_Settlement")
    private String isSettlement;

    @Column(name = "SettlementContent")
    private String settlementContent;


    @Column(name = "Pic")
    private byte[] pic;

    @Column(name = "PatientConclusion")
    private String patientConclusion;

    @Column(name = "SummaryReview")
    private String summaryReview;

    @Column(name = "ExcelOrder")
    private Integer excelOrder;

    @Column(name = "CreateTime")
    private String createTime;

    @Column(name = "ID_Examined")
    private Integer idExamined;

    @Column(name = "ExaminedName")
    private String examinedName;

    @Column(name = "ExaminedTime")
    private String examinedTime;

    @Column(name = "IS_Assign")
    private String isAssign;

    @Column(name = "ReservedTime")
    private String reservedTime;

    @Column(name = "Source")
    private Integer source;

    @Column(name = "ReportSource")
    private Integer reportSource;

    /**
     * 报告意向： 1 纸质报告 2 电子报告 3 邮寄报告
     */
    @Column(name = "ReportMedium")
    private Integer reportMedium;

    /**
     * 是否已删除 0 未 1 删除
     */
    @Column(name = "Deleted")
    private Integer deleted;

    @Column(name = "ArchivesCode")
    private String archivesCode;

    @Column(name = "CardType")
    private String cardType;


    /**
     * 最新审核操作 A 通过 R拒绝
     */
    @Column(name = "JudgeOperation")
    private String judgeOperation;
    /**
     * 审核拒绝次数，复审、终审只要点击拒绝加一次
     */
    @Column(name = "JudgeRejectCount")
    private Integer judgeRejectCount;

    /**
     * 0 未挂起，默认值 1挂起
     */
    @Column(name = "IS_Suspend")
    private Integer isSuspend;

    /**
     * 0 未处理，默认值； 1已处理
     */
    @Column(name = "RuleDiagnoseProcessed")
    private Integer ruleDiagnoseProcessed;

    /**
     * 是否重置字段，0表示未重置，1表示已重置
     */
    @Column(name = "IsReset")
    private Integer isReset;

    /**
     * 标准化状态 1：未标准化 2：部分标准化 3：已标准化
     */
    @Column(name = "StandardizeStatus")
    private Integer standardizeStatus;

    /**
     * his档案号，日照独有 --
     */
    @Column(name = "CodePat")
    private String codePat;

    /**
     * his档案号2，日照独有
     */
    @Column(name = "CodeEnt")
    private String codeEnt;

    /**
     * 报告人群属性，日照独有
     */
    @Column(name = "reportType")
    private String reportType;

    /**
     * 拒审是否保存数据，日照独有,1-保存
     */
    @Column(name = "IS_RejectSave")
    private String isRejectSave;

    @Column(name = "IS_Replenishment")
    private Integer isReplenishment;

    /**
     *检验结果是否进报告，0-进报告，1-不进报告
     */
    @Column(name = "Clinic_In_Report")
    private Integer clinicInReport;

    /**
     * 报告token数
     */
    @Column(name = "tokens")
    private Integer tokens;

    @Column(name = "inputToken")
    private Integer inputToken;

    @Column(name = "outToken")
    private Integer outToken;


    @Column(name = "EmployeeNumber")
    private String employeeNumber;

    @Column(name = "ExamTypeCode")
    private String examTypeCode;

    @Column(name = "TimesOp")
    private String timesOp;

    @Column(name = "thirdUniquePatientNumber")
    private String thirdUniquePatientNumber;

    @Column(name = "Overview")
    private String overview;

    @Column(name = "ID_Overview")
    private Integer idOverview;

    @Column(name = "OverviewName")
    private String overviewName;

    @Column(name = "OverviewTime")
    private String overviewTime;

    @Column(name = "AmtBalance")
    private String amtBalance;

    @Column(name = "AmountCard")
    private Double amountCard;

    @Column(name = "ClinicalTrials")
    private Integer clinicalTrials;


    /**
     * 是否是历年数据 1=历年数据 0=不是历年数据
     */
    @Column(name = "isCalendarData")
    private Integer isCalendarData;

    /**
     * 报告生成优先级 越小优先级越高 默认5 历年3 当前1
     */
    @Column(name = "generatePriority")
    private Integer generatePriority;

    /**
     * 订单编码
     */
    @Column(name = "OrderCode")
    private String orderCode;

    /**
     * 分科结束时间
     */
    @Column(name = "CheckFinishTime")
    private String checkFinishTime;

    /**
     * 院区编码
     */
    @Column(name = "HospitalCode")
    private String hospitalCode;

    /**
     * 初检分配时间
     */
    @Column(name = "FirstAssignmentTime")
    private String firstAssignmentTime;

    /**
     * 首次体检时间
     */
    @Column(name = "FirstRegisterTime")
    private String firstRegisterTime;

    /**
     * 初检医生签名
     */
    @Column(name = "FirstInspectionDoctorNamePic")
    private String firstInspectionDoctorNamePic;
    /**
     * 终检医生签名
     */
    @Column(name = "FinalInspectionDoctorNamePic")
    private String finalInspectionDoctorNamePic;

    /**
     * 分科打回标志,1-打回分科
     */
    @Column(name = "DeptRejectFlag")
    private String deptRejectFlag;


    /**
     * 是否进行疾病评估 0 不进行 1进行
     */
    @Column(name = "diseaseAssessment")
    private Integer diseaseAssessment;

    /**
     * 是否进行营养评估 0 不进行 1进行
     */
    @Column(name = "nutritionalAssessment")
    private Integer nutritionalAssessment;

    /**
     * 营养评估问卷url
     */
    @Column(name = "nutritionUrl")
    private String nutritionUrl;


    /**
     * 是否显示趋势图 0不显示 1显示
     */
    @Column(name = "isDisplayTrend")
    private Integer isDisplayTrend;


    // 1=不加急 2=加急
    @Column(name = "UrgentStatus")
    private String  urgentStatus;
    // 1=未初审 2=已初审
    @Column(name = "InitialReviewStatus")
    private String  initialReviewStatus;

    /**
     * 职业资料 + 电测听的 MD5 摘要（目标列 ThirdOcdMd5，随 F08 迁移脚本新增）。
     *
     * <p>与 {@link #thirdReportMd5}（分科数据 MD5）完全独立：职业字段变化只更新职业数据，
     * 不触发分科数据清理重建。</p>
     *
     * <p>标注 {@code @Transient} 的原因：目标列由 F08 迁移脚本新增，若作为 {@code @Column} 加入实体，
     * tk.mybatis 生成的通用 SQL（selectByExample/updateByPrimaryKeySelective 等会带上全部列）在
     * DDL 执行前会直接报错，影响现有分科同步链路。因此这里只作为载体，读写统一走
     * {@code OccupationalPatientSyncMapper} 的显式列 SQL，保证 DDL 未执行时对现有功能零影响。</p>
     */
    @Transient
    private String thirdOcdMd5;

    /**
     * 是否复查：0 首次、1 复查；由体软 VocaPatientExtend.ReExamIdPatient 派生（目标列 IS_ReExamSign）。
     * 标注 {@code @Transient} 的原因同 {@link #thirdOcdMd5}。
     */
    @Transient
    private Integer isReExamSign;
}
