package com.hjk.init.hems.hemsinterface.domain.dto.ssm;

import io.swagger.annotations.ApiModelProperty;
import io.swagger.annotations.ApiParam;
import lombok.Data;

import javax.persistence.Column;
import java.util.List;

/**
 * @Package： com.helian.selfhelp.project.selfhelpmanagment.entity
 * @Class： SsmProSubject
 * @Description： 问卷题目表
 * @Author： dcd
 * @Date：Created in 2021/7/20 2:42 下午
 */
@Data
public class SsmProSubjectVo{

    private Integer idSub;

    private Integer idPro;

    @ApiModelProperty("标题")
    private String subName;

    @ApiModelProperty("标题样式")
    private String subNameSpan;

    @ApiModelProperty("提示")
    private String tips;

    @ApiModelProperty("答案类型:0:文本;1列表单选;2列表多选;")
    private Integer ansType;

    @ApiModelProperty("是否必答题")
    private Integer isNecessary;

    @ApiModelProperty("验证类型:0:无;1仅数字")
    private Integer validType;

    @ApiModelProperty("最大数字")
    private Integer maxNumValue;
    @ApiModelProperty("最小数字")

    private Integer minNumValue;

    @ApiModelProperty("默认值")
    private String defaultValue;

    @ApiModelProperty("排列顺序")
    private Integer showOrder;

    @ApiModelProperty("最多选几项")
    private Integer maxNumSelect;

    @ApiModelProperty("最少选几项")
    private Integer minNumSelect;

    @ApiModelProperty("顺序")
    private Integer displayOrder;

    @ApiModelProperty("")
    @Column(name = "ID_Create")
    private Integer idCreate;

    @ApiModelProperty("")
    @Column(name = "CreateName")
    private String createName;

    @ApiModelProperty("")
    @Column(name = "CreateTime")
    private String createTime;

    @ApiParam("题目选项")
    List<SsmSubChoiceVo> choicesList;
}
