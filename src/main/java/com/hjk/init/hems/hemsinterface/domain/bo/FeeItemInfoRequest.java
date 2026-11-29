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
import java.util.List;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName FeeItemInfoRequest.java
 * @Description 收费项信息
 *    "feeItemId":"HY0002",
 *                     "feeItemName":"尿常规",
 *                     "gender":0,
 *                     "marriage":1,
 *                     "price":6,
 *                     "describe":"",
 *                     "isState":1,
 *                     "sortNo":1,
 * @createTime 2024年03月04日 09:32:00
 */
@Data
@ApiModel(description = "收费项信息")
@AllArgsConstructor
@NoArgsConstructor
public class FeeItemInfoRequest {

    @ApiModelProperty(value = "收费项目唯一标识", required = true)
    @NotEmpty(message = "收费项目唯一标识不能为空")
    private String feeItemId;

    @Md5Exclude
    @ApiModelProperty(value = "收费项目名称", required = true)
    @NotBlank(message = "收费项目名称不能为空")
    private String feeItemName;
    @Md5Exclude
    @ApiModelProperty(value = "收费项目名称不能为空")
    private String assemItemName;

    @ApiModelProperty(value = "收费项目代码编号，如无收费项目编码就取收费项目标识")
    private String feeItemCode;

    @ApiModelProperty(value = "检查结果合并的项目编码")
    private String feeGroups;

    @ApiModelProperty(value = "收费项目代码编号，如无收费项目编码就取收费项目标识")
    private String assemItemCode;

    @Md5Exclude
    @ApiModelProperty(value = "性别0:未知1:男2:女")
    private String gender;

    @Md5Exclude
    @ApiModelProperty(value = "婚姻0:未婚1:已婚、2:未知")
    private String marriage;

    @Md5Exclude
    @ApiModelProperty(value = "价格")
    private String price;

    @Md5Exclude
    @ApiModelProperty(value = "描述")
    private String describe;

    @Md5Exclude
    @ApiModelProperty(value = "是否启用0:未启用1:启用", required = true)
    @NotBlank(message = "是否启用不能为空")
    private String isState;

    @Md5Exclude
    @ApiModelProperty(value = "排序号")
    private String sortNo;

    @ApiModelProperty(value = "项目小结")
    private String summary;

    @ApiModelProperty(value = "检查项信息")
    @NotEmpty
    @Valid
    private List<ExamItemInfoRequest> examItemInfos;

    @ApiModelProperty(value = "是否完成")
    private String finished_sign;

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
    @ApiModelProperty(value = "检查信息 2延期 3弃检")
    private String isExamine;
    @ApiModelProperty(value = "收费项备注")
    private String examineReason;
    @ApiModelProperty(value = "卫宁收费项弃检标记，true=已弃检，false=未弃检")
    private Boolean declined;
    @ApiModelProperty(value = "卫宁收费项强制结束标记，true=强制结束，false=未强制结束")
    private Boolean forceEnd;
    @ApiModelProperty(value = "体软收费项院区编码（DictFeeItem.District），写入主检 DictFeeItem.HospitalCode")
    private String district;


    public String getFeeItemId() {
        return feeItemId != null ? feeItemId : assemItemCode;
    }

    public String getFeeItemName() {
        return feeItemName != null ? feeItemName : assemItemName;
    }
}
