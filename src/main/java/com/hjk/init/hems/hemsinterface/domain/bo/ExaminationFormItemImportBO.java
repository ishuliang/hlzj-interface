package com.hjk.init.hems.hemsinterface.domain.bo;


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
@ApiModel(value = "ExaminationFormItemImportBO", description = "检查项目")
public class ExaminationFormItemImportBO {

    @ApiModelProperty("检查项分类编码")
    private String rptItemCode;

    @ApiModelProperty("检查项目编码")
    private String itemCode;

    @ApiModelProperty("检查项目名称")
    private String itemName;

    @ApiModelProperty("检查结果结论（影像类的为科室结论）")
    private String itemCheckResult;

    @ApiModelProperty("影像描述")
    private String itemImageDesc;

    @ApiModelProperty("分类")
    private String classification;

    @ApiModelProperty("项目异常标志")
    private String itemAbnormalFlag;

    @ApiModelProperty(value = "检查结果值（影像类的为影像描述）")
    private String examItemValue;

    @ApiModelProperty(value = "范围最大值")
    private String rangeMaxValue;

    @ApiModelProperty(value = "检查项小结")
    private String examItemSummary;

    @ApiModelProperty(value = "范围最小值")
    private String rangeMinValue;

    @ApiModelProperty(value = "范围值")
    private String rangeValue;

    @ApiModelProperty(value = "单位")
    private String unit;

    @ApiModelProperty(value = "是否是危急值1=是，2=不是")
    private Integer danger;

    @ApiModelProperty(value = "异常标志")
    private String abnormalFlag;

    @ApiModelProperty(value = "检查项结果图片链接数组")
    private List<ExamItemCheckUrl> examItemCheckUrls;

    @ApiModelProperty(value = "检查项备注")
    private String examItemNote;

    @ApiModelProperty(value = "检查项目签名者id", required = true)
    private Integer examItemSignId;

    @ApiModelProperty(value = "检查项目签名者姓名",required = true)
    private String examItemSignName;

    @ApiModelProperty(value = "检查项目签名时间",required = true)
    private String examItemSignTime;

    @ApiModelProperty(value = "检查项目签名图片")
    private String examItemSignPic;

    @ApiModelProperty(value = "检查项操作人Id", required = true)
    private Integer examItemOperateId;

    @ApiModelProperty(value = "检查项操作人姓名")
    private String examItemOperateName;

    @ApiModelProperty(value = "检查项操作时间", required = true)
    private String examItemOperateTime;

    @ApiModelProperty("化验类别")
    private String itemChemistryType;

    @ApiModelProperty(value = "检查人")
    private String checkDoctorName;
    @ApiModelProperty(value = "检查人签名")
    private String checkDoctorNamePic;
    @ApiModelProperty(value = "复核人")
    private String reviewDoctorName;
    @ApiModelProperty(value = "复核人签名")
    private String reviewDoctorNamePic;
    @ApiModelProperty(value = "检验日期")
    private String checkDate;
    @ApiModelProperty(value = "影像号")
    private String imageNumber;
    @ApiModelProperty(value = "检查号")
    private String checkNumber;
    @ApiModelProperty(value = "检查小组")
    private String checkGroupName;

    @ApiModelProperty(value = "排序号")
    private String displayOrder;

    @ApiModelProperty(value = "是否历年 0否 1是")
    private Integer isCalendarData;
}
