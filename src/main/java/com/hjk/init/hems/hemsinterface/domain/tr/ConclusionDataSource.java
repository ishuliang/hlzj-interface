package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.io.Serializable;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ConclusionDataSource.java
 * @Description 结论数据来源
 * @createTime 2023年09月27日 16:50:00
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "voca_conclusion_data_source")
public class ConclusionDataSource implements Serializable {

    @Id
    @Column(name = "id", insertable = false)
    private Integer id;

    /**
     * 业务结论id
     */
    @Column(name = "ID_PatientConclusion")
    private Integer patientConclusionId;

    /**
     * 结论类型，1为普通体检结论，2为职业检
     */
    @Column(name = "conlusion_type")
    private Integer conclusionType;

    /**
     * 结论来源类型，1为合并结论，2为诊断引擎 3科室冲突
     */
    @Column(name = "conlusion_from_type")
    private Integer conclusionFromType;

    /**
     * 来源id，如果来源类型为合并结论，则为合并结论id，如果来源类型为诊断引擎，则为诊断引擎规则id
     */
    @Column(name = "third_id")
    private Integer thirdId;

    /**
     * 来源名称，如果来源类型为合并结论，则为合并结论的来源名称，如果来源类型为诊断引擎，则为诊断引擎规则的来源名称
     */
    @Column(name = "conlusion_from_name")
    private String conclusionFromName;

    /**
     * 科室id
     */
    @Column(name = "depart_id")
    private Integer departId;

    /**
     * 科室名称
     */
    @Column(name = "depart_name")
    private String departName;

    @Column(name = "create_time")
    private String createTime;

    @Column(name = "update_time")
    private String updateTime;

    /**
     * 条件
     */
    @Column(name = "condition")
    private String condition;

    /**
     * 节点键名 针对诊断引擎
     */
    @Column(name = "itemName")
    private String itemName;

    /**
     * 节点键值 针对诊断引擎
     */
    @Column(name = "itemValue")
    private String itemValue;

    /**
     * 项目id 针对诊断引擎
     */
    @Column(name = "itemId")
    private Integer itemId;

    /**
     * 结论id
     */
    @Column(name = "idPatientConclusion")
    private Integer idPatientConclusion;
    /**
     *  是否进总检 0不进需删除 1进不许删除
     */
    @Transient
    private Integer finalExam;
    /**
     *  进诊断依据的结论id
     */
    @Column(name = "conclusionDiagnoseBasis")
    private String conclusionDiagnoseBasis;
    /**
     *  进诊断依据的项目id
     */
    @Column(name = "examItemDiagnoseBasis")
    private String examItemDiagnoseBasis;
    /**
     *  条件来源类型
     */
    @Column(name = "examType")
    private Integer examType;
}
