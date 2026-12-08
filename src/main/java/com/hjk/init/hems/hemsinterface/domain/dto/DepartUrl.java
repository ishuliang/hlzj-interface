package com.hjk.init.hems.hemsinterface.domain.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * @author zlp
 * @description
 * @since 2025/10/30
 */
@Data
public class DepartUrl implements Serializable {
    private static final long serialVersionUID = 618159542354902986L;
    
    @ApiModelProperty("科室代码")
    private String deptCode;
    @ApiModelProperty("科室名称")
    private String deptName;
    @ApiModelProperty("科室url")
    private String urlScheme;
}
