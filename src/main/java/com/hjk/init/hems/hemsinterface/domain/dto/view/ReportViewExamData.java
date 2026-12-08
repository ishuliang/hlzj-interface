package com.hjk.init.hems.hemsinterface.domain.dto.view;

import lombok.Data;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-09-04 13:25
 */
@Data
public class ReportViewExamData {

    //体检人唯一ID
    private String patientId;

    //体检编号
    private String patientCode;

    //姓名
    private String patientName;

    //手机号
    private String phone;

    //性别
    private String sex;

    //年龄
    private String age;

    //婚姻状态
    private String married;

    //身份证号
    private String idCard;

    //证件类型
    private String cardType;

    //体检类型
    private String physicalTypes;

    // 源患者扩展记录是否存在
    private Boolean physicalInfoPresent;

    // 所属任务名称，仅同步展示值
    private String taskName;

    //登记员工ID
    private String registerUserId;

    //登记时间
    private String registerTime;

    //登记员工姓名
    private String registerName;

    //科室顺序号
    private Integer deptDisplayOrder;

    //科室编号
    private String deptCode;

    //科室名称
    private String deptName;

    //科室备注
    private String deptNote;

    //科室小结
    private String deptSummary;
    //科室小结时间
    private String deptSummaryTime;

    //科室类型：检验、影像、其他
    private String deptType;

    // 科室操作人员ID
    private String deptOperatorId;
    // 科室操作人员姓名
    private String deptOperatorName;

    //收费项顺序号
    private Integer feeItemDisplayOrder;

    //收费项编码
    private String feeItemCode;

    //收费项名称
    private String feeItemName;

    //检查项顺序号
    private Integer examItemDisplayOrder;

    //检查项编码
    private String examItemCode;

    //检查项名称
    private String examItemName;

    //检查项状态，1启用，0失效
    private String examItemState;

    //检查项值
    private String examItemValue;

    //检查项小结
    private String examSummary;

    //检查影像所见
    private String examItemView;

    //单位
    private String unit;

    //范围值
    private String range;

    //异常标志↑、↓、*
    private String lisTag;

    //检查项结果文件
    private String examCheckFile;

    //检查项结果文件类型 0-未知 1-二进制图片 2-二进制pdf 3-ftp链接 4-http链接
    private String examCheckFileType;

    //检查项结果文件链接
    private String examCheckFileUrl;

    private String exceptionFlag;

    // 首次体检 or 复检
    private String isReExamSign;

    // 体检时间
    private String startExamTime;

    // 单位组织名
    private String orgName;

    // 岗位状态 上岗前/在岗状态
    private String positionStatus;

    // his档案号
    private String hisPatientId;

    // 体检类型
    private String physicalTypeName;

    // 初检id
    private Integer idFinalExam;

    // 初检人名称
    private String finalExamName;

    // 初检时间
    private String finalExamTime;

    private Integer idFinalJudgment;

    private String finalJudgmentName;

    private String finalJudgmentTime;

    // 体检级别id
    private Integer idPatientLevel;

    // 检查信息 isExamine 3弃检 2延期
    private String isExamine;

    // 收费项备注信息
    private String examineReason;

    // 体软检查项业务id
    private Integer idPatientExamItem;

    // 体软体检人院区编码（VocaPatient.District）→ 写入主检 vocapatient.HospitalCode
    private String patientDistrict;

    // 体软收费项院区编码（DictFeeItem.District）→ 写入主检 DictFeeItem.HospitalCode
    private String feeItemDistrict;

    // 初检完成时间
    private String CheckFinishTime;

    // 分组名称
    private String  GroupName;

}
