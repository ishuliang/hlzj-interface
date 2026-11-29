package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.dto.occupational.OccupationalPatientTargetState;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewOccupationalPatientData;
import com.hjk.init.hems.hemsinterface.domain.tr.ElecAudioMetryExtend;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientElectricalAudiometry;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 体检人职业检业务数据（F08-I02/I03）目标库写入 Mapper。
 *
 * <p>全部使用显式列 SQL：
 * <ul>
 *     <li>{@code VocaPatient.ThirdOcdMd5} / {@code IS_ReExamSign} 由 F08 迁移脚本新增，
 *         不能走 tk.mybatis 通用 SQL，否则 DDL 未执行时会影响现有链路；</li>
 *     <li>职业资料为“完整快照”语义，允许被有效源记录覆盖为空。</li>
 * </ul>
 * </p>
 *
 * @author zlp
 * @since 2026-09-22
 */
public interface OccupationalPatientSyncMapper {

    /**
     * 按体软体检号（目标 VocaPatient.patientThirdCode）定位人员，这是 F08 的统一匹配方式。
     */
    List<OccupationalPatientTargetState> selectOccupationalStateByThirdCode(@Param("patientCode") String patientCode);

    /**
     * 历史数据兼容：按目标 VocaPatient.PatientCode 定位人员。仅在 patientThirdCode 匹配不到时使用。
     */
    List<OccupationalPatientTargetState> selectOccupationalStateByPatientCode(@Param("patientCode") String patientCode);

    /**
     * 更新职业同步状态列：ThirdOcdMd5 与 IS_ReExamSign。
     */
    int updateOccupationalSyncState(@Param("idPatient") Integer idPatient,
                                    @Param("thirdOcdMd5") String thirdOcdMd5,
                                    @Param("isReExamSign") Integer isReExamSign);

    /**
     * 全量覆盖职业资料（目标库已存在这些列，允许被有效源记录清空）。
     */
    int updateOccupationalPatientExtend(@Param("idPatient") Integer idPatient,
                                        @Param("data") ReportViewOccupationalPatientData data,
                                        @Param("operatorId") Integer operatorId,
                                        @Param("operatorName") String operatorName,
                                        @Param("operateTime") String operateTime);

    /**
     * 目标 VocaPatientExtend 尚无该人员扩展行时新增。
     */
    int insertOccupationalPatientExtend(@Param("idPatient") Integer idPatient,
                                        @Param("data") ReportViewOccupationalPatientData data,
                                        @Param("operatorId") Integer operatorId,
                                        @Param("operatorName") String operatorName,
                                        @Param("operateTime") String operateTime);

    /**
     * 删除该患者的电测听旧点位（先删后全量写，保证重复同步不产生重复点位）。
     */
    int deleteElectricalAudiometries(@Param("idPatient") Integer idPatient);

    /**
     * 批量写入电测听点位。
     */
    int insertElectricalAudiometries(@Param("list") List<VocaPatientElectricalAudiometry> list);

    /**
     * 电测听汇总按 ID_Patient 唯一行 upsert。
     */
    int upsertElecAudioMetryExtend(ElecAudioMetryExtend entity);
}
