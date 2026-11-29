package com.hjk.init.hems.hemsinterface.domain.tr;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * @Package： com.helian.selfhelp.project.selfhelpmanagment.entity
 * @Class： SsmProblem
 * @Description： 问卷主体表
 * @Author： dcd
 * @Date：Created in 2021/7/20 2:42 下午
 */
@Data
@Table(name = "SSM_Problem")
public class SsmProblem{

    @Id
    @Column(name = "ID_PRO")
    private Integer idPro;

    @ApiModelProperty("问卷名称")
    @Column(name = "first_title")
    private String firstTitle;

    @ApiModelProperty("二级标题")
    @Column(name = "second_title")
    private String secondTitle;

    @ApiModelProperty("问卷说明")
    @Column(name = "description")
    private String description;

    @ApiModelProperty("是否显示说明")
    @Column(name = "is_description")
    private Integer isDescription;

    @ApiModelProperty("是否启用")
    @Column(name = "is_state")
    private Integer isState;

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

    @ApiModelProperty("1体软问卷2检前问卷")
    @Column(name = "type")
    private Integer type;
}
