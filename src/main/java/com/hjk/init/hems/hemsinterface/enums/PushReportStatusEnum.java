package com.hjk.init.hems.hemsinterface.enums;

import lombok.Getter;

/**
 * 报告推送状态枚举
 */
public enum PushReportStatusEnum {


    /**
     * 初始化
     */
    INIT(0),

    /**
     * 已录入
     */
    ENTERED(1),

    /**
     * 可推送/已生成主检结论
     */
    CAN_PUSH(2),

    /**
     * 已推送
     */
    PUSHED(3),

    /**
     * 推送失败
     */
    PUSH_FAILED(4),

    /**
     * 报告生成失败（与 hlzj 侧状态对齐）
     */
    GENERATE_REPORT_FAIL(6),

    /**
     * 体软已总检，主检报告未生成（与 hlzj 侧状态对齐）
     */
    SUMMARY_DONE_REPORT_PENDING(7),

    ;

    @Getter
    private Integer status;

    PushReportStatusEnum(Integer status) {
        this.status = status;
    }

    /**
     * 定时拉取预过滤：队列中 + 已生成/推送相关状态。
     */
    public static final java.util.List<Integer> AUTO_SYNC_SKIP_STATUSES =
            java.util.Collections.unmodifiableList(java.util.Arrays.asList(
                    ENTERED.getStatus(),
                    CAN_PUSH.getStatus(),
                    PUSHED.getStatus(),
                    PUSH_FAILED.getStatus(),
                    GENERATE_REPORT_FAIL.getStatus(),
                    SUMMARY_DONE_REPORT_PENDING.getStatus()
            ));

    /**
     * 已生成结论后的状态：禁止自动删建重录（不含队列中的 ENTERED）。
     */
    public static final java.util.List<Integer> GENERATED_OR_PUSHED_STATUSES =
            java.util.Collections.unmodifiableList(java.util.Arrays.asList(
                    CAN_PUSH.getStatus(),
                    PUSHED.getStatus(),
                    PUSH_FAILED.getStatus(),
                    GENERATE_REPORT_FAIL.getStatus(),
                    SUMMARY_DONE_REPORT_PENDING.getStatus()
            ));

    public static java.util.List<Integer> autoSyncSkipStatuses() {
        return AUTO_SYNC_SKIP_STATUSES;
    }

    public static java.util.List<Integer> generatedOrPushedStatuses() {
        return GENERATED_OR_PUSHED_STATUSES;
    }
}
