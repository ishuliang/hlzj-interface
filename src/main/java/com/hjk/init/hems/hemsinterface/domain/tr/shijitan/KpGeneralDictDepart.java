package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;



import lombok.Data;

import javax.persistence.*;

@Table(name = "DictDepart")
@Data
public class KpGeneralDictDepart {
    @Id
    @Column(name = "ID_Depart", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idDepart;

    @Column(name = "DepartName")
    private String departName;

    @Column(name = "DepartType")
    private String departType;

    @Column(name = "FileLocation")
    private String fileLocation;

    @Column(name = "Summary")
    private String summary;

    @Column(name = "BriefCode")
    private String briefCode;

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

    @Column(name = "IS_Show")
    private Integer isShow;

    /**
     * 第三方医院科室id
     */
    @Column(name = "thirdIdDepart")
    private String thirdIdDepart;

    @Column(name = "InterfaceCode1")
    private String interfaceCode1;
    @Column(name = "InterfaceCode2")
    private String interfaceCode2;
    @Column(name = "InterfaceCode3")
    private String interfaceCode3;
    @Column(name = "InterfaceCode4")
    private String interfaceCode4;
    @Column(name = "InterfaceCode5")
    private String interfaceCode5;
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


}
