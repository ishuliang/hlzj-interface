package com.hjk.init.hems.hemsinterface.domain.dto.beijing;

import lombok.Data;

import java.util.List;

@Data
public class ReportItem {
    private String sequenceId; // 体检流程的唯一id
    private String checker; // 检查医生姓名
    private String auditor; // 审核医生姓名
    private String itemId; // 项目id
    private String itemName; // 项目名称
    private String itemSummary; // 项目小结
    private String itemSuggest; // 组合项目小结建议
    private String sortNo; // 序号
    private List<ReportNode> nodes;
}

