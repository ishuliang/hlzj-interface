package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.*;

@Data
@Table(name = "DictConclusion")
public class DictConclusion {
    @Id
    @Column(name = "ID_Conclusion", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idConclusion;

    @Column(name = "ConclusionName")
    private String conclusionName;

    @Column(name = "Suggest")
    private String suggest;

    @Column(name = "ID_SevereLevel")
    private Integer idSeverelevel;

    @Column(name = "InterfaceCode1")
    private String interfacecode1;

    @Column(name = "InterfaceCode2")
    private String interfacecode2;

    @Column(name = "IS_MergeLevel")
    private Double isMergelevel;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operatename;

    @Column(name = "OperateTime")
    private String operatetime;

    @Column(name = "Note")
    private String note;

    @Column(name = "BriefCode")
    private String briefcode;

    @Column(name = "IS_State")
    private String isState;

    @Column(name = "ICDCode")
    private String ICDCode;

    @Column(name = "ConclusionType")
    private Integer conclusionType;


    @Column(name = "BodyPart")
    private String bodyPart;

    @Column(name = "IS_Ocd")
    private Integer isOcd;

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

    //结论是否展示数字，0-不展示，1-展示
    @Column(name = "IS_ShowNumer")
    private String isShowNumer;

    /**
     * 是否是主结论 1=主结论 -1=子结论
     */
    @Column(name = "isMaster")
    private Integer isMaster;

    /**
     * 主结论id
     */
    @Column(name = "masterConclusionId")
    private Integer masterConclusionId;

    /**
     * 总检默认使用主结论替代子结论 默认-1 -1=不是 1=是
     */
    @Column(name = "isDefaultGeneralMaster")
    private Integer isDefaultGeneralMaster;

    /**
     * 顺序号
     */
    @Column(name = "orderNum")
    private Integer orderNum;


    /**
     *健康问题类型 1=主要健康问题 2=一般健康问题
     */
    @Column(name = "healthProblemType")
    private Integer healthProblemType;

    /**
     *分型信息
     */
    @Column(name = "assistanceInfo")
    private String assistanceInfo;

    /**
     *结论来源医院
     */
    @Column(name = "hospital")
    private String hospital;

    /**
     * 满足合并条件个数
     */
    @Column(name = "conditionNumForMerge")
    private Integer conditionNumForMerge;

    /**
     * 给合并结论使用 满足主结论合并条件个数
     */
    @Column(name = "conditionNumForMasterMerge")
    private Integer conditionNumForMasterMerge;

    /**
     * 第三方医院结论id
     */
    @Column(name = "thirdIdConclusion")
    private String thirdIdConclusion;

    @Column(name = "ID_Disease")
    private String idDisease;

    /**
     * 建议拼音简写
     */
    @Column(name = "suggestPinyin")
    private String suggestPinyin;

    /**
     * 匹配优先级
     */
    @Column(name = "matchPriority")
    private Integer matchPriority;


}