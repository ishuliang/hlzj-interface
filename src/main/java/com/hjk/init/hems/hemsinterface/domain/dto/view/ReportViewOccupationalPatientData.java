package com.hjk.init.hems.hemsinterface.domain.dto.view;

import lombok.Data;

import java.io.Serializable;

/**
 * 体软人员职业资料视图（F08-I02 源查询结果）。
 *
 * <p>来源：VocaPatient + VocaPatientExtend。idPatient 为体软人员主键，只作为本次源查询关联键，
 * 不作为跨系统业务键；跨系统唯一键是 patientCode（体软 VocaPatient.PatientCode），
 * 对应目标库 VocaPatient.patientThirdCode。</p>
 *
 * @author zlp
 * @since 2026-09-22
 */
@Data
public class ReportViewOccupationalPatientData implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 体软人员主键（VocaPatient.ID_Patient），仅源查询关联用 */
    private Integer idPatient;

    /** 体软体检号（VocaPatient.PatientCode），跨系统唯一键 */
    private String patientCode;

    /** 体软 VocaPatientExtend.ReExamIdPatient：本次是否由原体检生成复查；目标 IS_ReExamSign 的派生依据 */
    private Integer reExamIdPatient;

    /** 体检类型编码 */
    private String physicalTypes;

    /** 体检类型名称 */
    private String physicalTypeName;

    /** 岗位状态编码 */
    private String positionStatus;

    /** 危害因素 ID 集合 */
    private String ocdFactorId;

    /** 危害因素名称集合 */
    private String ocdFactorName;

    /** 危害因素类型集合 */
    private String ocdFactorType;
}
