package com.hjk.init.hems.hemsinterface.domain.tr;


import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * @Package： com.helian.selfhelp.project.selfhelpmanagment.entity
 * @Class： SsmSubChoice
 * @Description： 问卷题目选项表
 * @Author： dcd
 * @Date：Created in 2021/7/20 2:42 下午
 */
@Data
@Table(name = "SSM_Sub_Choice")
public class SsmSubChoice implements Serializable {

    private static final long serialVersionUID = -984058347044371922L;
    @Id
    @Column(name = "id_choice")
    private Integer idChoice;

    @ApiModelProperty("题目id")
    @Column(name = "id_sub")
    private Integer idSub;

    @ApiModelProperty("选项名称")
    @Column(name = "choice_name")
    private String choiceName;

    @ApiModelProperty("选项名称样式")
    @Column(name = "choice_name_span")
    private String choiceNameSpan;

    @ApiModelProperty("是否 默认")
    @Column(name = "is_default")
    private Integer isDefault;

    @ApiModelProperty("是否补充")
    @Column(name = "is_supplement")
    private Integer isSupplement;

    @ApiModelProperty("顺序")
    @Column(name = "displayOrder")
    private String displayOrder;

    @ApiModelProperty("关联下一个题目id")
    @Column(name = "id_nextsub")
    private Integer idNextSub;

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
