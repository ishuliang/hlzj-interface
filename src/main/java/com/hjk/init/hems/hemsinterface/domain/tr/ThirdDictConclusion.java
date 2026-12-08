package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * @Description：第三方建议字典表
 */
@Data
@Table(name = "ThirdDictConclusion")
public class ThirdDictConclusion {
    @Id
    @Column(name = "IdThirdDictConclusion", insertable = false)
    private Integer idThirdDictConclusion;
    /**
     * 第三方id
     */
    @Column(name = "ThirdId")
    private String thirdId;

    @Column(name = "ConclusionName")
    private String conclusionName;

    /**
     * 建议
     */
    @Column(name = "Suggest")
    private String suggest;

    /**
     * 疾病解释
     */
    @Column(name = "analysis")
    private String analysis;

    /**
     * 建议
     */
    @Column(name = "isState")
    private String isState;

    /**
     * 简码
     */
    @Column(name = "briefCode")
    private String briefCode;

    /**
     * 本系统字典表对应的id
     */
    @Column(name = "IdConclusion")
    private Integer idConclusion;
}
