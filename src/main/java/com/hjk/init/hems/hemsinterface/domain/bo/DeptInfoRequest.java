package com.hjk.init.hems.hemsinterface.domain.bo;


import com.hjk.init.hems.hemsinterface.util.Md5Exclude;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import java.io.Serializable;
import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName DeptInfoRequest.java
 * @Description 分科数据
 * @createTime 2024年03月04日 09:41:00
 */
@ApiModel(description = "分科数据")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class DeptInfoRequest implements Serializable {

    @ApiModelProperty(value = "科室id", required = true)
    @NotBlank(message = "科室id不能为空")
    private String deptId;

    @Md5Exclude
    @ApiModelProperty(value = "科室名称", required = true)
    @NotBlank(message = "科室名称不能为空")
    private String deptName;

    @ApiModelProperty(value = "科室代码编号，如无科室编码就取科室标识")
    private String deptCode;

    @ApiModelProperty(value = "科室id", required = true)
    private String departId;

    @Md5Exclude
    @ApiModelProperty(value = "科室名称", required = true)
    private String departName;

    @ApiModelProperty(value = "科室代码编号，如无科室编码就取科室标识")
    private String departCode;

    @Md5Exclude
    @ApiModelProperty(value = "备注")
    private String note;

    @Md5Exclude
    @ApiModelProperty(value = "排序序号")
    private String sortNo;

    @Md5Exclude
    @ApiModelProperty(value = "科室类型，固定类型：LIS为检验科；PACS为带图片的科室；空或者其他字符暂处理为普通科室")
    private String departType;

    @Md5Exclude
    @ApiModelProperty(value = "科室状态，0弃用 1启用", required = true)
    @NotBlank(message = "科室状态不能为空")
    private String state;

    @ApiModelProperty(value = "小结数据", required = true)
    @NotBlank(message = "小结数据不能为空")
    private String summary;

    @ApiModelProperty(value = "小结时间", required = true)
    @NotBlank(message = "小结时间不能为空")
    private String summaryTime;

    @ApiModelProperty(value = "科室医生姓名", required = true)
    @NotBlank(message = "科室医生姓名不能为空")
    private String deptOperatorName;

    @ApiModelProperty(value = "科室医生id", required = true)
    @NotBlank(message = "科室医生id不能为空")
    private String deptOperatorId;

    /**
     * 科室病史
     */
    private String medicalHistory;
    @ApiModelProperty("小结医生编码")
    private String doctorCode;

    @com.alibaba.fastjson.annotation.JSONField(name = "IsCheck")
    @com.fasterxml.jackson.annotation.JsonProperty("IsCheck")
    @com.fasterxml.jackson.annotation.JsonAlias("isCheck")
    @ApiModelProperty("仁济，弃检标志：2弃检")
    private String isCheck;

    /**
     * 仅供301使用
     */
    @ApiModelProperty(value = "收费项信息")
    @NotEmpty
    @Valid
    private List<FeeItemInfoRequest> assemItemInfos;

    @ApiModelProperty(value = "收费项信息")
    @NotEmpty
    @Valid
    private List<FeeItemInfoRequest> feeItemInfos;

    @ApiModelProperty(value = "科室结果文件列表")
    private List<DeptItemCheckUrl> deptItemCheckUrls;


}
