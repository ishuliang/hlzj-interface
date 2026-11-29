package com.hjk.init.hems.hemsinterface.domain.vo;


import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

@Data
public class ReadReportVO {

    @ExcelProperty("体检编号")
    private String patientCode;
}
