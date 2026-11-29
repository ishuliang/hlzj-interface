package com.hjk.init.hems.hemsinterface.service.donghua.ai;

import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.config.HospitalAiSplitProperties;
import com.hjk.init.hems.hemsinterface.domain.tr.DictInterfaceAiPrompt;
import com.hjk.init.hems.hemsinterface.mapper.tr.DictInterfaceAiPromptMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 提示词模板服务：从 {@code DictInterfaceAiPrompt} 读取当前启用的模板，本地缓存 5 分钟。
 *
 * <p>提示词可改：直接 UPDATE 表内容，或插入新版本后把 {@code IsActive=1} 切过去；
 * 调 {@link #reload()} 可立即生效，无需重启。</p>
 */
@Slf4j
@Service
public class AiPromptService {

    /** 本地缓存有效期（毫秒） */
    private static final long CACHE_TTL_MS = 5 * 60 * 1000L;

    @Resource
    private DictInterfaceAiPromptMapper dictInterfaceAiPromptMapper;

    @Resource
    private HospitalAiSplitProperties properties;

    private volatile Prompt cached;
    private volatile long cachedAt;

    @Data
    public static class Prompt {
        private String version;
        private String systemPrompt;
        private String userTemplate;
    }

    /**
     * 取当前启用的提示词；表为空或查询异常时回退到内置默认模板（保证导入不受影响）。
     */
    public Prompt getActivePrompt() {
        Prompt p = cached;
        if (p != null && System.currentTimeMillis() - cachedAt < CACHE_TTL_MS) {
            return p;
        }
        synchronized (this) {
            if (cached != null && System.currentTimeMillis() - cachedAt < CACHE_TTL_MS) {
                return cached;
            }
            Prompt loaded = loadFromDb();
            cached = loaded;
            cachedAt = System.currentTimeMillis();
            return loaded;
        }
    }

    /** 立即刷新缓存（管理接口调用） */
    public void reload() {
        synchronized (this) {
            cached = null;
            cachedAt = 0L;
        }
        getActivePrompt();
    }

    private Prompt loadFromDb() {
        try {
            Example example = new Example(DictInterfaceAiPrompt.class);
            example.createCriteria()
                    .andEqualTo("promptKey", properties.getPromptKey())
                    .andEqualTo("isActive", 1);
            example.setOrderByClause("ID DESC");
            List<DictInterfaceAiPrompt> list = dictInterfaceAiPromptMapper.selectByExample(example);
            if (list != null && !list.isEmpty()) {
                DictInterfaceAiPrompt row = list.get(0);
                Prompt p = new Prompt();
                p.setVersion(row.getVersion());
                p.setSystemPrompt(row.getSystemPrompt());
                p.setUserTemplate(row.getUserTemplate());
                log.info("加载AI提示词模板：key={}, version={}", properties.getPromptKey(), row.getVersion());
                return p;
            }
            log.warn("DictInterfaceAiPrompt 未找到启用模板，使用内置默认模板：key={}", properties.getPromptKey());
        } catch (Exception e) {
            log.warn("读取 DictInterfaceAiPrompt 失败，使用内置默认模板：{}", e.getMessage());
        }
        return defaultPrompt();
    }

    /** 渲染 user 模板；占位符 {departName} {rawFeeName} {detailsJson} {detailCount} */
    public String render(String template, Map<String, String> vars) {
        String t = StrUtil.isBlank(template) ? defaultPrompt().getUserTemplate() : template;
        for (Map.Entry<String, String> e : vars.entrySet()) {
            t = t.replace("{" + e.getKey() + "}", e.getValue() == null ? "" : e.getValue());
        }
        return t;
    }

    /** 内置默认模板（与 docs/sql/DictAiSplit_tables.sql 中的 v1 一致） */
    public static Prompt defaultPrompt() {
        Prompt p = new Prompt();
        p.setVersion("builtin-v1");
        p.setSystemPrompt(DEFAULT_SYSTEM);
        p.setUserTemplate(DEFAULT_USER);
        return p;
    }

    public static final String DEFAULT_SYSTEM =
            "你是体检收费项目整理助手。任务：把「组合收费项」拆成若干原子收费项目，并把每个检查项明细分配到原子项目。只输出 JSON。\n\n"
                    + "规则：\n"
                    + "1) 只能使用用户给出的明细，不得新增、改名；\n"
                    + "2) 原子项目名**必须且只能**从用户给出的「分组」清单中选取，不得改名、不得合并、不得新增；"
                    + "每个分组都必须单独输出为一个 feeItem，且至少分配 1 个明细；\n"
                    + "3) 必须保证每个明细至少出现一次，不得遗漏；\n"
                    + "4) 同一检查项医学上确实同时属于多个原子项目时，允许重复出现在多个 feeItems 下（合管项目：血糖同属「血糖」与「肾功」；血压同属「内科」与「一般检查」），原则是宁可多归属、不可遗漏；\n"
                    + "5) **不允许 unassigned**：每个明细都必须归入某个原子项目；确实拿不准的，归入最接近的一段，"
                    + "保证 unassigned 为空数组；\n"
                    + "6) 不要输出解释、不要 markdown 代码块。\n\n"
                    + "输出格式：\n"
                    + "{\"feeItems\":[{\"name\":\"原子项目名\",\"items\":[\"明细1\",\"明细2\"]}],\"unassigned\":[]}";

    public static final String DEFAULT_USER =
            "科室：{departName}\n组合名：{rawFeeName}\n明细（共 {detailCount} 项）：{detailsJson}";
}
