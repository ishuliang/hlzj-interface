package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 结论字典更新结果
 *
 * @author zlp
 * @since 2026/11/16
 */
@Data
public class ConclusionUpdateResultDTO {

    /**
     * 已更新
     */
    public static final String ACTION_UPDATED = "UPDATED";

    /**
     * 命中但字段无变化，未写库
     */
    public static final String ACTION_SKIPPED = "SKIPPED";

    /**
     * 未找到可更新的词条
     */
    public static final String ACTION_NOT_FOUND = "NOT_FOUND";

    /**
     * 按 allowInsert=true 新增
     */
    public static final String ACTION_INSERTED = "INSERTED";

    /**
     * 处理异常
     */
    public static final String ACTION_FAILED = "FAILED";

    /**
     * 匹配方式：结论编码 / 旧结论名 / 新结论名
     */
    public static final String MATCH_BY_CODE = "CODE";
    public static final String MATCH_BY_OLD_NAME = "OLD_NAME";
    public static final String MATCH_BY_NEW_NAME = "NEW_NAME";

    /**
     * 三方结论编码
     */
    private String conclusionCode;

    /**
     * UPDATED / SKIPPED / NOT_FOUND / INSERTED / FAILED
     */
    private String action;

    /**
     * CODE / OLD_NAME / NEW_NAME
     */
    private String matchedBy;

    /**
     * 主键 ID_Conclusion（新增时为新插入的 ID）
     */
    private Integer idConclusion;

    /**
     * 实际更新行数（同编码多条历史脏数据时会 >1）
     */
    private Integer updateCount;

    /**
     * 更新前的结论名
     */
    private String oldConclusionName;

    /**
     * 更新前的建议
     */
    private String oldSuggest;

    /**
     * 实际变更的字段
     */
    private List<String> changedFields = new ArrayList<>();

    /**
     * 说明信息
     */
    private String message;
}
