package com.hjk.init.hems.hemsinterface.domain.dto.beijing;

import lombok.Data;

@Data
public class ReportNode {
    private String sequenceId; // 体检流程的唯一id
    private String itemId; // 项目id
    private String deptId; // 科室id
    private String nodeId; // 指标（检查项目）id
    private String nodeName; // 指标（检查项目）名称
    private String nodeType; // 指标类型（0：定量，1：定性）
    private String nodeStatus; // 指标状态（0：正常/阴性；1：异常/阳性；2：未知；3：显示空白）
    private String nodeLevel; // 指标状态等级
    private String nodeValue; // 指标值/检查项目结果
    private String rangeStr; // 指标(检查项目)参考值
    private String rangeUp; // 指标上限（定量指标必填）
    private String rangeLow; // 指标下限（定量指标必填）
    private String unit; // 指标单位
    private String nodeTrend; // 返回体检软件中的字段（如↑↓箭头）
    private String sortNo; // 序号
}
