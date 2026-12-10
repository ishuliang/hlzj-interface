package com.hjk.init.hems.hemsinterface.service.shijitan.kangping;



import cn.hutool.core.util.StrUtil;

import java.util.Objects;

/**
 * 卫宁 diseaseInfo 条目标识：乙肝、危急值。
 */
public final class KpWeiningDiseaseInfoFlagUtil {

    private KpWeiningDiseaseInfoFlagUtil() {
    }

    public static boolean hepatitisb(String conclusionName) {
        return StrUtil.contains(conclusionName, "乙肝");
    }

    /**
     * 结论表 isDangerValue=1 视为危急值。
     */
    public static boolean dangerValue(Integer isDangerValue) {
        return Objects.equals(isDangerValue, 1);
    }
}
