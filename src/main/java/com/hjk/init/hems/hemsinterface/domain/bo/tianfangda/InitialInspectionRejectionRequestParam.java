package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2025/5/14
 */
@Data
@ApiModel("初检打回分科参数")
public class InitialInspectionRejectionRequestParam implements Serializable {
    @ApiModelProperty("打回科室id列表")
    private List<String> departIds;

    @ApiModelProperty("操作人id")
    private String operateId;
    @ApiModelProperty("打回原因")
    private String refuseReason;
    @ApiModelProperty("打回医生id")
    private String refuseDoctorId;
    @ApiModelProperty("体检人id")
    private String patientId;
    @ApiModelProperty("体检编号")
    private String patientCode;
    @ApiModelProperty("操作时间")
    private String operateTime;
    
}
