package com.hjk.init.hems.hemsinterface.service.donghua.ai;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.hjk.init.hems.hemsinterface.config.HospitalAiSplitProperties;
import com.hjk.init.hems.hemsinterface.domain.tr.SysInterfaceLog;
import com.hjk.init.hems.hemsinterface.service.SysInterfaceLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 收费项拆分模型客户端（OpenAI 兼容 /v1/chat/completions）。
 *
 * <p>职责：发请求、解析 content、失败重试、熔断、审计（写 sys_interface_log）。
 * 不含业务校验与缓存。</p>
 */
@Slf4j
@Component
public class AiFeeSplitClient {

    /** 审计用标识，便于在 sys_interface_log 中检索 */
    public static final String LOG_DESC = "donghua-ai-fee-split";

    @Resource
    private HospitalAiSplitProperties properties;

    @Resource
    private SysInterfaceLogService sysInterfaceLogService;

    /** 并发闸门：同时打模型的请求数（懒初始化，取配置值） */
    private volatile java.util.concurrent.Semaphore gate;

    /** 连续失败次数 */
    private final AtomicInteger failCount = new AtomicInteger(0);
    /** 熔断截止时间戳 */
    private volatile long circuitOpenUntil = 0L;

    /** 当前是否处于熔断期 */
    public boolean isCircuitOpen() {
        return System.currentTimeMillis() < circuitOpenUntil;
    }

    /**
     * 调用模型并返回 content 文本。
     *
     * @return content；全部重试失败返回 null（调用方走规则兜底）
     */
    public String chat(String systemPrompt, String userContent) {
        return chat(systemPrompt, userContent, null);
    }

