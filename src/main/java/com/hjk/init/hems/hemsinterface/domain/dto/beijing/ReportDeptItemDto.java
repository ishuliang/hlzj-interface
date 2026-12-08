package com.hjk.init.hems.hemsinterface.domain.dto.beijing;

import lombok.Data;

import java.util.List;

@Data
public class ReportDeptItemDto {
    private String sequenceId;    // 体检流程的唯一id
    private String deptId;        // 科室id
    private String deptName;      // 科室名称
    private String checker;       // 检查医生姓名
    private String auditor;       // 审核医生姓名
    private String deptSummary;   // 科室结论
    private String sortNo;        // 序号显示排序
    private String show;          // 是否展示（1是0否）
    private List<ReportItem> items;  // 项目信息

    // 构造函数、getter和setter方法省略
}
