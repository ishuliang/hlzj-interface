package com.hjk.init.hems.hemsinterface.domain.bo.tiaoding;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serializable;

@Data
public class UserExcelDTO implements Serializable {
    @ExcelProperty("用户编码")
    private String userCode;
    @ExcelProperty("姓名")
    private String userName;
}