package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;

import cn.hutool.json.JSONUtil;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.util.Assert;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service("shijitanKangpingReportPullService")
@Profile({"shijitan", "shijitan-dev"})
@Slf4j
public class KangpingReportPullService {
    private static final int DEFAULT_STATE = 0;
    private static final int DEFAULT_PATIENT_STATE = 5;
    // 体检号查询使用业务状态，数据库 IS_State 使用报告状态。
    private static final Map<Integer, Integer> PATIENT_STATES;

    static {
        Map<Integer, Integer> states = new HashMap<>();
        states.put(1, 5);
        states.put(2, 6);
        states.put(3, 8);
        states.put(5, 3);
        PATIENT_STATES = Collections.unmodifiableMap(states);
    }

    private final ExamDataService api;
    private final KangpingReportWriter writer;

    public KangpingReportPullService(ExamDataService api, KangpingReportWriter writer) {
        this.api = api;
        this.writer = writer;
    }



    private static int resolvePatientState(int requestedState) {
        Integer patientState = PATIENT_STATES.get(requestedState);
        Assert.notNull(patientState, "state只支持1、2、3、5");
        return patientState;
    }



    public synchronized void pullRange(QueryPatientCodeRequest request) {
        int patientState = resolvePatientState(request.getState());
        List<PatientCodeResponse> rows = api.queryReportNo(request).getRsp();
        if (rows == null) {
            throw new IllegalStateException("体检号响应列表为空");
        }
        log.info("开始同步体检人数据{}-{}，本次体检号数量为{}个：{}"
                , request.getStartDate(), request.getEndDate(), rows.size(), JSONUtil.toJsonStr(rows));
        for (PatientCodeResponse row : rows) {
            if (row != null && StringUtils.hasText(row.getPatientCode())) {
                String patientCode = row.getPatientCode();
                try {
                    pullOne(patientCode, patientState);
                } catch (Exception failure) {
                    log.error("体检号{}报告同步失败，继续处理后续体检号，异常类型={}，原因={}",
                            patientCode, failure.getClass().getSimpleName(), failure.getMessage(), failure);
                }
            }
        }
    }

    private void pullOne(String code, int state) {
        QueryPatientExamDataRequest request = new QueryPatientExamDataRequest();
        request.setPatientCodes(Collections.singletonList(code));
        request.setPageNum(1);
        request.setPageSize(1);
        PatientInfoDataResponse result = api.getPatientInfoRequestList(request);
        log.info("拉取报告:{}", JSONUtil.toJsonStr(result));
        List<PatientInfoRequest> rows = result.getRows();
        if (rows == null || rows.size() != 1
                || rows.get(0) == null || !code.equals(rows.get(0).getPatientCode())) {
            throw new IllegalStateException("体检明细与请求编号不匹配");
        }
        writer.save(rows.get(0), state);
    }
}
