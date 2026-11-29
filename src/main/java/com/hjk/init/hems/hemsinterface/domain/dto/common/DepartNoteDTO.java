package com.hjk.init.hems.hemsinterface.domain.dto.common;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
public class DepartNoteDTO {

    @ApiModelProperty("科室ID")
    private Integer idDepart;

    @ApiModelProperty("备注")
    private String note;
}
