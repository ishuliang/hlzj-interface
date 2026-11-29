package com.hjk.init.hems.hemsinterface.domain.dto.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName SyncConclusionDTO.java
 * @Description 同步结论DTO
 * @createTime 2024年08月08日 09:02:00
 */
@Data
public class PatientConclusionExcelData {

    /**
     * 体检编号
     */
    @ExcelProperty("patientCode（体检编号）")
    private String patientCode;

    /**
     * 结论名
     */
    @ExcelProperty("conclusionName（结论名）")
    private String conclusionName;

    /**
     * conclusionOrder（结论顺序）
     */
    @ExcelProperty("conclusionOrder（结论顺序）")
    private String conclusionOrder;

    /**
     * 结论解释
     */
    @ExcelProperty("diseaseExplain（疾病解释）")
    private String diseaseExplain;

    /**
     * 结论建议
     */
    @ExcelProperty("suggest（医师建议）")
    private String conclusionSuggest;
}
