package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-07 16:46
 */
@Data
@Table(name = "SSM_Pro_subject")
public class QuestionnaireProblemDict {

    @Id
    @Column(name = "id_sub",insertable = false)
    private Integer idSub;

    @Column(name = "ID_PRO")
    private Integer idPro;

    @Column(name = "sub_name")
    private String subName;

    @Column(name = "sub_name_span")
    private String subNameSpan;

    @Column(name = "tips")
    private String tips;

    @Column(name = "ans_type")
    private Integer ansType;

    @Column(name = "is_necessary")
    private Integer isNecessary;

    @Column(name = "valid_type")
    private Integer validType;

    @Column(name = "max_num_value")
    private Integer maxNumValue;

    @Column(name = "min_num_value")
    private Integer minNumValue;

    @Column(name = "default_value")
    private String defaultValue;

    @Column(name = "ShowOrder")
    private Integer showOrder;

    @Column(name = "max_num_select")
    private Integer maxNumSelect;

    @Column(name = "min_num_select")
    private Integer minNumSelect;

    @Column(name = "displayOrder")
    private Integer displayOrder;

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

    @Column(name = "ThirdIdPro")
    private Integer thirdIdPro;

    @Column(name = "ThirdIdSub")
    private Integer thirdIdSub;

}
