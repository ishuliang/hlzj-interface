package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.dto.MianyangSourceStatus;
import com.hjk.init.hems.hemsinterface.domain.dto.MianyangPendingStatusJob;
import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import com.hjk.init.hems.hemsinterface.mapper.tr.MianyangPendingStatusMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Conditional;
import com.hjk.init.hems.hemsinterface.config.MianyangSourceCondition;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

@Slf4j
@Service("mianyangPendingStatusService")
@Conditional(MianyangSourceCondition.class)
public class MianyangPendingStatusService {
    @Resource
    private MianyangPendingStatusMapper mapper;
    @Resource
    private MianyangPendingStatusClient client;
    @Resource(name = "mianyangPendingStatusExecutor")
    private Executor executor;
    private volatile MianyangPendingStatusJob current;

    public synchronized MianyangPendingStatusJob start() {
        if (current != null && ("QUEUED".equals(current.getStatus()) || "RUNNING".equals(current.getStatus()))) {
            return current;
        }
        current = MianyangPendingStatusJob.builder().jobId(UUID.randomUUID().toString()).status("QUEUED")
                .message("等待执行").build();
        try {
            executor.execute(this::run);
        } catch (RuntimeException e) {
            current = current.toBuilder().status("FAILED").message("任务提交失败，请稍后重试").build();
            log.error("绵阳状态同步任务提交失败", e);
        }
        return current;
    }

    public MianyangPendingStatusJob current() {
        return current;
    }

    void run() {
        try {
            int upper = mapper.upperBound();
            current = current.toBuilder().status("RUNNING").total(mapper.countPending(upper))
                    .message("正在核对体软状态").build();
            int after = 0;
            while (true) {
                List<VocaPatient> page = mapper.page(after, upper);
                if (page.isEmpty()) {
                    break;
                }
                processPage(page);
                after = page.get(page.size() - 1).getIdPatient();
                log.info("绵阳待总检状态同步进度：{}", current);
            }
            current = current.toBuilder().status(current.getFailed() == 0 ? "COMPLETED" : "PARTIAL")
                    .message("状态核对结束；仅更新报告状态").build();
        } catch (Exception e) {
            current = current.toBuilder().status("FAILED").message("任务中断，已完成的状态更新保留，可重新提交").build();
            log.error("绵阳待总检状态同步中断，jobId={}", current.getJobId(), e);
        }
    }

    private void processPage(List<VocaPatient> patients) {
        Map<String, List<MianyangSourceStatus>> states;
        try {
            List<String> codes = patients.stream().map(VocaPatient::getPatientCode).collect(Collectors.toList());
            states = client.query(codes).stream().collect(Collectors.groupingBy(MianyangSourceStatus::getPatientCode));
        } catch (Exception e) {
            for (VocaPatient patient : patients) {
                record(false, true);
                log.error("体软状态查询失败，patientCode={}，继续后续批次", patient.getPatientCode(), e);
            }
            return;
        }
        for (VocaPatient patient : patients) {
            syncOne(patient, states.get(patient.getPatientCode()));
        }
    }

    private void syncOne(VocaPatient patient, List<MianyangSourceStatus> matches) {
        try {
            if (matches == null || matches.size() != 1) {
                throw new IllegalStateException("体软未返回此报告状态或返回重复编号");
            }
            MianyangSourceStatus state = matches.get(0);
            if (state.getState() == null || !state.getState().matches("[0-9]")) {
                throw new IllegalStateException("体软返回无效报告状态");
            }
            String next = Integer.parseInt(state.getState()) >= 6 ? state.getState() : null;
            boolean updated = next != null && mapper.advance(patient.getIdPatient(), patient.getIsState(), next) == 1;
            record(updated, false);
        } catch (Exception e) {
            record(false, true);
            log.error("绵阳单份报告状态同步失败，patientCode={}，继续其余报告", patient.getPatientCode(), e);
        }
    }

    private void record(boolean updated, boolean failed) {
        current = current.toBuilder().processed(current.getProcessed() + 1)
                .updated(current.getUpdated() + (updated ? 1 : 0))
                .failed(current.getFailed() + (failed ? 1 : 0))
                .skipped(current.getSkipped() + (!updated && !failed ? 1 : 0)).build();
    }
}
