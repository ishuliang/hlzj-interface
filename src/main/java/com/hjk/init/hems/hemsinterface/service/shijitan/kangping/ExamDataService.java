package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientCodeRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientExamDataRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoDataResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;

import java.util.List;

public interface ExamDataService {
    ThirdApiResponse<PatientInfoDataResponse> queryPatientExamResult(QueryPatientExamDataRequest request);

    List<PatientCodeResponse> queryReportNo(QueryPatientCodeRequest queryPatientCodeRequest);

    PatientInfoDataResponse getPatientInfoRequestList(QueryPatientExamDataRequest queryPatientCodeRequest);
}
