package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-07 16:58
 */
@Data
@Table(name = "SSM_Sub_Choice")
public class QuestionnaireProblemChoiceDict {

    @Id
    @Column(name = "id_choice",insertable = false)
    private Integer idChoice;

    @Column(name = "id_sub")
    private Integer idSub;

    @Column(name = "choice_name")
    private String choiceName;

    @Column(name = "choice_name_span")
    private String choiceNameSpan;

    @Column(name = "is_default")
    private Integer isDefault;

    @Column(name = "is_supplement")
    private Integer isSupplement;

    @Column(name = "displayOrder")
    private String displayOrder;

    @Column(name = "id_nextsub")
    private Integer idNextSub;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private String operateTime;

    @Column(name = "ThirdIdSub")
    private Integer thirdIdSub;

}
