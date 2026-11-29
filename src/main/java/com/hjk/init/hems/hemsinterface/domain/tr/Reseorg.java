package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
@Table(name = "Reseorg")
public class Reseorg implements Serializable {
    @Id
    @Column(name = "ID_Org")
    private Integer idOrg;

    @Column(name = "OrgName")
    private String orgName;

    @Column(name = "BriefCode")
    private String briefCode;

    @Column(name = "ContactsPhone")
    private String contactsPhone;

    @Column(name = "ContactsName")
    private String contactsName;

    @Column(name = "ContactsAddress")
    private String contactsAddress;

    @Column(name = "AddressDetail")
    private String addressDetail;

    @Column(name = "EnterpriseNature")
    private String enterpriseNature;

    @Column(name = "EnterpriseScale")
    private String enterpriseScale;

    @Column(name = "BusinessScope")
    private String businessScope;

    @Column(name = "ID_Bank")
    private Integer idBank;

    @Column(name = "BankName")
    private String bankName;

    @Column(name = "BankAccount")
    private String bankAccount;

    @Column(name = "IS_State")
    private String isState;

    @Column(name = "PrePrice")
    private BigDecimal preprice;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private String operateTime;

    @Column(name = "Note")
    private String note;

    //统一社会信用代码
    @Column(name = "SocialCode")
    private String socialCode;

    //行业类别
    @Column(name = "IndustryType")
    private String industryType;

    //经济类型
    @Column(name = "EconomyType")
    private String economyType;

    //邮政编码
    @Column(name = "PostCode")
    private String postCode;

    //是否子公司
    @Column(name = "IsSubsidiary")
    private Integer isSubsidiary;

    //上级公司
    @Column(name = "ParentCompany")
    private String parentCompany;

    //监管机构
    @Column(name = "Regulator")
    private String regulator;

    @Column(name = "CreateTime")
    private String createTime;

    @Column(name = "ID_Create")
    private Integer idCreate;

    @Column(name = "CreateName")
    private String createname;

    @Column(name = "AreaCode")
    private String areaCode;

    @Column(name = "AreaName")
    private String areaName;

    @Column(name = "InvoiceTitle")
    private String invoiceTitle;

    @Column(name = "FlatDiscount")
    private String flatDiscount;



    @Column(name = "DisplayOrder")
    private BigDecimal displayOrder;



}