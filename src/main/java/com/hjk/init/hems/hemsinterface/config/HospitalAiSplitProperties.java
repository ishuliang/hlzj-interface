package com.hjk.init.hems.hemsinterface.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 东华收费项 AI 拆分配置（前缀 {@code hospital.ai.split}）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "hospital.ai.split")
public class HospitalAiSplitProperties {

    /** 总开关：false 时全部走规则兜底（英文逗号拆分），不调用模型 */
    private boolean enabled = true;

    /** OpenAI 兼容接口地址 */
    private String url = "http://172.30.6.1:30385/v1/chat/completions";

    /** 模型名 */
    private String model = "qwen3.5-27b";

    /** 可选鉴权：Bearer token */
    private String apiKey;

    /** 提示词 key（DictInterfaceAiPrompt.PromptKey） */
    private String promptKey = "donghua-fee-split";

    private double temperature = 0.0;

    /** 是否使用流式请求（默认 false，便于一次性解析） */
    private boolean stream = false;

    /** 一次请求处理几个组合 */
    private int batchSize = 5;

    private int connectTimeoutMs = 1000;

    private int readTimeoutMs = 30000;

    private int totalTimeoutMs = 90000;

    private int retryTimes = 0;

    private long retryBackoffMs = 1000;

    /** 连续失败多少次触发熔断 */
    private int circuitBreakThreshold = 3;

    /** 熔断持续秒数 */
    private int circuitBreakSeconds = 60;

    /** 明细数超过该值时（单组合）分批调用 */
    private int maxDetailCount = 60;

    /**
     * 输出 token 上限。
     * <p>qwen3.5 是「推理模型」：正式答案之前会先输出大量 reasoning，
     * 若上限太小，completion 全被思考吃掉（finish_reason=length，content=null）。</p>
     */
    private int maxTokens = 4096;

    /** 是否请求服务端关闭思考（thinking）。关闭后延迟可从 40s+ 降到几秒 */
    private boolean disableThinking = true;

    /**
     * 是否额外发送顶层 {@code enable_thinking=false}。
     *
     * <p>实测本服务只认 {@code chat_template_kwargs.enable_thinking}，顶层参数被忽略（既无害也无用）；
     * 保留是为了兼容"只认顶层参数"的其它推理服务。若某服务对未知顶层字段报 400，把它关掉即可。</p>
     */
    private boolean sendTopLevelEnableThinking = true;

    /** 同时打模型的最大并发（模型单实例吞吐有限，并发过大会排队更慢） */
    private int maxConcurrent = 2;

    /** 多归属率超过该值视为过度归属，降级为规则结果 */
    private double maxMultiAssignRate = 0.8;

    /** 本地缓存 TTL（秒） */
    private long localCacheTtlSeconds = 3600;

    /** Redis 缓存 TTL（秒），默认 30 天 */
    private long redisCacheTtlSeconds = 2592000L;

    /** 是否启用预热任务 */
    private boolean warmupEnabled = true;

    /** 升级任务每轮最多处理多少个组合（按 ID 游标分页，只读映射表） */
    private int warmupBatchSize = 50;

    /** 是否启用「rule → ai」升级（把历史上因模型不可用降级的组合重新用 AI 计算） */
    private boolean upgradeRuleEnabled = true;

    /** 预热任务 cron */
    private String warmupCron = "0 0/10 * * * ?";
}
