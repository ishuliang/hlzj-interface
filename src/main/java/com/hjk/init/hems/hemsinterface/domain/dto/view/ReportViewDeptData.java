package com.hjk.init.hems.hemsinterface.domain.dto.view;

import lombok.Data;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-09-04 13:42
 */
@Data
public class ReportViewDeptData {

    //体检编号
    private String patientCode;

    //科室编号
    private String deptCode;

    //科室名称
    private String deptName;

    //科室小结
    private String deptSummary;

    //科室类型：检验、影像、其他
    private String deptType;

}
