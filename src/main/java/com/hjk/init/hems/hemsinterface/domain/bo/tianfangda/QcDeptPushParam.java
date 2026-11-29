package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 分科数据推送参数（质控待办同步 → 推送主检服务）
 *
 * @author zlp
 * @since 2026/2/28
 */
@Data
@ApiModel("分科数据推送参数")
public class QcDeptPushParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("体检号")
    private String patientCode;

    @ApiModelProperty("分科数据")
    private DeptInfoRequest deptInfo;
}
