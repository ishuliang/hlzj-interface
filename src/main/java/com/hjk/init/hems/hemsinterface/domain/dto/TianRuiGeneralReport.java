package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName TianRuiGeneralReport.java
 * @Description 天瑞报告
 * @createTime 2024年05月29日 16:53:00
 */
@Data
public class TianRuiGeneralReport {

    /**
     * 报告结论id
     */
    private Integer idPatientConclusion;

    /**
     * 天瑞体检编号
     */
    private String idPatient;

    /**
     * 主检体检编号
     */
    private Integer generalIdPatient;

    /**
     * 字典结论id
     */
    private Integer conclusionId;

    /**
     * 结论名称
     */
    private String conclusionName;

    /**
     * 建议
     */
    private String suggest;

    /**
     * 健康指导
     */
    private String healthGuidance;
    /**
     * 检查结果
     */
    private String conclusionBasis;
    /**
     * 结论顺序号
     */
    private Integer displayOrder;

    /**
     * 1=主要健康问题 2=一般健康问题
     */
    private Integer healthProblemType;

    /**
     * 严重级别  1=红色 2=橙色 3=黄色 4=蓝色
     */
    private Integer serverLevel;

    /**
     * 是否属于合并结论 0=未合并 1=合并 2=被合并
     */
    private Integer isMerge;

    /**
     * 被合并结论的父vaca结论id（只适用于被合并结论）
     */
    private Integer idPatientConclusionMerge;

    /**
     * 被合并结论的父字典结论id（只适用于被合并结论）
     */
    private Integer idConclusionMerge;

    /**
     * 初检时间
     */
    private String firstInspectionTime;

    /**
     * 初检医生id
     */
    private Integer idFinalExam;

    /**
     * 终检医生id
     */
    private Integer idFinalJudge;

    /**
     * 初检医生编码（编码）
     */
    private String firstInspectionDoctorId;

    /**
     * 终检医生编码（编码）
     */
    private String finalInspectionDoctorId;

    /**
     * 终检时间
     */
    private String finalInspectionTime;


    /**
     * 综述
     */
    private String review;

    /**
     * 转诊科室链接
     */
    private String deptUrl;

    /**
     * 获取严重级别 特殊处理和天瑞的对应关系
     * @return
     */
    public Integer getServerLevel() {

        if (null == this.serverLevel) {
            return 0;
        }

        switch (this.serverLevel) {
            case 1:
                return 4;
            case 2:
                return 3;
            case 3:
                return 2;
            case 4:
                return 1;
            default:
                return 0;
        }
    }

}
