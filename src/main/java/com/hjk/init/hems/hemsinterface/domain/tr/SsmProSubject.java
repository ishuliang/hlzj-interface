package com.hjk.init.hems.hemsinterface.domain.tr;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * @Package： com.helian.selfhelp.project.selfhelpmanagment.entity
 * @Class： SsmProSubject
 * @Description： 问卷题目表
 * @Author： dcd
 * @Date：Created in 2021/7/20 2:42 下午
 */
@Data
@Table(name = "SSM_Pro_subject")
public class SsmProSubject implements Serializable {

    private static final long serialVersionUID = -5594112986685062658L;
    @Id
    @Column(name = "id_sub")
    private Integer idSub;

    @ApiModelProperty("问卷id")
    @Column(name = "ID_PRO")
    private Integer idPro;

    @ApiModelProperty("标题")
    @Column(name = "sub_name")
    private String subName;

    @ApiModelProperty("标题样式")
    @Column(name = "sub_name_span")
    private String subNameSpan;

    @ApiModelProperty("提示")
    @Column(name = "tips")
    private String tips;

    @ApiModelProperty("答案类型:0:文本;1列表单选;2列表多选;")
    @Column(name = "ans_type")
    private Integer ansType;

    @ApiModelProperty("是否必答题")
    @Column(name = "is_necessary")
    private Integer isNecessary;

    @ApiModelProperty("验证类型:0:无;1仅数字")
    @Column(name = "valid_type")
    private Integer validType;

    @ApiModelProperty("最大数字")
    @Column(name = "max_num_value")
    private Integer maxNumValue;

    @ApiModelProperty("最小数字")
    @Column(name = "min_num_value")
    private Integer minNumValue;

    @ApiModelProperty("默认值")
    @Column(name = "default_value")
    private String defaultValue;

    @ApiModelProperty("排列顺序")
    @Column(name = "ShowOrder")
    private Integer showOrder;

    @ApiModelProperty("最多选几项")
    @Column(name = "max_num_select")
    private Integer maxNumSelect;

    @ApiModelProperty("最少选几项")
    @Column(name = "min_num_select")
    private Integer minNumSelect;

    @ApiModelProperty("顺序")
    @Column(name = "displayOrder")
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

    @ApiModelProperty("")
    @Column(name = "ID_Operate")
    private Integer idOperate;

    @ApiModelProperty("")
    @Column(name = "OperateName")
    private String operateName;

    @ApiModelProperty("")
    @Column(name = "OperateTime")
    private String operateTime;

}
