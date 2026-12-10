package com.hjk.init.hems.hemsinterface.domain.bo;




import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder

public class KpExaminationFormItemImportBO {

    private String rptItemCode;

    private String itemCode;

    private String itemName;

    private String itemCheckResult;

    private String itemImageDesc;

    private String classification;

    private String itemAbnormalFlag;

    private String examItemValue;

    private String rangeMaxValue;

    private String examItemSummary;

    private String rangeMinValue;

    private String rangeValue;

    private String unit;

    private Integer danger;

    private String abnormalFlag;

    private List<KpExamItemCheckUrl> examItemCheckUrls;

    private String examItemNote;

    private Integer examItemSignId;

    private String examItemSignName;

    private String examItemSignTime;

    private String examItemSignPic;

    private Integer examItemOperateId;

    private String examItemOperateName;

    private String examItemOperateTime;

    private String itemChemistryType;

    private String checkDoctorName;

    private String checkDoctorNamePic;

    private String reviewDoctorName;

    private String reviewDoctorNamePic;

    private String checkDate;

    private String imageNumber;

    private String checkNumber;

    private String checkGroupName;

    private String displayOrder;

    private Integer isCalendarData;
}
