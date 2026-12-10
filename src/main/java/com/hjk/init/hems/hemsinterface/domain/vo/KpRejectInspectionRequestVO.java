package com.hjk.init.hems.hemsinterface.domain.vo;

import com.hjk.init.hems.hemsinterface.domain.dto.common.DepartNoteDTO;

import lombok.Data;

import java.util.List;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-08 13:22
 */
@Data
public class KpRejectInspectionRequestVO {

    private String idPatient;

    private String refuseReason;

    private String finalInspectionDoctorId;

    List<KpConclusionVO> conclusions;

    private String patientCode;

    private Integer operateId;

    private String operateName;

    private String note;

    private List<DepartNoteDTO> departs;

    private String isSave;
}
