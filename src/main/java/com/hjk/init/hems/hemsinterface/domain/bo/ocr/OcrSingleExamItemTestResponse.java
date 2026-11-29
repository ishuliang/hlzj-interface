package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.tr.OcrExamResultRecord;
import lombok.Data;

import java.util.List;

@Data
public class OcrSingleExamItemTestResponse {

    private OcrSingleExamItemTestRequest request;
    private Integer idPatient;
    private String patientCode;
    private Integer idPatientExamItem;
    private DeptInfoRequest deptInfo;
    private FeeItemInfoRequest feeItemInfo;
    private ExamItemInfoRequest examItemInfo;
    private String deptName;
    private String deptSummary;
    private String feeItemName;
    private String examItemName;
    private String examItemValue;
    private String examItemUnit;
    private String examItemRange;
    private List<OcrModelResult> extractResults;
    private List<OcrExamResultRecord> traceRecords;
}
