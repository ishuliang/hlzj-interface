package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

/**
 * 天方达分科明细数据DTO
 * 对应视图：futian_user.V_HL_AI_DJLSH_MXJG
 *
 * @author zlp
 * @since 2026/8/17
 */
@Data
public class TianfangdaExamDetailDTO {
    /**
     * 年龄
     */
    private String age;
    /**
     * 婚姻状态
     */
    private String marriageStatus;

    /**
     * 初检医生名称
     */
    private String firstAuditDocName;
    /**
     * 终检医生名称
     */
    private String generalAuditDocName;
    /**
     * 登记时间
     */
    private String registerTime;


    /**
     * 初检分配医生id
     */
    private String firstAuditAssignDocId;

    /**
     * 终审分配医生id
     */
    private String finalAuditAssignDocId;

    /**
     * 初检医生编码 (FirstAuditDoc)
     */
    private String firstAuditDoc;

    /**
     * 初检时间 (FirstAuditDate)
     */
    private String firstAuditDate;

    /**
     * 终检医生编码 (GeneralAuditDoc)
     */
    private String generalAuditDoc;

    /**
     * 终检时间 (GeneralAuditDate)
     */
    private String generalAuditDate;

    /**
     * 证件类型
     */
    private String idType;

    /**
     * 结论名 (ZS)
     */
    private String conclusionName;

    /**
     * 结论排序
     */
    private String conclusionOrder;

    /**
     * 结论建议 (ZS)
     */
    private String conclusionSuggest;

    /**
     * 问题类型
     */
    private String problemType;

    /**
     * 科室类型 (LIS/PACS)
     */
    private String deptType;

    /**
     * 科室代码编号 (LXBH)
     */
    private String deptCode;

    /**
     * 科室id (LXBH)
     */
    private String deptId;

    /**
     * 科室名称 (MC)
     */
    private String deptName;

    /**
     * 组合id
     */
    private String groupId;

    /**
     * 组合名称 (MC)
     */
    private String groupName;

    /**
     * 是否是危急值
     */
    private String isDangerValue;

    /**
     * 检查项目结果图片链接数组
     */
    private String examItemCheckUrls;

    /**
     * ExamItemCheckUrl
     */
    private String examItemCheckUrl;

    /**
     * 检查项目结果文件名称
     */
    private String examItemFileName;

    /**
     * 检查项目结果文件类型 (固定为'0')
     */
    private String examItemFileType;

    /**
     * 检查项目结果文件链接
     */
    private String examItemFileUrl;

    /**
     * 检查项目id (TJXM)
     */
    private String examItemId;

    /**
     * lis的标记符 (TS)
     */
    private String lisTag;

    /**
     * 检查项目名称 (MC)
     */
    private String examItemName;

    /**
     * 检查项备注
     */
    private String examItemNote;

    /**
     * 检查项操作人id (CZY)
     */
    private String examItemOperateId;

    /**
     * 检查项操作人姓名 (CZY)
     */
    private String examItemOperateName;

    /**
     * 检查项操作时间 (JCRQ)
     */
    private String examItemOperateTime;

    /**
     * 重症级别id
     */
    private String severeLevelId;

    /**
     * 重症级别名称
     */
    private String severeLevelName;

    /**
     * 检查项目签名者id (JCYAS)
     */
    private String examItemSignId;

    /**
     * 检查项目签名者姓名 (JCYAS)
     */
    private String examItemSignName;

    /**
     * 检查项目签名图片
     */
    private String examItemSignPic;

    /**
     * 检查结果 (JG)
     */
    private String examResult;

    /**
     * 组合小结 (XJ)
     */
    private String groupSummary;

    /**
     * 范围值 (CKZ)
     */
    private String rangeValue;

    /**
     * 单位 (DW)
     */
    private String unit;

    /**
     * 性别
     */
    private String gender;


    /**
     * 组合排序序号 (DISP_ORDER)
     */
    private String groupSortNo;

    /**
     * 科室排序序号 (DISP_ORDER)
     */
    private String deptSortNo;

    /**
     * 明细排序序号 (DISP_ORDER)
     */
    private String detailSortNo;

    /**
     * 小结时间 (JCRQ)
     */
    private String summaryTime;

    /**
     * 健康指导 (HealthAssessment)
     */
    private String healthAssessment;

    /**
     * 问卷 (HealthQuestion)
     */
    private String healthQuestion;

    /**
     * 客户级别 (SFVIP)
     */
    private String patientLevel;

    /**
     * 体检类型 (MC)
     */
    private String examTypeName;

    /**
     * 是否终审 (UltimateReview)
     */
    private String isFinalAudit;

    /**
     * 是否总检 (SUMOVER)
     */
    private String isSumInspect;

    /**
     * 体检号 (DJLSH)
     */
    private String patientCode;

    /**
     * 质控状态：0 未质控，1 已质控
     */
    private Integer qcStatus;
}
