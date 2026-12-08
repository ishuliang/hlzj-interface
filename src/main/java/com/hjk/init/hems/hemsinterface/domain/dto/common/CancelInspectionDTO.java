package com.hjk.init.hems.hemsinterface.domain.dto.common;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
public class CancelInspectionDTO {

    @ApiModelProperty("体检编号")
    private String patientCode;

    @ApiModelProperty("患者ID")
    private Integer idPatient;

    @ApiModelProperty("拒审原因")
    private String refuseReason;

    @ApiModelProperty("拒审医生ID")
    private String refuseDoctorId;

    @ApiModelProperty("初检人员ID")
    private Integer idFinalExam;

    @ApiModelProperty("初检人员名")
    private String finalExamName;

    @ApiModelProperty("初检时间")
    private String finalExamTime;

    @ApiModelProperty("终检人员ID")
    private Integer idFinalJudgment;

    @ApiModelProperty("终检人员名")
    private String finalJudgmentName;

    @ApiModelProperty("终检时间")
    private String finalJudgmentTime;

    @ApiModelProperty("状态")
    private String status;

    @ApiModelProperty("健康建议标题隐藏标记")
    private String healthSuggestTitleMark;

    @ApiModelProperty("操作人ID")
    private String operateId;

    @ApiModelProperty("操作人名称")
    private String operateName;

    @ApiModelProperty("重置操作 1=重置不保留数据，2=重置并保留数据")
    private Integer reset;

    @ApiModelProperty("兼容主检备注字段")
    private String note;
}
