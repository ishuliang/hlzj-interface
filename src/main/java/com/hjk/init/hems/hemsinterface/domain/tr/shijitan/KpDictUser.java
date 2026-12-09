package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

@Data
@Table(name = "DictUser")
public class KpDictUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_User", insertable = false)
    private Integer idUser;

    @Column(name = "UserName")
    private String userName;

    @Column(name = "LoginName")
    private String loginName;

    @Column(name = "LoginPassword")
    private String loginPassword;

    @Column(name = "ID_Role")
    private Integer idRole;

    @Column(name = "IS_State")
    private String state;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private String operateTime;

    @Column(name = "Note")
    private String note;

    @Column(name = "IS_Super")
    private String superUser;

    @Column(name = "thirdIdUser")
    private String thirdIdUser;

    @Column(name = "HospitalInitialized")
    private Integer hospitalInitialized;
}
