package com.hjk.init.hems.hemsinterface.domain.wj;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * @Package： com.domain
 * @Class： VocapatientSSMdetail
 * @Description： TODO
 * @Author： dcd
 * @Date：Created in 2021/12/28 10:17 上午
 */
@Data
@Table(name = "VocapatientSSMdetail")
public class WjVocaPatientSSMdetail implements Serializable {
    @Id
    @Column(name = "id_patientssmdetail")
    private Integer idPatientSsmDetail;

    @Column(name = "id_patientSSM")
    private String idPatientSsm;

    @Column(name = "id_sub")
    private Integer idSub;

    @Column(name = "sub_name")
    private String subName;

    @Column(name = "is_selected")
    private Integer isSelected;

    @Column(name = "id_choice")
    private String idChoice;

    @Column(name = "choice_name")
    private String choiceName;

    @Column(name = "QuestionnaireQuestionId")
    private Integer questionnaireQuestionId;

    @Column(name = "QuestionType")
    private Integer questionType;

    @Column(name = "AnswerNote")
    private String answerNote;

    /**
     * 其他
     */
    @Column(name = "Others")
    private String others;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "OperateTime")
    private String operateTime;

    private static final long serialVersionUID = 1L;
}
