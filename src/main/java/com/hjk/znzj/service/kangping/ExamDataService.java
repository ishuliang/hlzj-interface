package com.hjk.znzj.service.kangping;

import com.hjk.znzj.domain.bo.PatientCodeResponse;
import com.hjk.znzj.domain.bo.QueryPatientCodeRequest;
import com.hjk.znzj.domain.bo.QueryPatientExamDataRequest;
import com.hjk.znzj.domain.bo.PatientInfoDataResponse;
import com.hjk.znzj.domain.bo.PatientInfoRequest;
import com.hjk.znzj.domain.bo.ThirdApiResponse;

import java.util.List;

public interface ExamDataService {
    ThirdApiResponse<PatientInfoDataResponse> queryPatientExamResult(QueryPatientExamDataRequest request);

    List<PatientCodeResponse> queryReportNo(QueryPatientCodeRequest queryPatientCodeRequest);

    PatientInfoDataResponse getPatientInfoRequestList(QueryPatientExamDataRequest queryPatientCodeRequest);

    void importPatientExamData(PatientInfoRequest patientInfoRequest);

    void dataEntry(QueryPatientExamDataRequest queryPatientCodeRequest);
}
