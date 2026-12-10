package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;



import lombok.Data;

import javax.persistence.*;
import java.math.BigDecimal;

@Data
@Table(name = "DictFeeItem")
public class KpGeneralDictFeeItem {
    @Id
    @Column(name = "ID_FeeItem", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idFeeItem;

    @Column(name = "FeeItemName")
    private String feeItemName;

    @Column(name = "BriefCode")
    private String briefCode;

    @Column(name = "Sex")
    private String sex;

    @Column(name = "Marriage")
    private String marriage;

    @Column(name = "Price")
    private BigDecimal price;

    @Column(name = "ID_Depart")
    private Integer idDepart;

    @Column(name = "ID_SampleType")
    private Integer idSampleType;

    @Column(name = "IS_Consum")
    private String isConsum;

    @Column(name = "SampleName")
    private String sampleName;

    @Column(name = "ID_Guide")
    private Integer idGuide;

    @Column(name = "WarningMsg")
    private String warningMsg;

    @Column(name = "IS_State")
    private String isState;

    @Column(name = "DisplayOrder")
    private String displayOrder;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private String operateTime;

    @Column(name = "Note")
    private String note;

    @Column(name = "InterfaceCode1")
    private String interfaceCode1;

    @Column(name = "LimitDiscount")
    private String limitDiscount;
    @Column(name = "HISCode")
    private String hisCode;

    /**
     * 餐前餐后 1餐前 2餐后 3不限
     */
    @Column(name = "MealType")
    private String mealType;

    @Column(name = "SeparateAddition")
    private Integer separateAddition;

    @Column(name = "InterfaceCode2")
    private String interfaceCode2;
    @Column(name = "InterfaceCode3")
    private String interfaceCode3;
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

    /** 院区标识（院区编码），来源体软 KpGeneralDictFeeItem.District */
    @Column(name = "HospitalCode")
    private String hospitalCode;

}
