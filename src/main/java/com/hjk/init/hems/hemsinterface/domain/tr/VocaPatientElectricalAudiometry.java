package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * 电测听原始点位（目标库 VocaPatientElectricalAudiometry，职业健康 F08）。
 *
 * <p>字段与目标库真实结构（hlzj_test）逐列核对一致：
 * {@code id_electrical_audiometry}(自增主键)、{@code id_patient}、{@code ear}、{@code conduct_type}、
 * {@code freq}、{@code volume}、{@code fix}、{@code is_shield}、{@code is_resp}。
 * 该表没有审计列，也没有体软原始主键列，因此不保留 ThirdElectricalAudiometryId。</p>
 *
 * <p>幂等键为本地 ID_Patient + ear + conduct_type + freq；同步时先删除该患者旧点位再全量写入。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
@Table(name = "VocaPatientElectricalAudiometry")
public class VocaPatientElectricalAudiometry implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 本地主键（自增，写入时不指定） */
    @Id
    @Column(name = "id_electrical_audiometry")
    private Integer idElectricalAudiometry;

    /** 本地人员 ID */
    @Column(name = "id_patient")
    private Integer idPatient;

    /** 1 左耳，0 右耳 */
    @Column(name = "ear")
    private Integer ear;

    /** 1 骨导，0 气导 */
    @Column(name = "conduct_type")
    private Integer conductType;

    /** 频率 */
    @Column(name = "freq")
    private String freq;

    /** 听阈/音量原始值 */
    @Column(name = "volume")
    private String volume;

    /** 修正值 */
    @Column(name = "fix")
    private String fix;

    /** 是否掩蔽 */
    @Column(name = "is_shield")
    private Integer isShield;

    /** 是否无反应 */
    @Column(name = "is_resp")
    private Integer isResp;
}
