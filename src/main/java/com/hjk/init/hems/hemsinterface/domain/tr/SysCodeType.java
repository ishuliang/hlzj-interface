package com.hjk.init.hems.hemsinterface.domain.tr;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * sys_code_type
 *
 * @author dcd
 */
@Data
@Accessors(chain = true)
@Table(name = "sys_code_type")
public class SysCodeType implements Serializable {

    private static final long serialVersionUID = 3583023530041331569L;
    /**
     * 主键
     */
    @Id
    @Column(name = "sys_code_type_id")
    private Integer sysCodeTypeId;

    /**
     * 类别编码
     */
    @Column(name = "type_code")
    private String typeCode;

    /**
     * 类别名称
     */
    @Column(name = "type_name")
    private String typeName;

    /**
     * 顺序号
     */
    @Column(name = "display_order")
    private String displayOrder;

    /**
     * 简码
     */
    @Column(name = "briefcode")
    private String briefCode;

    /**
     * 1启用/0禁用
     */
    @Column(name = "is_state")
    private String isState;

    /**
     * 操作员编号
     */
    @Column(name = "id_operate")
    private Integer idOperate;

    /**
     * 操作员名称
     */
    @Column(name = "operate_name")
    private String operateName;

    /**
     * 操作时间
     */
    @Column(name = "operate_time")
    private String operateTime;

    /**
     * 1：一级code 2：二级
     */
    @Column(name = "type_level")
    private Integer typeLevel;

    /**
     * sys;hems;ocd
     */
    @Column(name = "business_level")
    private String businessLevel;

    /**
     * 父类id
     */
    @Column(name = "parent_type_code")
    private String parentTypeCode;

    /**
     * 外部编码
     */
    @Column(name = "interface_code")
    private String interfaceCode;

    @ApiModelProperty("背景色")
    @Column(name = "BackgroundColor")
    private String backgroundColor;

    @ApiModelProperty("主题色")
    @Column(name = "SubjectColor")
    private String subjectColor;
}
