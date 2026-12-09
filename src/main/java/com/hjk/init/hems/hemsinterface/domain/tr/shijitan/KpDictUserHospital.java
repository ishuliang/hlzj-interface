package com.hjk.init.hems.hemsinterface.domain.tr.shijitan;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Date;

@Data
@Table(name = "DictUserHospital")
public class KpDictUserHospital {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_UserHospital", insertable = false)
    private Long idUserHospital;

    @Column(name = "ID_User")
    private Integer idUser;

    @Column(name = "HospitalCode")
    private String hospitalCode;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private Date operateTime;
}
