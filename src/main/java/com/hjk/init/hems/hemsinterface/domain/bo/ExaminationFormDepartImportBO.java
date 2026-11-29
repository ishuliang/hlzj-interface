package com.hjk.init.hems.hemsinterface.domain.bo;

import com.alibaba.fastjson.annotation.JSONField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ApiModel(value = "ExaminationFormDepartImportBO", description = "医院科室")
public class ExaminationFormDepartImportBO {

    @ApiModelProperty("科室编号")
    private String departmentCode;

    @ApiModelProperty("医院科室")
    private String departmentName;

    @ApiModelProperty("科室类型")
    private String departmentType;

    @ApiModelProperty("科室小结")
    private String departmentSummary;

    @ApiModelProperty("科室小结时间")
    private String departmentSummaryTime;

    @ApiModelProperty("科室病史")
    private String medicalHistory;

    @ApiModelProperty("排序号")
    private String displayOrder;

    @ApiModelProperty("小结医生编码")
    private String doctorCode;

    @ApiModelProperty("仁济，弃检标志：2弃检")
    private String isCheck;

    @ApiModelProperty("收费项目")
    private List<ExaminationFormFeeItemImportBO> examinationFormFeeItemImportBOList;

}
