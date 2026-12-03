package com.hjk.znzj.service.kangping.impl;

import com.hjk.znzj.service.kangping.ExamDataService;

import com.hjk.znzj.client.kangping.KangpingClient;
import com.hjk.znzj.domain.bo.PatientCodeResponse;
import com.hjk.znzj.domain.bo.QueryPatientCodeRequest;
import com.hjk.znzj.domain.bo.QueryPatientExamDataRequest;
import com.hjk.znzj.domain.bo.kangping.QueryReportNoRequestParam;
import com.hjk.znzj.domain.bo.ThirdApiResponse;
import com.hjk.znzj.domain.bo.PatientInfoDataResponse;
import com.hjk.znzj.domain.bo.PatientInfoRequest;
import com.hjk.znzj.domain.bo.kangping.PatientExamResultRequestParam;
import com.hjk.znzj.exception.SecurityFailure;
import java.util.Collections;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.ObjectProvider;

@Slf4j
@Service("kangpingExamDataService")
public class ExamDataServiceImpl implements ExamDataService {
    private final KangpingClient client;
    private final ObjectProvider<PatientExamDataEntry> dataEntries;

    public ExamDataServiceImpl(KangpingClient client, ObjectProvider<PatientExamDataEntry> dataEntries) {
        this.client = client;
        this.dataEntries = dataEntries;
    }

    @Override
    public List<PatientCodeResponse> queryReportNo(QueryPatientCodeRequest request) {
        QueryReportNoRequestParam param = new QueryReportNoRequestParam();
        // 原接口使用 WriteNullStringAsEmpty，未传时间时向体软发送空字符串。
        param.setStartDate(request.getStartDate() == null ? "" : request.getStartDate());
        param.setEndDate(request.getEndDate() == null ? "" : request.getEndDate());
        param.setState(request.getState());
        try {
            ThirdApiResponse<List<PatientCodeResponse>> response = client.queryReportNo(param);
            if (response != null && Integer.valueOf(200).equals(response.getCode())) {
                return response.getRsp();
            }
            log.info("查询体检编号失败");
        } catch (SecurityFailure failure) {
            // 加密配置、状态持久化或解密错误应明确返回，不能伪装成无报告。
            throw failure;
        } catch (Exception failure) {
            log.warn("查询体检编号异常，异常类型={}", failure.getClass().getSimpleName());
        }
        return Collections.emptyList();
    }

    @Override
    public PatientInfoDataResponse getPatientInfoRequestList(QueryPatientExamDataRequest request) {
        PatientExamResultRequestParam param = new PatientExamResultRequestParam();
        param.setPageSize(request.getPageSize());
        param.setPageNum(request.getPageNum());
        param.setStartDate(request.getStartDate() == null ? "" : request.getStartDate());
        param.setEndDate(request.getEndDate() == null ? "" : request.getEndDate());
        param.setState(request.getState() == null ? "" : String.valueOf(request.getState()));
        param.setPatientCodes(request.getPatientCodes());
        ThirdApiResponse<PatientInfoDataResponse> response = client.getPatientInfoRequestList(param);
        if (response == null || !Integer.valueOf(200).equals(response.getCode()) || response.getRsp() == null) {
            throw new SecurityFailure(502, "KANGPING_QUERY_FAILED", "查询体检人列表失败");
        }
        return response.getRsp();
    }

    @Override
    public void dataEntry(QueryPatientExamDataRequest request) {
        PatientExamDataEntry entry = requireDataEntry();
        PatientInfoDataResponse response = getPatientInfoRequestList(request);
        if (response.getRows() == null) {
            throw new SecurityFailure(502, "KANGPING_INVALID_RESPONSE", "体软响应缺少 rows");
        }
        // 与原 dataEntry 一致：只处理本次请求指定的一页，不自动拉取其他页。
        for (PatientInfoRequest patient : response.getRows()) {
            entry.importPatientExamData(patient);
        }
    }

    @Override
    public void importPatientExamData(PatientInfoRequest patientInfoRequest) {
        requireDataEntry().importPatientExamData(patientInfoRequest);
    }

    private PatientExamDataEntry requireDataEntry() {
        PatientExamDataEntry entry = dataEntries.getIfAvailable();
        if (entry == null) {
            throw new SecurityFailure(503, "KANGPING_DATA_ENTRY_DISABLED", "请配置数据库和 Redis，并启用 kangping.data-entry.enabled");
        }
        return entry;
    }
}
