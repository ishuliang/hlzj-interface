package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import lombok.Data;

import java.util.List;

@Data
public class OcrTaskContext {
    private String patientCode;
    private DeptInfoRequest deptInfo;
    private FeeItemInfoRequest feeItemInfo;
    private ExamItemCheckUrl image;
    private List<OcrExtractionRule> candidateRules;
}
