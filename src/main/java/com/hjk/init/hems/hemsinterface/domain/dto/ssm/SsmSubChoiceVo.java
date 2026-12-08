package com.hjk.init.hems.hemsinterface.domain.dto.ssm;


import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * @Package： com.helian.selfhelp.project.selfhelpmanagment.entity
 * @Class： SsmSubChoice
 * @Description： 问卷题目选项表
 * @Author： dcd
 * @Date：Created in 2021/7/20 2:42 下午
 */
@Data
public class SsmSubChoiceVo{


    @ApiModelProperty("")
    private Integer idChoice;

    @ApiModelProperty("题目id")
    private Integer idSub;

    @ApiModelProperty("选项名称")
    private String choiceName;

    @ApiModelProperty("选项名称样式")
    private String choiceNameSpan;

    @ApiModelProperty("是否 默认")
    private Integer isDefault;

    @ApiModelProperty("是否补充")
    private Integer isSupplement;

    @ApiModelProperty("顺序")
    private String displayOrder;

    @ApiModelProperty("关联下一个题目id")
    private Integer idNextSub;

    @ApiModelProperty("关联收费项id")
    private List<Integer> ssmChoiceFeeItems;

}
