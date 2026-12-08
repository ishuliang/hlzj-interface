package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName DemonstrationFeeItem.java
 * @Description 收费项信息
 * @createTime 2024年03月06日 10:32:00
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DemonstrationFeeItem {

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
     * 收费项名称
     */
    private String feeItemName;

    /**
     * 是否启用0:未启用1:启用"
     */
    private String isState;

    /**
     * 收费项审核id
     */
    private String feeItemAuditId;

    /**
     * 延弃标识
     */
    private String rejectFlag;
    /**
     * 排序号
     */
    private String displayOrder;
    /**
     * 检查项目
     */
    private List<DemonstrationExaminationItem> examinationItemList;
}
