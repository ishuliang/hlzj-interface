package com.hjk.init.hems.hemsinterface.domain.dto.view;

import lombok.Data;

import java.io.Serializable;

/**
 * 体软电测听汇总视图（F08-I02 源查询结果）。
 *
 * <p>来源：ElecAudioMetryExtend。目标表按本地 ID_Patient 保持唯一一行。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
public class ReportViewElecAudioMetryExtend implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 体软体检号，用于定位目标人员 */
    private String patientCode;

    /** 左耳平均骨导 */
    private String leftAvgBone;

    /** 右耳平均骨导 */
    private String rightAvgBone;

    /** 左耳加权骨导 */
    private String leftWeightBone;

    /** 右耳加权骨导 */
    private String rightWeightBone;

    /** 双耳平均骨导 */
    private String bothAvgBone;

    /** 双耳高频骨导 */
    private String bothHighBone;

    /** 左耳平均气导 */
    private String leftAvgCond;

    /** 右耳平均气导 */
    private String rightAvgCond;

    /** 左耳加权气导 */
    private String leftWeightCond;

    /** 右耳加权气导 */
    private String rightWeightCond;

    /** 双耳平均气导 */
    private String bothAvgCond;

    /** 双耳高频气导 */
    private String bothHighCond;

    /** 左耳气导诊断分级 */
    private String leftCondMtmv;

    /** 右耳气导诊断分级 */
    private String rightCondMtmv;

    /** 左耳骨导诊断分级 */
    private String leftBoneMtmv;

    /** 右耳骨导诊断分级 */
    private String rightBoneMtmv;
}
