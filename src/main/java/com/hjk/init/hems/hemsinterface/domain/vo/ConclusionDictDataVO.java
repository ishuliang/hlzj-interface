package com.hjk.init.hems.hemsinterface.domain.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-09 17:17
 */
@Data
public class ConclusionDictDataVO implements Serializable {

    @ExcelProperty("conclusionId(结论id)")
    private String conclusionId;

    @ExcelProperty("conclusionName（结论名）")
    private String conclusionName;

    @ExcelProperty("REC_CLASS")
    private Integer recClass;

    @ExcelProperty("DEPT_CODE")
    private String deptCode;

    @ExcelProperty("suggest(建议)")
    private String suggest;

    @ExcelProperty("KNOWLEDGE_TEXT")
    private String knowledgeText;

    @ExcelProperty("INPUT_CODE")
    private String inputCode;

    @ExcelProperty("INPUT_CODE_WB")
    private String inputCodeWb;

    @ExcelProperty("INPUT_CODE_CUST")
    private String inputCodeCust;
}
