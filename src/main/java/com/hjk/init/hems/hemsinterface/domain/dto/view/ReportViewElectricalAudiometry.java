package com.hjk.init.hems.hemsinterface.domain.dto.view;

import lombok.Data;

import java.io.Serializable;

/**
 * 体软电测听原始点位视图（F08-I02 源查询结果）。
 *
 * <p>来源：VocaPatientElectricalAudiometry。sourceIdPatient 是体软人员主键，
 * <b>不能</b>直接写入目标的 ID_Patient；目标按本地 ID_Patient + ear + conduct_type + freq 幂等
 * （同步时先删该患者旧点位再全量写入）。</p>
 *
 * <p>目标表 VocaPatientElectricalAudiometry 实际没有保留体软原始主键的列，因此本 DTO 不携带源主键。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
public class ReportViewElectricalAudiometry implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 体软人员主键 id_patient */
    private Integer sourceIdPatient;

    /** 体软体检号，用于定位目标人员 */
    private String patientCode;

    /** 1 左耳，0 右耳 */
    private Integer ear;

    /** 1 骨导，0 气导 */
    private Integer conductType;

    /** 频率，常见 500/1000/2000/3000/4000/6000 */
    private String freq;

    /** 听阈/音量原始值 */
    private String volume;

    /** 修正值 */
    private String fix;

    /** 是否掩蔽 */
    private Integer isShield;

    /** 是否无反应 */
    private Integer isResp;
}
