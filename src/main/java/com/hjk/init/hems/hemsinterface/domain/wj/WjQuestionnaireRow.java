package com.hjk.init.hems.hemsinterface.domain.wj;

import lombok.Data;

import java.io.Serializable;

/**
 * WJ侧问卷
 *
 * @author zlp
 * @since 2026/7/2
 */
@Data
public class WjQuestionnaireRow implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 问卷实例ID */
    private String idPatientSSM;
    /** 问卷类型ID */
    private String idPro;
    /** 问卷名称 */
    private String firstTitle;
    /** 原始答卷创建时间，展示查询使用，不使用同步时间。 */
    private String createTime;
    /** 题目ID */
    private String idSub;
    /** 题目名称 */
    private String subName;
    /** 0文本，1单选，2多选。 */
    private Integer ansType;
    /** 源题目排列顺序。 */
    private Integer displayOrder;
    /** 是否选中 */
    private String isSelected;
    /** 选项ID */
    private String idChoice;
    /** 选项名称/答案文本 */
    private String choiceName;
}
