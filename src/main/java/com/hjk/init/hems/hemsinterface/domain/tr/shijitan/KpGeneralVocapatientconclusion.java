package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;



import lombok.Data;

import javax.persistence.*;

@Data
@Table(name = "VocaPatientConclusion")
public class KpGeneralVocapatientconclusion {
    @Id
    @Column(name = "ID_PatientConclusion", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idPatientconclusion;

    @Column(name = "ID_Patient")
    private Integer idPatient;

    @Column(name = "ID_Depart")
    private Integer idDepart;

    @Column(name = "ID_Conclusion")
    private Integer idConclusion;

    @Column(name = "ID_PatientExamItem")
    private Integer idPatientexamitem;

    @Column(name = "ID_PatientExamItemSign")
    private Integer idPatientexamitemsign;

    @Column(name = "Conclusion_Name")
    private String conclusionName;

    @Column(name = "IS_State")
    private String isState;

    @Column(name = "IS_Merge")
    private Integer isMerge;

    @Column(name = "ID_ConclusionMerge")
    private Integer idConclusionmerge;

    @Column(name = "Suggest")
    private String suggest;

    @Column(name = "ID_SevereLevel")
    private Integer idSeverelevel;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operatename;

    @Column(name = "OperateTime")
    private String operatetime;

    @Column(name = "Note")
    private String note;

    @Column(name = "DisplayOrder")
    private String displayOrder;

    @Column(name = "AddType")
    private Integer addType;

    /**
     * 0 不删除 ，1 已删除
     */
    @Column(name = "Deleted")
    private Integer deleted;

    @Column(name = "ID_PatientConclusion_merge")
    private Integer iDPatientConclusionMerge;

    @Column(name = "ManualSplit")
    private Integer manualSplit;

    @Column(name = "SmartSplit")
    private Integer smartSplit;

    @Column(name = "CanSmartSplit")
    private Integer canSmartSplit;

    /**
     * 是否是标准小结直接生成结论 0或null=不是 1=是
     */
    @Column(name = "summaryGeneration")
    private Integer summaryGeneration;

    /**
     * 1: 诊断疾病  2:疑似疾病 3:异常问题
     */
    @Column(name = "ruleResultType")
    private Integer ruleResultType;

    /**
     * 解析字段
     */
    @Column(name = "analysis")
    private String analysis;

    /**
     * 人体系统
     */
    @Column(name = "human_system")
    private String humanSystem;
    /**
     * 是否新发，0-新发，1-非新发
     */
    @Column(name = "IS_New")
    private Integer isNew;
    /**
     * 是否待排，0-确诊，1-待排
     */
    @Column(name = "IS_Sure")
    private Integer isSure;
    /**
     * 身体部位优先级，越小越优先
     */
    @Column(name = "Body_Part_Order")
    private Integer bodyPartOrder;
    /**
     * 严重程度评分
     */
    @Column(name = "severalLevel")
    private String severalLevel;
    /**
     * 需干预程度评分
     */
    @Column(name = "dealLevel")
    private String dealLevel;
    /**
     * 部位程度评分
     */
    @Column(name = "partLevel")
    private String partLevel;
    /**
     * 总评分
     */
    @Column(name = "totalLevel")
    private String totalLevel;

    /**
     * 是否为无意义结论
     */
    @Column(name = "isNoUse")
    private String isNoUse;

    /**
     *健康问题类型 1=主要健康问题 2=一般健康问题
     */
    @Column(name = "healthProblemType")
    private Integer healthProblemType;

    /**
     * 子结论排序字段
     */
    @Column(name = "subDisplayOrder")
    private Integer subDisplayOrder;

    /**
     * 疾病相关性分类
     */
    @Column(name = "abnormalClassify")
    private Integer abnormalClassify;


    /**
     * 子结论是否是合并规则中的主标识 是否是合并规则的主标识 1=是 0=无
     */
    @Column(name = "subIsMaster")
    private Integer subIsMaster;



    @Column(name = "TrySmartSplited")
    private Integer trySmartSplited;

    @Column(name = "ID_Depart_Show")
    private Integer idDepartShow;

    @Column(name = "ID_Conclusion_Formula")
    private Integer idConclusionFormula;

    @Column(name = "IdRule")
    private Integer idRule;

    @Column(name = "Basis")
    private String basis;

    /**
     * 部位id
     */
    @Column(name = "bodyPart")
    private String bodyPart;
    @Column(name = "IS_Modified")
    private String isModified;

    /**
     *顺序号
     */
    @Column(name = "orderNum")
    private Integer orderNum;

    /**
     * 部位 用来合并结论使用
     */
    @Column(name = "bodyPartForMerge")
    private String bodyPartForMerge;

    /**
     * 是否是一元论结论 0=不是 1=是
     */
    @Column(name = "isMonism")
    private Integer isMonism;

    /**
     * 虚拟科室
     */
    @Column(name = "virtualDepart")
    private String virtualDepart;

    /**
     * 结论来源小结信息
     */
    @Column(name = "sourceSummary")
    private String sourceSummary;

    /**
     * 疾病解释
     */
    @Column(name = "diseaseExplanation")
    private String diseaseExplanation;

    /**
     * 复诊日期
     */
    @Column(name = "revisitDate")
    private String revisitDate;

    /**
     * 复诊科室
     */
    @Column(name = "revisitDepart")
    private String revisitDepart;

    /**
     * 异常词
     */
    @Column(name = "standardName")
    private String standardName;

    /**
     * 真正的标准异常词
     */
    @Column(name = "standardAbnormalTerm")
    private String standardAbnormalTerm;

    @Column(name="conclusionClassify")
    private String conclusionClassify;

    /**
     * standardSource
     */
    @Column(name="standardSourceType")
    private String standardSourceType;

    /**
     * 结论依据
     */
    @Column(name="conclusionBasis")
    private String conclusionBasis;

    /**
     * 结论类型
     */
    @Column(name="SuggestType")
    private String suggestType;

    /**
     * 结论名和依据合并后的结果
     */
    @Column(name = "ConclusionMergeBasis")
    private String conclusionMergeBasis;

    /**
     * 异常分类：A类、B类、C类
     */
    @Column(name="abnormaltype")
    private String abnormaltype;

    /**
     * 是否为危急值，0-否，1-是
     */
    @Column(name = "isDangerValue")
    private Integer isDangerValue;
}
