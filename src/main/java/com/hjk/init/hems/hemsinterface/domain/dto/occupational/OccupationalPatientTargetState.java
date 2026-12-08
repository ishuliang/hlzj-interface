package com.hjk.init.hems.hemsinterface.domain.dto.occupational;

import lombok.Data;

import java.io.Serializable;

/**
 * 目标库人员职业同步状态（F08-I02/I03 落库前查询结果）。
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
public class OccupationalPatientTargetState implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目标 VocaPatient.ID_Patient */
    private Integer idPatient;

    /** 目标体软体检号 */
    private String patientThirdCode;

    /** 已有的职业资料 + 电测听 MD5 摘要，为空表示首次同步 */
    private String thirdOcdMd5;

    /** 目标是否复查标识 */
    private Integer isReExamSign;

    /** 报告推送状态：1 表示在重跑队列，此时跳过职业数据同步 */
    private Integer canPushReport;

    /** 是否正在重跑报告：1 表示正在重跑，此时跳过职业数据同步 */
    private Integer isRunning;

    /** 目标 VocaPatientExtend.ID_PatientExtend，为空表示扩展行尚未创建 */
    private Integer idPatientExtend;

    /** 目标库已有的电测听点位数：用于 MD5 未变化时校验目标数据是否被外部破坏（不一致则强制重写，自愈） */
    private Integer pointCount;

    /** 目标库已有的电测听汇总行数：用途同上 */
    private Integer extendCount;
}
