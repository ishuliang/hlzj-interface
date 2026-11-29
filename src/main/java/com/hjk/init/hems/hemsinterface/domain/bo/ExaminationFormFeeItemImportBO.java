package com.hjk.init.hems.hemsinterface.domain.bo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ExaminationFormFeeItemImportBO.java
 * @Description 收费项信息
 * @createTime 2024年03月06日 10:32:00
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ApiModel(value = "ExaminationFormFeeItemImportBO", description = "医院收费项")
public class ExaminationFormFeeItemImportBO {

    @ApiModelProperty("收费项编码")
    private String feeItemCode;

    @ApiModelProperty("检查结果合并的收费项目编码")
    private String feeGroups;

    @ApiModelProperty("收费项名称")
    private String feeItemName;

    @ApiModelProperty(value = "是否启用0:未启用1:启用")
    private String isState;

    @ApiModelProperty("是否完成 完成、未完成")
    private String isComplete;

    @ApiModelProperty("项目小结")
    private String summary;
    @ApiModelProperty(value = "检查人")
    private String checkDoctorName;
    @ApiModelProperty(value = "检查人签名")
    private String checkDoctorNamePic;
    @ApiModelProperty(value = "复核人")
    private String reviewDoctorName;
    @ApiModelProperty(value = "复核时间")
    private String reviewDate;
    @ApiModelProperty(value = "复核人签名")
    private String reviewDoctorNamePic;
    @ApiModelProperty(value = "检验日期")
    private String checkDate;
    @ApiModelProperty("仁济，弃检标志：2弃检")
    private String isCheck;

    @ApiModelProperty(value = "卫宁收费项弃检标记，true=已弃检，false=未弃检")
    private Boolean declined;

    @ApiModelProperty(value = "卫宁收费项强制结束标记，true=强制结束，false=未强制结束")
    private Boolean forceEnd;

    @ApiModelProperty("排序号")
    private String displayOrder;

    @ApiModelProperty("检查项目")
    private List<ExaminationFormItemImportBO> examinationItemList;
}
