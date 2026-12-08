package com.hjk.init.hems.hemsinterface.enums;

/**
 * 报告状态 初检打回分科、完成初检、终审退回初检、完成终检
 */
public enum ReportOperateEnum {

    /**
     * 初检打回分科
     */
    INITIAL_CHECK_BACK_TO_DEPARTMENT("初检打回分科", "初检打回分科"),

    /**
     * 完成初检
     */
    COMPLETE_INITIAL_CHECK("完成初检", "完成初检"),

    /**
     * 终审退回初检
     */
    FINAL_REVIEW_BACK_TO_INITIAL_CHECK("终审退回初检", "终审退回初检"),

    /**
     * 完成终检
     */
    COMPLETE_FINAL_CHECK("完成终检", "完成终检");

    private final String code;
    private final String description;

    ReportOperateEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }


}
