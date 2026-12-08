package com.hjk.init.hems.hemsinterface.domain.dto.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ReportExcelExamData.java
 * @Description 报告excel检查数据
 * @createTime 2024年08月12日 09:46:00
 */
@Data
public class ReportExcelExamData {

    @ExcelProperty("patientCode（体检编号）")
    private String patientCode;

    @ExcelProperty("patientName（姓名）")
    private String patientName;

    @ExcelProperty("age（年龄）")
    private String age;

    @ExcelProperty("sex（性别）")
    private String sex;

    @ExcelProperty("deptCode（科室编号）")
    private String deptCode;

    @ExcelProperty("deptName（科室名称）")
    private String deptName;

    @ExcelProperty("deptType（科室类型：检验、影像、其他）")
    private String deptType;

    @ExcelProperty("feeItemCode（收费项编码）")
    private String feeItemCode;

    @ExcelProperty("feeItemName（收费项名称）")
    private String feeItemName;

    @ExcelProperty("examItemCode（检查项编码）")
    private String examItemCode;

    @ExcelProperty("examItemName（检查项名称）")
    private String examItemName;

    @ExcelProperty("examValue（检查项值）")
    private String examItemValue;

    @ExcelProperty("unit（单位）")
    private String unit;

    @ExcelProperty("range（范围值）")
    private String range;

    @ExcelProperty("lisTag（异常标志↑、↓、*）")
    private String lisTag;
}
