package com.hjk.init.hems.hemsinterface.domain.dto.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ReportExcelDeptData.java
 * @Description 报告excel科室数据
 * @createTime 2024年08月12日 10:06:00
 */
@Data
public class ReportExcelDeptData {

    @ExcelProperty("patientCode（体检编号）")
    private String patientCode;

    @ExcelProperty("deptCode（科室编号）")
    private String deptCode;

    @ExcelProperty("deptName（科室名称）")
    private String deptName;

    @ExcelProperty("deptType（科室类型：检验、影像、其他）")
    private String deptType;

    @ExcelProperty("deptSummary(科室小结)")
    private String deptSummary;
}
