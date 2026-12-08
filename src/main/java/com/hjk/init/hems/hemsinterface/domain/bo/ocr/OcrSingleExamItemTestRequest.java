package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import java.util.List;

@Data
public class OcrSingleExamItemTestRequest {

    private Integer idPatient;

    private String patientCode;

    private Integer idPatientExamItem;

    @NotBlank(message = "科室名称不能为空")
    private String deptName;

    private String deptSummary;

    @NotBlank(message = "收费项名称不能为空")
    private String feeItemName;

    @NotBlank(message = "检查项名称不能为空")
    private String examItemName;

    @NotEmpty(message = "检查项图片地址不能为空")
    private String examItemValue;

    private List<String> imageUrls;
}
