package com.hjk.init.hems.hemsinterface.service.shijitan.kangping.impl;

import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.ExamDataService;

import com.hjk.init.hems.hemsinterface.client.shijitan.kangping.KangpingClient;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientCodeRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientExamDataRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoDataResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientExamResultRequestParam;
import com.hjk.init.hems.hemsinterface.exceptions.KangpingBusinessFailure;
import com.hjk.init.hems.hemsinterface.exceptions.KangpingException;
import com.hjk.init.hems.hemsinterface.exceptions.SecurityFailure;
import com.hjk.init.hems.hemsinterface.exceptions.TokenException;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.SyncUserDictRequestParam;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictRspVO;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.util.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service("kangpingExamDataService")
@org.springframework.context.annotation.Profile({"shijitan", "shijitan-dev"})
public class ExamDataServiceImpl implements ExamDataService {
    private final KangpingClient client;

    public ExamDataServiceImpl(KangpingClient client) {
        this.client = client;
    }

    @Override
    public KangPingResponse<List<PatientCodeResponse>> queryReportNo(QueryPatientCodeRequest request) {
        try {
            KangPingResponse<List<PatientCodeResponse>> response = client.queryReportNo(request);
            // requireSuccessfulQuery(response, "查询体检编号失败");
            return response;
        } catch (SecurityFailure | TokenException | KangpingBusinessFailure failure) {
            // 加密配置、状态持久化或解密错误应明确返回，不能伪装成无报告。
            throw failure;
        } catch (Exception failure) {
            log.warn("module=business operation=queryReportNo exceptionType={}", failure.getClass().getSimpleName());
            throw new KangpingException(502, 502, "调用体软查询接口失败");
        }
    }

    @Override
    public PatientInfoDataResponse getPatientInfoRequestList(QueryPatientExamDataRequest request) {
        return queryPatientExamResult(request).getRsp();
    }

    @Override
    public KangPingResponse<UserDictRspVO> queryUserInfo(SyncUserDictRequestParam request) {
        try {
            KangPingResponse<UserDictRspVO> response = client.queryUserInfo(request);
            if (response == null || response.getCode() == null) {
                throw new KangpingException(502, 502, "体软人员查询响应无效");
            }
            if (response.getCode() != 200) {
                return response;
            }
            if (response.getRsp() == null) {
                throw new KangpingException(502, 502, "体软人员查询响应无效");
            }
            return response;
        } catch (SecurityFailure | TokenException | KangpingBusinessFailure failure) {
            throw failure;
        } catch (Exception failure) {
            log.warn("module=business operation=queryUserInfo exceptionType={}", failure.getClass().getSimpleName());
            throw new KangpingException(502, 502, "调用体软人员查询接口失败");
        }
    }

    @Override
    public KangPingResponse<PatientInfoDataResponse> queryPatientExamResult(QueryPatientExamDataRequest request) {
        PatientExamResultRequestParam param = new PatientExamResultRequestParam();
        param.setPageSize(request.getPageSize());
        param.setPageNum(request.getPageNum());
        param.setStartDate(request.getStartDate() == null ? "" : request.getStartDate());
        param.setEndDate(request.getEndDate() == null ? "" : request.getEndDate());
        param.setState(request.getState() == null ? "" : String.valueOf(request.getState()));
        param.setPatientCodes(request.getPatientCodes());
        KangPingResponse<PatientInfoDataResponse> response = client.getPatientInfoRequestList(param);
        requireSuccessfulQuery(response, "查询体检人列表失败");
        if (response.getRsp() == null) {
            throw new KangpingException(502, 502, "查询体检人列表失败");
        }
        present(response.getRsp().getRows())
                .flatMap(patient -> present(patient.getDeptInfos()))
                .forEach(this::updateDepartmentSummary);
        return response;
    }

    private void requireSuccessfulQuery(KangPingResponse<?> response, String fallback) {
        if (response == null || response.getCode() == null || response.getCode() != 200) {
            log.error(fallback);
            throw new KangpingBusinessFailure(response.getMessage());
        }
    }

    private void updateDepartmentSummary(DeptInfoRequest department) {
        String summary = present(department.getFeeItemInfos())
                .flatMap(feeItem -> present(feeItem.getExamItemInfos()))
                .map(ExamItemInfoRequest::getExamItemSummary)
                .filter(StringUtils::hasText)
                .collect(Collectors.joining());
        if (!summary.isEmpty()) {
            department.setSummary(summary);
        }
    }

    private static <T> Stream<T> present(Collection<T> values) {
        return values == null ? Stream.empty() : values.stream().filter(Objects::nonNull);
    }
}
