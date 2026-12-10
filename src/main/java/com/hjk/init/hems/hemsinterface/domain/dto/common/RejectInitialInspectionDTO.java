package com.hjk.init.hems.hemsinterface.domain.dto.common;

import lombok.Data;

import java.util.List;

@Data
public class RejectInitialInspectionDTO {

    private String patientCode;

    private List<String> departIds;

    private String refuseReason;

    private String refuseDoctorId;

    private String refuseTime;

    private Integer idPatient;

    private String orderCode;

    private String rptItemCode;

    private List<Integer> generalDepartIds;

    private String operateName;

    private Integer operateId;

    private List<DepartNoteDTO> departs;

    private String isSave;

    private String note;
}
