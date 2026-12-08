package com.hjk.init.hems.hemsinterface.domain.dto;

import lombok.Builder;
import lombok.Value;

/** 任务进度快照；只保留本进程最近一次任务，不暴露患者信息。 */
@Value
@Builder(toBuilder = true)
public class MianyangPendingStatusJob {
    String jobId;
    String status;
    int total;
    int processed;
    int updated;
    int skipped;
    int failed;
    String message;
}