    /**
     * 调用模型（带体检号，用于 sys_interface_log 归集）。
     *
     * @param patientCode 体检号；为空时日志里 patient_code 为空
     */
    public String chat(String systemPrompt, String userContent, String patientCode) {
        if (isCircuitOpen()) {
            log.warn("AI拆分客户端处于熔断期，跳过模型调用");
            return null;
        }
        java.util.concurrent.Semaphore semaphore = gate();
        boolean acquired = false;
        try {
            acquired = semaphore.tryAcquire(properties.getTotalTimeoutMs(), java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (!acquired) {
            log.warn("AI拆分并发已满（max={}），跳过本次调用走规则兜底", properties.getMaxConcurrent());
            return null;
        }
        try {
            return chatInternal(systemPrompt, userContent, patientCode);
        } finally {
            semaphore.release();
        }
    }

    private java.util.concurrent.Semaphore gate() {
        if (gate == null) {
            synchronized (this) {
                if (gate == null) {
                    gate = new java.util.concurrent.Semaphore(Math.max(1, properties.getMaxConcurrent()), true);
                }
            }
        }
        return gate;
    }

    private String chatInternal(String systemPrompt, String userContent, String patientCode) {
        String body = buildBody(systemPrompt, userContent);
        int maxAttempts = Math.max(1, properties.getRetryTimes() + 1);
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            long start = System.currentTimeMillis();
            try {
                String content = doHttp(body, attempt, patientCode);
                if (StrUtil.isNotBlank(content)) {
                    failCount.set(0);
                    return content;
                }
            } catch (Exception e) {
                long cost = System.currentTimeMillis() - start;
                log.warn("AI拆分调用失败（第{}/{}次，耗时{}ms，url={}，model={}，请求体{}字符）：{}",
                        attempt, maxAttempts, cost,
                        properties.getUrl(), properties.getModel(), body.length(), e.getMessage());
                if (isTimeout(e)) {
                    // 超时说明模型侧异常（思考没关掉/服务排队），继续重试只会把导入线程拖更久：
                    // 立即熔断，本批后续组合直接走规则兜底
                    openCircuit("调用超时(" + cost + "ms)");
                    return null;
                }
            }
            if (attempt < maxAttempts) {
                sleep(properties.getRetryBackoffMs() * attempt);
            }
        }
        onFail();
        return null;
    }

    private String buildBody(String systemPrompt, String userContent) {
        JSONObject payload = new JSONObject();
        payload.put("model", properties.getModel());
        JSONArray messages = new JSONArray();
        JSONObject sys = new JSONObject();
        sys.put("role", "system");
        sys.put("content", systemPrompt);
        messages.add(sys);
        JSONObject user = new JSONObject();
        user.put("role", "user");
        user.put("content", userContent);
        messages.add(user);
        payload.put("messages", messages);
        payload.put("temperature", properties.getTemperature());
        payload.put("stream", properties.isStream());
        payload.put("max_tokens", properties.getMaxTokens());
        if (properties.isDisableThinking()) {
            // Qwen3 系在 vLLM/SGLang 下常用开关；服务端不认会被忽略，不影响主流程
            JSONObject templateKwargs = new JSONObject();
            templateKwargs.put("enable_thinking", false);
            payload.put("chat_template_kwargs", templateKwargs);
            if (properties.isSendTopLevelEnableThinking()) {
                // 兼容性冗余：本服务实测忽略该字段，但某些推理服务只认顶层参数
                payload.put("enable_thinking", false);
            }
        }
        return payload.toJSONString();
    }

    private String doHttp(String body, int attempt, String patientCode) {
        String url = properties.getUrl();
        // 显式传 patientCode：导入在异步线程里执行，ThreadLocal 里的体检号不会自动带过来
        SysInterfaceLog syslog = sysInterfaceLogService.insertLog(patientCode, url, LOG_DESC, body, null);
        syslog.setSendCount(attempt);
        HttpResponse response = null;
        String respBody = null;
        long start = System.currentTimeMillis();
        try {
            HttpRequest request = HttpRequest.post(url)
                    .header("Content-Type", "application/json")
                    .body(body)
                    .setConnectionTimeout(properties.getConnectTimeoutMs())
                    .setReadTimeout(properties.getReadTimeoutMs());
            if (StrUtil.isNotBlank(properties.getApiKey())) {
                request.header("Authorization", "Bearer " + properties.getApiKey());
            }
            response = request.execute();
            respBody = response.body();
            long cost = System.currentTimeMillis() - start;
            if (response.getStatus() != 200) {
                throw new IllegalStateException("HTTP " + response.getStatus()
                        + "，耗时" + cost + "ms，响应：" + StrUtil.maxLength(respBody, 500));
            }
            syslog.setReturnMsg(respBody);
            syslog.setIsState(1);
            log.info("AI拆分调用成功：耗时{}ms，响应{}字符，read-timeout={}ms",
                    cost, StrUtil.length(respBody), properties.getReadTimeoutMs());
            return extractContent(respBody);
        } catch (Exception e) {
            syslog.setErrorType(2);
            syslog.setIsState(3);
            String err = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            if (StrUtil.isNotBlank(respBody)) {
                // 异常时把响应体片段一并落库，便于排障
                syslog.setReturnMsg(StrUtil.maxLength(respBody, 4000));
                err = err + " | 响应片段：" + StrUtil.maxLength(respBody, 300);
            }
            if (err.contains("timed out") || err.contains("Timeout")) {
                err = err + " | 提示：模型响应超过 read-timeout-ms="
                        + properties.getReadTimeoutMs()
                        + "，可调大该值或改 stream=true、减小明细数/批量";
            }
            syslog.setErrorMsg(StrUtil.maxLength(err, 1000));
            throw e;
        } finally {
            syslog.setEndTime(new Date());
            try {
                sysInterfaceLogService.updateLog(syslog);
            } catch (Exception ignore) {
                // 审计失败不影响主流程
            }
            if (response != null) {
                response.close();
            }
        }
    }

    /** 兼容：一次性 JSON / SSE 流 / ```json 包裹；content 为空时从 reasoning 里找 JSON */
    static String extractContent(String respBody) {
        if (StrUtil.isBlank(respBody)) {
            return null;
        }
        String trimmed = respBody.trim();
        if (trimmed.startsWith("{")) {
            try {
                JSONObject obj = JSON.parseObject(trimmed);
                JSONArray choices = obj.getJSONArray("choices");
                if (choices != null && !choices.isEmpty()) {
                    JSONObject choice = choices.getJSONObject(0);
                    JSONObject message = choice.getJSONObject("message");
                    if (message != null) {
                        String content = message.getString("content");
                        if (StrUtil.isNotBlank(content)) {
                            return content;
                        }
                        // 推理模型：content 为空说明 token 全被 reasoning 吃掉，
                        // 尽力从 reasoning 里抽最后一个 JSON（配合提示词可救回答案）
                        String reasoning = StrUtil.blankToDefault(message.getString("reasoning"),
                                message.getString("reasoning_content"));
                        log.warn("模型返回 content 为空（finish_reason={}，reasoning {} 字符），尝试从 reasoning 提取 JSON",
                                choice.getString("finish_reason"), StrUtil.length(reasoning));
                        String rescued = extractJsonFromText(reasoning);
                        if (rescued != null) {
                            return "```json\n" + rescued + "\n```";
                        }
                        return null;
                    }
                }
                return trimmed;
            } catch (Exception e) {
                return trimmed;
            }
        }
        // SSE：按行拼 delta.content；同时收集 reasoning 以便兜底
        StringBuilder sb = new StringBuilder();
        StringBuilder reasoningBuf = new StringBuilder();
        for (String line : trimmed.split("\n")) {
            String l = line.trim();
            if (!l.startsWith("data:")) {
                continue;
            }
            String data = l.substring(5).trim();
            if ("[DONE]".equals(data)) {
                continue;
            }
            try {
                JSONObject o = JSON.parseObject(data);
                JSONArray choices = o.getJSONArray("choices");
                if (choices == null || choices.isEmpty()) {
                    continue;
                }
                JSONObject delta = choices.getJSONObject(0).getJSONObject("delta");
                if (delta != null) {
                    String c = delta.getString("content");
                    if (c != null) {
                        sb.append(c);
                    }
                    // 流式下推理内容在 reasoning / reasoning_content
                    String r = delta.getString("reasoning");
                    if (r == null) {
                        r = delta.getString("reasoning_content");
                    }
                    if (r != null && sb.indexOf("\"feeItems\"") < 0) {
                        reasoningBuf.append(r);
                    }
                }
            } catch (Exception ignore) {
                // 跳过无法解析的行
            }
        }
        if (sb.length() > 0) {
            return sb.toString();
        }
        String rescued = extractJsonFromText(reasoningBuf.toString());
        return rescued == null ? null : ("```json\n" + rescued + "\n```");
    }

    /**
     * 从任意文本里抽最后一个包含 feeItems 的 JSON 对象（思考被截断时的兜底）。
     */
    static String extractJsonFromText(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        int lastBrace = text.lastIndexOf('}');
        if (lastBrace < 0) {
            return null;
        }
        // 从后往前尝试每个 '{'：只有整段能解析成 JSON 且含 feeItems 才算命中
        for (int start = text.lastIndexOf('{'); start >= 0; start = text.lastIndexOf('{', start - 1)) {
            String candidate = text.substring(start, lastBrace + 1);
            if (!candidate.contains("feeItems")) {
                continue;
            }
            try {
                com.alibaba.fastjson.JSON.parseObject(candidate);
                return candidate;
            } catch (Exception ignore) {
                // 继续向前找
            }
        }
        return null;
    }

    private boolean isTimeout(Throwable e) {
        Throwable t = e;
        while (t != null) {
            String m = t.getMessage();
            if (m != null && (m.toLowerCase().contains("timed out") || m.toLowerCase().contains("timeout"))) {
                return true;
            }
            t = t.getCause();
        }
        return false;
    }

    private void openCircuit(String reason) {
        circuitOpenUntil = System.currentTimeMillis() + properties.getCircuitBreakSeconds() * 1000L;
        failCount.set(0);
        log.error("AI拆分触发熔断（{}），{} 秒内后续组合直接走规则兜底", reason, properties.getCircuitBreakSeconds());
    }

    private void onFail() {
        int f = failCount.incrementAndGet();
        if (f >= properties.getCircuitBreakThreshold()) {
            openCircuit("连续失败" + f + "次");
        }
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
