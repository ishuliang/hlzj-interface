package com.hjk.init.hems.hemsinterface.domain.bo.tianfangda;

import lombok.Data;

import java.io.Serializable;

/**
 * 体软（天方达）结论字典更新请求参数
 * <p>
 * 使用场景：体软侧对结论词条「改名 / 改建议」后，实时推送到主检，更新 DictConclusion。
 * 结论编码取自视图 futian_user.V_HL_AI_ZDJY 的【结论编码】，落库对应 DictConclusion.thirdIdConclusion。
 *
 * @author zlp
 * @since 2026/11/16
 */
@Data
public class ConclusionUpdateParam implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 三方结论编码（可选），对应 DictConclusion.thirdIdConclusion；
     * 不传时按旧结论名/新结论名匹配
     */
    private String conclusionCode;

    /**
     * 新结论名（必填），对应 DictConclusion.ConclusionName
     */
    private String conclusionName;

    /**
     * 改名前的结论名（可选）：不传编码时用它定位待改名词条
     */
    private String oldConclusionName;

    /**
     * 结论建议（可选）：为空表示不更新
     */
    private String suggest;

    /**
     * 结论解释（可选）：为空表示不更新
     */
    private String conclusionExplain;

    /**
     * 体软侧更新时间（可选，yyyy-MM-dd HH:mm:ss）：仅记录，为空取服务端当前时间
     */
    private String operatetime;

    /**
     * 编码/旧名/新名都匹配不到时是否新增词条，默认 false（不新增，避免脏词条与重复）
     */
    private Boolean allowInsert;
}
