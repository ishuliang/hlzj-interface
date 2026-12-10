package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Date;

@Data
@Table(name = "DictUser")
public class KpGeneralDictUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_User",insertable = false)
    private Integer idUser;

    @Column(name = "UserName")
    private String username;

    @Column(name = "LoginName")
    private String loginName;

    @Column(name = "LoginPassword")
    private String loginPassword;

    @Column(name = "Email")
    private String email;

    @Column(name = "ID_Role")
    private Integer idRole;

    @Column(name = "number")
    private String number;

    @Column(name = "IS_State")
    private String isState;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operatename;

    @Column(name = "OperateTime")
    private String operatetime;

    @Column(name = "Note")
    private String note;

    @Column(name = "IS_Super")
    private String isSuper;

    @Column(name = "PositionType")
    private String positionType;

    @Column(name = "signPic")
    private byte[] signPic;

    /**
     * 第三方人员编号
     */
    @Column(name = "thirdIdUser")
    private String thirdIdUser;
    /**
     * 签名图片地址
     */
    @Column(name = "SignPicUrl")
    private String signPicUrl;

    @Column(name = "HospitalInitialized")
    private Integer hospitalInitialized;

    @Column(name = "HospitalInitializedTime")
    private Date hospitalInitializedTime;


}
