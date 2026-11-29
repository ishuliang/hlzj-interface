package com.hjk.init.hems.hemsinterface.domain.dto;

import com.hjk.init.hems.hemsinterface.domain.tr.*;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2025/7/4
 */
@Data
public class PatientExportDTO implements Serializable {
    private static final long serialVersionUID = 8472950210718678703L;

    private List<VocaPatient> vocaPatientList;
    private List<VocaPatientDepart> vocaPatientDeparts;
    private List<VocaPatientFeeItem> vocaPatientFeeItems;
    private List<VocaPatientExamItem> vocaPatientExamItems;
    private List<Vocapatientconclusion> vocapatientconclusions;
    private List<VocaPatientExtend> vocaPatientExtends;
    private List<DictExamItem> dictExamItems;
    private List<DictFeeExam> dictFeeExams;
    private List<DictFeeItem> dictFeeItems;
    private List<DictDepart> dictdeparts;
    private List<DictConclusion> dictConclusions;

}
