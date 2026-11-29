package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-07 16:38
 */
@Data
@Table(name = "SSM_Problem")
public class QuestionnaireDict {
    @Id
    @Column(name = "ID_PRO",insertable = false)
    private Integer idPro;

    @Column(name = "first_title")
    private String firstTitle;

    @Column(name = "second_title")
    private String secondTitle;

    @Column(name = "description")
    private String description;

    @Column(name = "is_description")
    private Integer isDescription;

    @Column(name = "is_state")
    private Integer isState;

    @Column(name = "ID_Create")
    private Integer idCreate;

    @Column(name = "CreateName")
    private String createName;

    @Column(name = "CreateTime")
    private String createTime;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private String operateTime;

    @Column(name = "Type")
    private Integer type;

    @Column(name = "ThirdIdPro")
    private Integer thirdIdPro;
}
