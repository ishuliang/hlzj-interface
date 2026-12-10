package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;



import lombok.Data;

import javax.persistence.*;

@Data
@Table(name = "DictExamItem")
public class KpGeneralDictExamItem {
    @Id
    @Column(name = "ID_ExamItem", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idExamItem;

    @Column(name = "ExamItemName")
    private String examItemName;

    @Column(name = "ExamItemAlias")
    private String examItemAlias;

    @Column(name = "BriefCode")
    private String briefCode;

    @Column(name = "InterfaceCode1")
    private String interfaceCode1;

    @Column(name = "InterfaceCode2")
    private String interfaceCode2;

    @Column(name = "InterfaceCode3")
    private String interfaceCode3;

    @Column(name = "ID_Depart")
    private Integer idDepart;

    @Column(name = "ValueType")
    private String valuetype;

    @Column(name = "Unit")
    private String unit;

    @Column(name = "Formula")
    private String formula;

    @Column(name = "FormulaCon")
    private String formulaCon;

    @Column(name = "Preci")
    private String preci;

    @Column(name = "MaleMax")
    private String maleMax;

    @Column(name = "MaleMin")
    private String maleMin;

    @Column(name = "FemaleMax")
    private String femaleMax;

    @Column(name = "FemaleMin")
    private String femaleMin;

    @Column(name = "DisplayOrder")
    private String displayOrder;

    @Column(name = "IS_State")
    private String isState;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private String operateTime;

    @Column(name = "Note")
    private String note;

    @Column(name = "IsNecessary")
    private Integer isNecessary;

    @Column(name = "IsReferenceResult")
    private Integer isReferenceResult;

    @Column(name = "cdc_code")
    private String cdcCode;
    @Column(name = "RuleExamTypeId")
    private Integer ruleExamTypeId;

    /**
     * 依据模版
     * 字段解释：
     * itemName：检查结果
     * itemValue：检查结果
     * unit：检查结果单位
     * range：检查结果参考范围
     * 检验类表达式示例：${itemName}:${itemValue}:${unit}:（正常值 ${range}）
     * 非检验类表达式示例：xxxx,${checkView}
     */
    @Column(name = "basisTemplate")
    private String basisTemplate;

    /**
     * 依据前缀
     */
    @Column(name = "basisPrefix")
    private String basisPrefix;

    @Column(name = "InterfaceCode4")
    private String interfaceCode4;
    @Column(name = "InterfaceCode5")
    private String interfaceCode5;
    @Column(name = "InterfaceCode6")
    private String interfaceCode6;
    @Column(name = "InterfaceCode7")
    private String interfaceCode7;
    @Column(name = "InterfaceCode8")
    private String interfaceCode8;
    @Column(name = "InterfaceCode9")
    private String interfaceCode9;
    @Column(name = "InterfaceCode10")
    private String interfaceCode10;


    @Column(name = "InterfaceCodeName1")
    private String interfaceCodeName1;
    @Column(name = "InterfaceCodeName2")
    private String interfaceCodeName2;
    @Column(name = "InterfaceCodeName3")
    private String interfaceCodeName3;
    @Column(name = "InterfaceCodeName4")
    private String interfaceCodeName4;
    @Column(name = "InterfaceCodeName5")
    private String interfaceCodeName5;
    @Column(name = "InterfaceCodeName6")
    private String interfaceCodeName6;
    @Column(name = "InterfaceCodeName7")
    private String interfaceCodeName7;
    @Column(name = "InterfaceCodeName8")
    private String interfaceCodeName8;
    @Column(name = "InterfaceCodeName9")
    private String interfaceCodeName9;
    @Column(name = "InterfaceCodeName10")
    private String interfaceCodeName10;

}
