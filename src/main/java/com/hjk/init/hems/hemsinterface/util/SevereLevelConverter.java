package com.hjk.init.hems.hemsinterface.util;

/**
 * 体软与智能主检之间的重症级别转换工具。
 * <p>
 * 体软数值越大越严重，智能主检数值越小越严重。
 * </p>
 */
public final class SevereLevelConverter {

    private static final int MIN_LEVEL = 1;
    private static final int MAX_LEVEL = 6;
    private static final int LEVEL_SUM = MIN_LEVEL + MAX_LEVEL;

    private SevereLevelConverter() {
    }

    /**
     * 将体软重症级别转换为智能主检重症级别。
     *
     * @param physicalLevel 体软重症级别
     * @return 智能主检重症级别
     * @throws IllegalArgumentException 等级不在1至6范围内
     */
    public static int physicalToIntelligent(int physicalLevel) {
        validate(physicalLevel);
        return LEVEL_SUM - physicalLevel;
    }

    private static void validate(int level) {
        if (level < MIN_LEVEL || level > MAX_LEVEL) {
            throw new IllegalArgumentException("重症级别必须在1至6之间，当前值：" + level);
        }
    }
}
