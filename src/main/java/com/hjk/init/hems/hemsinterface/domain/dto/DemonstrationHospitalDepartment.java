package com.hjk.init.hems.hemsinterface.domain.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


/**
 * 医院科室
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DemonstrationHospitalDepartment {

    /**
     * 客户编号
     */
    private String patientCode;

    /**
     * 科室编号
     */
    private String departmentCode;

    /**
     * 医院科室
     */
    private String departmentName;

    /**
     * 科室类型
     */
    private String departmentType;

    /**
     * 科室小结
     */
    private String departmentSummary;

    /**
     * 科室小结时间
     */
    private String departmentSummaryTime;

    /**
     * 科室审核医生id
     */
    private String departAuditId;

    /**
     * 科室检查医生id
     */
    private String departOperateId;

    private String sortNo;

    /**
     * 科室图片信息
     */
    private List<DemonstrationDepartPic> demonstrationDepartPicList;


    /**
     * 收费项目
     */
    private List<DemonstrationFeeItem> demonstrationFeeItemList;

}
