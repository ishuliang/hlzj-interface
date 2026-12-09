package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientCodeRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientExamDataRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoDataResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.SyncUserDictRequestParam;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictRspVO;

import java.util.List;

public interface ExamDataService {
    KangPingResponse<PatientInfoDataResponse> queryPatientExamResult(QueryPatientExamDataRequest request);

    KangPingResponse<List<PatientCodeResponse>> queryReportNo(QueryPatientCodeRequest queryPatientCodeRequest);

    PatientInfoDataResponse getPatientInfoRequestList(QueryPatientExamDataRequest queryPatientCodeRequest);

    KangPingResponse<UserDictRspVO> queryUserInfo(SyncUserDictRequestParam request);
}
