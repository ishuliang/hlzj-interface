package com.hjk.init.hems.hemsinterface.domain.dto.common;

import com.hjk.init.hems.hemsinterface.domain.bo.ConclusionResponse;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
@ApiModel("报告推送DTO")
public class ReportPushDTO implements Serializable {
    private static final long serialVersionUID = -3821160888738546168L;

    @ApiModelProperty("患者ID")
    private Integer idPatient;

    @ApiModelProperty("体检编号")
    private String patientCode;

    @ApiModelProperty("操作人ID(第三方)")
    private Integer idOperate;

    @ApiModelProperty("操作人名称")
    private String operateName;

    @ApiModelProperty("初检人员ID")
    private Integer idFinalExam;

    @ApiModelProperty("初检人员code(第三方)")
    private String finalExamCode;

    @ApiModelProperty("初检人员名")
    private String finalExamName;

    @ApiModelProperty("初检时间")
    private String finalExamTime;

    @ApiModelProperty("终检人员ID")
    private Integer idFinalJudgment;

    @ApiModelProperty("终检人员code(第三方)")
    private String finalJudgmentCode;

    @ApiModelProperty("终检人员名")
    private String finalJudgmentName;

    @ApiModelProperty("终检时间")
    private String finalJudgmentTime;

    @ApiModelProperty("状态")
    private String status;

    @ApiModelProperty("健康建议标题是否隐藏，1-隐藏")
    private String healthSuggestTitleMark;

    @ApiModelProperty("结论列表")
    private List<ConclusionResponse> conclusionList;

    @ApiModelProperty("综述-仁济")
    private String summary;
}
