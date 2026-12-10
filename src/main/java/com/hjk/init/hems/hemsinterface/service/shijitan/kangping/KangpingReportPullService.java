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

    public synchronized void pull(LocalDate today) {
        pull(today.minusDays(20), today);
    }

    public synchronized void pull(String startTime, String endTime, Integer state) {
        LocalDateTime start = parseDateTime(startTime, false);
        LocalDateTime end = parseDateTime(endTime, true);
        Assert.isTrue(!end.isBefore(start), "结束时间不能早于开始时间");
        Assert.isTrue(!end.isAfter(LocalDateTime.now()), "结束时间不能晚于当前时间");
        int queryState = state == null ? 1 : state;
        int patientState = resolvePatientState(queryState);
        Set<String> attempted = new HashSet<>();
        for (LocalDate day = end.toLocalDate(); !day.isBefore(start.toLocalDate()); day = day.minusDays(1)) {
            LocalDateTime dayStart = day.equals(start.toLocalDate()) ? start : day.atStartOfDay();
            LocalDateTime dayEnd = day.equals(end.toLocalDate()) ? end : day.atTime(LocalTime.MAX).withNano(0);
            try {
                pullRange(dayStart, dayEnd, attempted, queryState, patientState);
            } catch (RuntimeException e) {
                log.warn("康平体检号查询失败 day={} error={}", day, e.getClass().getSimpleName());
            }
        }
    }

    private static int resolvePatientState(int requestedState) {
        Integer patientState = PATIENT_STATES.get(requestedState);
        Assert.notNull(patientState, "state只支持1、2、3、5");
        return patientState;
    }

    public synchronized void pullByPatientCode(String patientCode) {
        Assert.hasText(patientCode, "patientCode不能为空");
        pullOne(patientCode.trim(), DEFAULT_PATIENT_STATE);
    }

    private void pull(LocalDate start, LocalDate end) {
        Assert.isTrue(!end.isBefore(start), "结束日期不能早于开始日期");
        Assert.isTrue(!end.isAfter(LocalDate.now()), "结束日期不能晚于今天");
        Set<String> attempted = new HashSet<>();
        for (LocalDate day = end; !day.isBefore(start); day = day.minusDays(1)) {
            try {
                pullDay(day, attempted);
            } catch (RuntimeException e) {
                log.warn("康平当日体检号查询失败 day={} error={}", day, e.getClass().getSimpleName());
            }
        }
    }

    private static LocalDateTime parseDateTime(String value, boolean end) {
        Assert.hasText(value, "开始和结束时间不能为空");
        String text = value.trim();
        try {
            if (text.length() == 10) {
                LocalDate date = LocalDate.parse(text);
                return end ? date.atTime(23, 59, 59) : date.atStartOfDay();
            }
            return LocalDateTime.parse(text.replace(' ', 'T'), DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (DateTimeParseException failure) {
            throw new IllegalArgumentException("时间格式需为 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss", failure);
        }
    }

    private void pullDay(LocalDate day, Set<String> attempted) {
        pullRange(day.atStartOfDay(), day.atTime(23, 59, 59), attempted, DEFAULT_STATE, DEFAULT_PATIENT_STATE);
    }

    private void pullRange(LocalDateTime start, LocalDateTime end, Set<String> attempted,
                           int queryState, int patientState) {
        QueryPatientCodeRequest request = new QueryPatientCodeRequest();
        request.setStartDate(start.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        request.setEndDate(end.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        request.setState(queryState);
        List<PatientCodeResponse> rows = api.queryReportNo(request).getRsp();
        if (rows == null) {
            throw new IllegalStateException("体检号响应列表为空");
        }
        log.info("开始同步体检人数据，本次体检号数量为{}个：{}", rows.size(), JSONUtil.toJsonStr(rows));
        for (PatientCodeResponse row : rows) {
            if (row != null && StringUtils.hasText(row.getPatientCode()) && attempted.add(row.getPatientCode())) {
                try {
                    pullOne(row.getPatientCode(), patientState);
                } catch (RuntimeException e) {
                    log.warn("康平单份报告同步失败 patientCode={} error={}", row.getPatientCode(), e.getClass().getSimpleName());
                }
            }
        }
    }

    private void pullOne(String code, int state) {
        QueryPatientExamDataRequest request = new QueryPatientExamDataRequest();
        request.setPatientCodes(Collections.singletonList(code));
        request.setPageNum(1);
        request.setPageSize(1);
//        request.setState(DEFAULT_STATE);
        PatientInfoDataResponse result = api.getPatientInfoRequestList(request);
        log.info("拉取报告:{}",JSONUtil.toJsonStr(result));
        List<PatientInfoRequest> rows = result.getRows();
        // 体检号是报告唯一键。对方忽略筛选或返回多条时，整份留待重试。
        if (Boolean.TRUE.equals(result.getHasMore()) || rows == null || rows.size() != 1
                || rows.get(0) == null || !code.equals(rows.get(0).getPatientCode())) {
            throw new IllegalStateException("体检明细与请求编号不匹配");
        }
        writer.save(rows.get(0), state);
    }
}
