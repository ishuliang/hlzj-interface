package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ExamCheckData.java
 * @Description 需要校验的检查数据
 * @createTime 2024年11月04日 21:05:00
 */
@Data
public class ExamCheckData {

    /**
     * 收费项名称
     */
    private String feeItemName;



    /**
     * 检查项名称
     */
    private String examItemName;

    /**
     * 检查项值
     */
    private String examItemValue;

    /**
     * 单位
     */
    private String unit;

    /**
     * 范围值
     */
    private String rangeValue;


    /**
     * 获取检查项的唯一标识
     * @return
     */
    public String getExamKey() {
        String rangeValueStr = rangeValue == null ? "" : rangeValue;
        String examItemValueStr = this.examItemValue == null ? "" : this.examItemValue;
        return feeItemName + "-" + examItemName + "-" + examItemValueStr + "-" + rangeValueStr;
    }

}
