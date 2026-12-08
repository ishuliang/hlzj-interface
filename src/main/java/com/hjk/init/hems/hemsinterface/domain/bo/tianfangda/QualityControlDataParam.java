package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 质控数据（推送结论接口新增节点）
 * <p>
 * 数据来源：后端业务数据库 VocaPatientCheckDepartConflict 表，按 IdPatient 关联本次体检记录。
 *
 * @author zlp
 * @since 2026/2/28
 */
@Data
@ApiModel("质控数据")
public class QualityControlDataParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("质控问题记录ID")
    private Integer idPatientDepartConflict;

    @ApiModelProperty("主检系统患者记录ID")
    private Integer idPatient;

    @ApiModelProperty("科室ID")
    private String idDepart;

    @ApiModelProperty("科室名称")
    private String departName;

    @ApiModelProperty("问题类型编码")
    private String conflictType;

    @ApiModelProperty("问题类型名称")
    private String conflictTypeName;

    @ApiModelProperty("问题描述")
    private String conflictContent;

    @ApiModelProperty("冲突检查项")
    private String conflictExamItem;

    @ApiModelProperty("冲突小结")
    private String conflictSummary;

    @ApiModelProperty("检查项名称")
    private String examItemName;

    @ApiModelProperty("收费项ID（主检系统内部ID，由ConflictData解析出的第一个非空idFeeItem）")
    private String idFeeItem;

    @ApiModelProperty("置信度（0-100）")
    private Integer confidenceScore;

    @ApiModelProperty("结果写入时间")
    private String operateTime;
}
