package com.hjk.init.hems.hemsinterface.domain.dto.occupational;

import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewElectricalAudiometry;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewElecAudioMetryExtend;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewOccupationalPatientData;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 单个体检人的职业检业务数据聚合包（F08-I02/I03）。
 *
 * <p>由三个独立批量查询结果按 patientCode 聚合而成，供同一患者事务内统一落库。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
public class OccupationalPatientSyncBundle {

    /** 体软体检号，对应目标库 VocaPatient.patientThirdCode */
    private String patientCode;

    /** 人员职业资料 */
    private ReportViewOccupationalPatientData occupationalPatientData;

    /** 电测听原始点位 */
    private List<ReportViewElectricalAudiometry> electricalAudiometries = new ArrayList<>();

    /** 电测听汇总 */
    private ReportViewElecAudioMetryExtend elecAudioMetryExtend;
}
