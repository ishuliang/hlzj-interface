package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Date;

/**
 * AI 提示词模板：可修改、可版本化。
 *
 * <p>同一 {@code PromptKey} 下只有一条 {@code IsActive=1}，服务端缓存 5 分钟，
 * 支持通过接口立即刷新，改库即可调整提示词，无需重启。</p>
 */
@Data
@Table(name = "DictInterfaceAiPrompt")
public class DictInterfaceAiPrompt {

    @Id
    @Column(name = "ID", insertable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 如 donghua-fee-split */
    @Column(name = "PromptKey")
    private String promptKey;

    /** 如 v1 / v2 */
    @Column(name = "Version")
    private String version;

    @Column(name = "SystemPrompt")
    private String systemPrompt;

    /** user 模板，占位符 {departName} {rawFeeName} {detailsJson} {detailCount} */
    @Column(name = "UserTemplate")
    private String userTemplate;

    /** 1=当前启用 */
    @Column(name = "IsActive")
    private Integer isActive;

    @Column(name = "Note")
    private String note;

    @Column(name = "CreateTime")
    private Date createTime;
}
