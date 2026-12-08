package com.hjk.init.hems.hemsinterface.domain.dto;



import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 检查项目
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DemonstrationExaminationItem {

    /**
     * 客户编号
     */
    private String patientCode;

    /**
     * 科室编号
     */
    private String departmentCode;

    /**
     * 收费项编码
     */
    private String feeItemCode;

    /**
     * 检查项目编码
     */
    private String itemCode;

    /**
     * 检查项目名称
     */
    private String itemName;

    /**
     * 项目检查结果
     */
    private String itemCheckResult;


    /**
     * 项目异常标志
     */
    private String itemAbnormalFlag;


    /**
     * 检查结果
     */
    private String examItemValue;

    /**
     * 范围最大值
     */
    private Integer rangeMaxValue;

    /**
     * 范围最小值
     */
    private Integer rangeMinValue;

    /**
     * 范围值
     */
    private String rangeValue;

    /**
     * 单位
     */
    private String unit;

    /**
     * 是否是危急值1=是，2=不是
     */
    private Integer danger;

    /**
     * 检查项结果图片链接数组
     */
    private List<ExamItemCheckUrl> examItemCheckUrls;


    /**
     * 检查项备注
     */
    private String examItemNote;

    /**
     * 检查项目签名者id
     */
    private Integer examItemSignId;

    /**
     * 检查项目签名者姓名
     */
    private String examItemSignName;

    /**
     * 检查项目签名图片
     */
    private String examItemSignPic;

    /**
     * 检查项操作人Id
     */
    private Integer examItemOperateId;

    /**
     * 检查项操作人姓名
     */
    private String examItemOperateName;

    /**
     * 检查项操作时间
     */
    private String examItemOperateTime;

    /**
     * 检查项顺序
     */
    private String examItemOrder;

    /**
     * 检查项异常（除lis） 1=为异常
     */
    private String serverId;
}
