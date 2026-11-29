package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

/**
 * 天方达结论字典视图 DTO
 * 对应视图：futian_user.V_HL_AI_ZDJY
 * <p>
 * 视图列名为中文：结论编码 / 更新时间 / 结论名称 / TJLX / 科室名称 / 结论建议 / 结论解释。
 * 其中 TJLX、科室名称仅用于日志排查，不落库。
 *
 * @author zlp
 * @since 2026/10/10
 */
@Data
public class TianfangdaConclusionViewDTO {

    /**
     * 结论编码（体软结论唯一标识，落库到 DictConclusion.thirdIdConclusion）
     */
    private String conclusionCode;

    /**
     * 更新时间（yyyy-MM-dd HH:mm:ss.SSS），同步时按该字段取变更窗口
     */
    private String updateTime;

    /**
     * 结论名称（落库匹配键：DictConclusion.ConclusionName）
     */
    private String conclusionName;

    /**
     * TJLX（不落库，仅日志）
     */
    private String tjlx;

    /**
     * 科室名称（不落库，仅日志）
     */
    private String deptName;

    /**
     * 结论建议
     */
    private String conclusionSuggest;

    /**
     * 结论解释
     */
    private String conclusionExplain;
}
