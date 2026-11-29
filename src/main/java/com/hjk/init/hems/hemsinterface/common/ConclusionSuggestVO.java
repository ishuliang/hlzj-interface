package com.hjk.init.hems.hemsinterface.common;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2025-03-07 16:21
 */
@Data
public class ConclusionSuggestVO implements Serializable {

    @ExcelProperty("体检编号")
    private String patientCode;

    @ExcelProperty("结论名")
    private String conclusionName;

    @ExcelProperty("结论建议")
    private String suggest;

    @ExcelProperty("疾病解释")
    private String analysis;

}
