package com.hjk.init.hems.hemsinterface.domain.vo;

import com.hjk.init.hems.hemsinterface.domain.dto.common.DepartNoteDTO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-08 13:22
 */
@Data
public class RejectInspectionRequestVO {

    private String idPatient;

    private String refuseReason;

    private String finalInspectionDoctorId;

    List<ConclusionVO> conclusions;

    @ApiModelProperty("体检编号")
    private String patientCode;

    @ApiModelProperty("操作人ID")
    private Integer operateId;

    @ApiModelProperty("操作人名称")
    private String operateName;

    @ApiModelProperty("备注")
    private String note;

    @ApiModelProperty("科室列表(含备注)")
    private List<DepartNoteDTO> departs;

    @ApiModelProperty("是否备份总检结论，1-是")
    private String isSave;
}
