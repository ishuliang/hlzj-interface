package com.hjk.init.hems.hemsinterface.domain.dto.common;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

@Data
public class RejectInitialInspectionDTO {

    @ApiModelProperty("体检编号")
    private String patientCode;

    @ApiModelProperty("科室ID集合")
    private List<String> departIds;

    @ApiModelProperty("拒审原因")
    private String refuseReason;

    @ApiModelProperty("拒审医生ID")
    private String refuseDoctorId;

    @ApiModelProperty("拒审时间")
    private String refuseTime;

    @ApiModelProperty("患者ID")
    private Integer idPatient;

    @ApiModelProperty("订单编码")
    private String orderCode;

    @ApiModelProperty("分类编码")
    private String rptItemCode;

    @ApiModelProperty("主检拒审科室集合")
    private List<Integer> generalDepartIds;

    @ApiModelProperty("操作人名称")
    private String operateName;

    @ApiModelProperty("操作人ID")
    private Integer operateId;

    @ApiModelProperty("科室列表(含备注)")
    private List<DepartNoteDTO> departs;

    @ApiModelProperty("是否备份总检结论，1-是")
    private String isSave;

    @ApiModelProperty("备注")
    private String note;
}
