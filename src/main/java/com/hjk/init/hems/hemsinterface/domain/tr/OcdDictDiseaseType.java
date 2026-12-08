package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * 职业病分类字典（ocd_dict_disease_type）。
 *
 * <p>不是独立页面功能，只作为 ocd_dict_conclusion.disease_type 的依赖字典同步，不扩大疾病管理范围。
 * 该表目标库部分列名为源表的大写拼写（BriefCode/DisplayOrder/ID_Operate/OperateName/OperateTime），
 * 保持源列名。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
@Table(name = "ocd_dict_disease_type")
public class OcdDictDiseaseType implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 疾病类型主键 */
    @Id
    @Column(name = "id_disease_type")
    private Integer idDiseaseType;

    /** 疾病类型编码，被 ocd_dict_conclusion.disease_type 逻辑引用 */
    @Column(name = "disease_type_code")
    private String diseaseTypeCode;

    /** 疾病类型名称 */
    @Column(name = "disease_type_name")
    private String diseaseTypeName;

    /** 检索简码（保持源列名） */
    @Column(name = "BriefCode")
    private String briefCode;

    /** 显示顺序（保持源列名） */
    @Column(name = "DisplayOrder")
    private String displayOrder;

    /** 最后操作人 ID（保持源列名） */
    @Column(name = "ID_Operate")
    private Integer idOperate;

    /** 最后操作人姓名（保持源列名） */
    @Column(name = "OperateName")
    private String operateName;

    /** 最后操作时间（保持源列名） */
    @Column(name = "OperateTime")
    private String operateTime;
}
