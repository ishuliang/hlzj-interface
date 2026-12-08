package com.hjk.init.hems.hemsinterface.domain.bo;

import com.hjk.init.hems.hemsinterface.util.Md5Exclude;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;
import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ExamItemInfoRequest.java
 * @Description 检查项信息集合
 * @createTime 2024年03月04日 09:48:00
 */
@ApiModel(description = "检查项信息集合")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExamItemInfoRequest implements Serializable {

    @Md5Exclude
    @ApiModelProperty(value = "分类编码")
    private String rptItemCode;

    @ApiModelProperty(value = "检查项目id", required = true)
    private String examItemId;

    @Md5Exclude
    @ApiModelProperty(value = "检查项目名称", required = true)
    @NotBlank(message = "检查项目名称不能为空")
    private String examItemName;

    @ApiModelProperty(value = "检查结果值（影像类的为影像描述）")
    private String examItemValue;

    @Md5Exclude
    @ApiModelProperty(value = "序号")
    private String sortNo;

    @ApiModelProperty(value = "检查结果结论（影像类的为科室结论）")
    private String examItemResult;

    @ApiModelProperty(value = "检查建议")
    private String examItemSuggest;

    @ApiModelProperty(value = "影像所见")
    private String examItemView;

    @ApiModelProperty(value = "范围最大值")
    private String rangeMaxValue;

    @ApiModelProperty(value = "范围最小值")
    private String rangeMinValue;

    @ApiModelProperty(value = "范围值")
    private String rangeValue;

    @ApiModelProperty(value = "单位")
    private String unit;

    @Md5Exclude
    @ApiModelProperty(value = "类别")
    private String classification;

    @ApiModelProperty(value = "是否是危急值1=是，2=不是")
    private String danger;

    @ApiModelProperty(value = "检查项结果图片链接数组")
    private List<ExamItemCheckUrl> examItemCheckUrls;

    @Md5Exclude
    @ApiModelProperty(value = "重症级别id")
    private String examItemSevereLevelId;

    @Md5Exclude
    @ApiModelProperty(value = "重症级别名称")
    private String examItemSevereLevelName;

    @ApiModelProperty(value = "lis的标记符，类似↑或者+之类的")
    private String examItemLisTag;

    @ApiModelProperty(value = "异常标志")
    private String abnormalFlag;

    @ApiModelProperty(value = "检查项备注")
    private String examItemNote;

    @ApiModelProperty(value = "检查项目签名者id", required = true)
    private String examItemSignId;

    @ApiModelProperty(value = "检查项目签名者姓名",required = true)
    @NotBlank(message = "检查项目签名者姓名不能为空")
    private String examItemSignName;

    @ApiModelProperty(value = "检查项目签名时间",required = true)
    private String examItemSignTime;

    @ApiModelProperty(value = "检查项目签名图片")
    private String examItemSignPic;

    @ApiModelProperty(value = "检查项操作人Id", required = true)
    private String examItemOperateId;

    @ApiModelProperty(value = "检查项操作人姓名")
    @NotBlank(message = "检查项操作人姓名不能为空")
    private String examItemOperateName;

    @ApiModelProperty(value = "检查项操作时间", required = true)
    @NotBlank(message = "检查项操作时间不能为空")
    private String examItemOperateTime;

    @ApiModelProperty(value = "检查项小结")
    private String examItemSummary;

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
    @ApiModelProperty(value = "体软检查项业务id")
    private Integer idPatientExamItem;
}
