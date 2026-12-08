package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * 患者质控问题记录（科室质控冲突）
 * <p>
 * 对应后端业务数据库（tr 库）表 {@code vocapatientcheckdepartconflict}，
 * 通过 {@code IdPatient} 关联本次体检记录。
 *
 * @author zlp
 * @since 2026/2/28
 */
@Data
@Table(name = "vocapatientcheckdepartconflict")
public class VocaPatientCheckDepartConflict {

    /**
     * 质控问题记录ID
     */
    @Id
    @Column(name = "IdPatientDepartConflict", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idPatientDepartConflict;

    /**
     * 主检系统患者记录ID
     */
    @Column(name = "IdPatient")
    private Integer idPatient;

    /**
     * 科室ID
     */
    @Column(name = "IdDepart")
    private Integer idDepart;

    /**
     * 科室名称
     */
    @Column(name = "DepartName")
    private String departName;

    /**
     * 质控规则唯一标识
     */
    @Column(name = "RuleKey")
    private String ruleKey;

    /**
     * 问题类型编码
     */
    @Column(name = "ConflictType")
    private String conflictType;

    /**
     * 问题类型名称
     */
    @Column(name = "ConflictTypeName")
    private String conflictTypeName;

    /**
     * 问题描述
     */
    @Column(name = "ConflictContent")
    private String conflictContent;

    /**
     * 冲突检查项
     */
    @Column(name = "ConflictExamItem")
    private String conflictExamItem;

    /**
     * 冲突小结
     */
    @Column(name = "ConflictSummary")
    private String conflictSummary;

    /**
     * 检查项名称
     */
    @Column(name = "ExamItemName")
    private String examItemName;

    /**
     * 置信度（0-100）
     */
    @Column(name = "ConfidenceScore")
    private Integer confidenceScore;

    /**
     * 冲突详细数据（JSON 格式），原样透传给第三方
     */
    @Column(name = "ConflictData")
    private String conflictData;

    /**
     * 结果写入时间
     */
    @Column(name = "OperateTime")
    private String operateTime;
}
