package com.hjk.init.hems.hemsinterface.domain.tr;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * @author: zhousy
 * @create: 2022/6/30 14:47
 **/
@Data
@Accessors(chain = true)
@Table(name = "VocaPatientJudgment")
public class VocaPatientJudgment implements Serializable {
    @Id
    @Column(name = "ID_PatientJudgment")
    private Integer idPatientJudgment;

    /**
     * 被审核人id
     */
    @Column(name = "ID_Patient")
    private Integer idPatient;

    /**
     * 操作类型 0 总检 1复审 2终审
     */
    @Column(name = "type")
    @ApiModelProperty("操作类型 0 总检 1复审 2终审")
    private Integer type;

    /**
     * 操作动作 R 拒绝 A 通过
     */
    @Column(name = "Operation")
    @ApiModelProperty("操作动作 R 拒绝 A 通过")
    private String operation;

    @Column(name = "OperateName")
    private String operateName;

    @Column(name = "ID_Operate")
    private Integer idOperate;

    /**
     * 操作时间
     */
    @Column(name = "OperateTime")
    private String operateTime;

//    /**
//     * 数据快照
//     */
//    @Column(name = "SnapShot")
//    private String snapShot;

    /**
     * 操作备注
     */
    @Column(name = "Note")
    @ApiModelProperty("备注")
    private String note;

    /**
     * 总检医生id
     */
    @Column(name = "ID_FinalExam")
    @ApiModelProperty("总检医生id")
    private Integer idFinalExam;

    /**
     * 总检医生名称
     */
    @Column(name = "FinalExamName")
    @ApiModelProperty("总检医生名称")
    private String finalExamName;

    /**
     * 总检时间
     */
    @Column(name = "FinalExamTime")
    @ApiModelProperty("总检时间")
    private String finalExamTime;

    /**
     * 复审医生id
     */
    @Column(name = "ID_Examined")
    @ApiModelProperty("复审医生id")
    private Integer idExamined;
    /**
     * 复审医生名称
     */
    @Column(name = "ExaminedName")
    @ApiModelProperty("复审医生名称")
    private String examinedName;

    /**
     * 复审时间
     */
    @Column(name = "ExaminedTime")
    @ApiModelProperty("复审时间")
    private String examinedTime;

    /**
     * 终审医生id
     */
    @Column(name = "ID_FinalJudgment")
    @ApiModelProperty("终审医生id")
    private Integer idFinalJudgment;

    /**
     * 终审医生名称
     */
    @Column(name = "FinalJudgmentName")
    @ApiModelProperty("终审医生名称")
    private String finalJudgmentName;

    /**
     * 终审时间
     */
    @Column(name = "FinalJudgmentTime")
    @ApiModelProperty("终审时间")
    private String finalJudgmentTime;

}
