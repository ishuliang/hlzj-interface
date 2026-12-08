package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * 电测听汇总（目标库 ElecAudioMetryExtend，职业健康 F08）。
 *
 * <p>字段与目标库真实结构（hlzj_test）逐列核对一致：主键列为 {@code id_elecAudio_extend}（自增），
 * 业务唯一键为 {@code id_patient}（唯一索引 uk_elec_audio_extend_patient）。
 * 该表没有审计列。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
@Table(name = "ElecAudioMetryExtend")
public class ElecAudioMetryExtend implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 本地主键（自增，写入时不指定） */
    @Id
    @Column(name = "id_elecAudio_extend")
    private Integer idElecAudioExtend;

    /** 本地人员 ID（唯一） */
    @Column(name = "id_patient")
    private Integer idPatient;

    /** 左耳平均骨导 */
    @Column(name = "left_avg_bone")
    private String leftAvgBone;

    /** 右耳平均骨导 */
    @Column(name = "right_avg_bone")
    private String rightAvgBone;

    /** 左耳加权骨导 */
    @Column(name = "left_weight_bone")
    private String leftWeightBone;

    /** 右耳加权骨导 */
    @Column(name = "right_weight_bone")
    private String rightWeightBone;

    /** 双耳平均骨导 */
    @Column(name = "both_avg_bone")
    private String bothAvgBone;

    /** 双耳高频骨导 */
    @Column(name = "both_high_bone")
    private String bothHighBone;

    /** 左耳平均气导 */
    @Column(name = "left_avg_cond")
    private String leftAvgCond;

    /** 右耳平均气导 */
    @Column(name = "right_avg_cond")
    private String rightAvgCond;

    /** 左耳加权气导 */
    @Column(name = "left_weight_cond")
    private String leftWeightCond;

    /** 右耳加权气导 */
    @Column(name = "right_weight_cond")
    private String rightWeightCond;

    /** 双耳平均气导 */
    @Column(name = "both_avg_cond")
    private String bothAvgCond;

    /** 双耳高频气导 */
    @Column(name = "both_high_cond")
    private String bothHighCond;

    /** 左耳气导诊断分级 */
    @Column(name = "leftCondMtmv")
    private String leftCondMtmv;

    /** 右耳气导诊断分级 */
    @Column(name = "rightCondMtmv")
    private String rightCondMtmv;

    /** 左耳骨导诊断分级 */
    @Column(name = "leftBoneMtmv")
    private String leftBoneMtmv;

    /** 右耳骨导诊断分级 */
    @Column(name = "rightBoneMtmv")
    private String rightBoneMtmv;
}
