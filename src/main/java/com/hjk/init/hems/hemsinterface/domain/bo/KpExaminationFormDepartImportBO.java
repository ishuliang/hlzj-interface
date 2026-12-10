package com.hjk.init.hems.hemsinterface.domain.bo;



import com.alibaba.fastjson.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder

public class KpExaminationFormDepartImportBO {

    private String departmentCode;

    private String departmentName;

    private String departmentType;

    private String departmentSummary;

    private String departmentSummaryTime;

    private String medicalHistory;

    private String displayOrder;

    private String doctorCode;

    private String isCheck;

    private List<KpExaminationFormFeeItemImportBO> examinationFormFeeItemImportBOList;

}
