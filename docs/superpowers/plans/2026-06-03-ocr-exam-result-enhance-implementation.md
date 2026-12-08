# OCR体检结果增强 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在现有体检结果导入流程中加入可开关、可追溯、失败不阻塞的 OCR 图片结果增强能力。

**Architecture:** 在 `PatientExamResultDataEntry` 组装 BO 后、导入前调用通用 OCR 增强服务。OCR 服务负责规则候选、图片适配、多模态模型调用、结果合并和追溯记录，最终仍复用现有 `importPatientResult` 落库。

**Tech Stack:** Java 8、Spring Boot 2.1、tk.mybatis Mapper、Fastjson、Apache HttpClient、JUnit4/JUnit5、Mockito、Maven。

---

## 文件结构

- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrExtractionRule.java`
  OCR 提取规则 BO。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrTaskContext.java`
  单张图片 OCR 的上下文。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrModelResult.java`
  模型结构化返回 BO。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrExamItemResult.java`
  模型返回的单个检查项结果。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrSummaryMerge.java`
  模型返回的小结合并动作。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrApplyStatus.java`
  OCR 记录状态枚举。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrModelRequest.java`
  模型客户端请求对象。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrImagePayload.java`
  图片适配结果。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/domain/tr/OcrExamResultRecord.java`
  OCR 追溯记录实体。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/mapper/tr/OcrExamResultRecordMapper.java`
  OCR 记录 Mapper。
- 新增 `src/main/resources/mapper/tr/OcrExamResultRecordMapper.xml`
  OCR 记录扩展 SQL，首版仅保留 namespace。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExtractionRuleService.java`
  规则加载和候选匹配服务。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrPromptBuilder.java`
  多模态提示词构建器。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/MultimodalModelClient.java`
  模型 HTTP 客户端接口。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/impl/MultimodalModelClientImpl.java`
  模型 HTTP 客户端实现。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrImagePayloadService.java`
  HTTP 图片下载和 base64/url 适配。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrResultMerger.java`
  模型结果合并器。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultRecordService.java`
  OCR 记录写入服务。
- 新增 `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultEnhanceService.java`
  OCR 增强编排服务。
- 新增 `src/main/resources/ocr/renji-ocr-rules.json`
  从 Excel 转换出的仁济 OCR 规则。
- 修改 `src/main/resources/application-dev.yml`
  增加测试环境 `hems.ocr.*` 配置，密钥使用环境变量默认空值。
- 修改 `src/main/resources/application-prod.yml`
  增加生产配置模板，生产部署时由各医院改写。
- 修改 `src/main/java/com/hjk/init/hems/hemsinterface/service/common/PatientExamResultDataEntry.java`
  注入并调用 OCR 增强服务。
- 新增 `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/*Test.java`
  覆盖规则、合并器、提示词、模型客户端、图片适配、编排服务。

---

### Task 1: OCR BO 与状态枚举

**Files:**
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrExtractionRule.java`
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrTaskContext.java`
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrExamItemResult.java`
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrSummaryMerge.java`
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrModelResult.java`
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrApplyStatus.java`
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrModelRequest.java`
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrImagePayload.java`

- [ ] **Step 1: 写最小编译测试**

Create `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrBoCompileTest.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.ocr.*;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class OcrBoCompileTest {

    @Test
    public void ocrBoShouldHoldModelResult() {
        OcrExamItemResult item = new OcrExamItemResult();
        item.setExamItemName("T值");
        item.setResultValue("-1.7");
        item.setConfidence(0.9D);

        OcrSummaryMerge summary = new OcrSummaryMerge();
        summary.setAction("REPLACE");
        summary.setMergedSummary("骨量减少，请注意预防。");

        OcrModelResult result = new OcrModelResult();
        result.setMatched(true);
        result.setConfidence(0.92D);
        result.setExamItems(Collections.singletonList(item));
        result.setSummaryMerge(summary);

        assertTrue(result.getMatched());
        assertEquals("T值", result.getExamItems().get(0).getExamItemName());
        assertEquals("REPLACE", result.getSummaryMerge().getAction());
        assertEquals(OcrApplyStatus.APPLIED.name(), "APPLIED");
    }
}
```

- [ ] **Step 2: 运行测试确认红灯**

Run:

```bash
mvn test -Dtest=OcrBoCompileTest -Dspring.profiles.active=dev
```

Expected: FAIL，原因是 OCR BO 类不存在。

- [ ] **Step 3: 创建 BO 和枚举**

Create `OcrExtractionRule.java`:

```java
package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import lombok.Data;

@Data
public class OcrExtractionRule {
    private String imageName;
    private String examItemName;
    private String category;
    private String expectedResult;
    private String unit;
    private String referenceRange;
}
```

Create `OcrTaskContext.java`:

```java
package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import lombok.Data;

import java.util.List;

@Data
public class OcrTaskContext {
    private String patientCode;
    private DeptInfoRequest deptInfo;
    private FeeItemInfoRequest feeItemInfo;
    private ExamItemCheckUrl image;
    private List<OcrExtractionRule> candidateRules;
}
```

Create `OcrExamItemResult.java`:

```java
package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import lombok.Data;

@Data
public class OcrExamItemResult {
    private String examItemName;
    private String resultValue;
    private String unit;
    private String referenceRange;
    private String diagnosisText;
    private Double confidence;
}
```

Create `OcrSummaryMerge.java`:

```java
package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import lombok.Data;

@Data
public class OcrSummaryMerge {
    private String action;
    private String appendText;
    private String mergedSummary;
    private String reason;
}
```

Create `OcrModelResult.java`:

```java
package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import lombok.Data;

import java.util.List;

@Data
public class OcrModelResult {
    private Boolean matched;
    private Double confidence;
    private List<OcrExtractionRule> matchedRules;
    private List<OcrExamItemResult> examItems;
    private OcrSummaryMerge summaryMerge;
    private List<String> warnings;
}
```

Create `OcrApplyStatus.java`:

```java
package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

public enum OcrApplyStatus {
    SKIPPED_NO_RULE,
    SKIPPED_IMAGE_FAILED,
    SKIPPED_MODEL_FAILED,
    SKIPPED_PARSE_FAILED,
    SKIPPED_LOW_CONFIDENCE,
    NO_CHANGE,
    APPLIED
}
```

Create `OcrModelRequest.java`:

```java
package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import lombok.Data;

@Data
public class OcrModelRequest {
    private String prompt;
    private String imageUrl;
    private String modelName;
    private Integer maxTokens;
}
```

Create `OcrImagePayload.java`:

```java
package com.hjk.init.hems.hemsinterface.domain.bo.ocr;

import lombok.Data;

@Data
public class OcrImagePayload {
    private String imageUrl;
    private String mimeType;
    private long bytes;
}
```

- [ ] **Step 4: 运行测试确认绿灯**

Run:

```bash
mvn test -Dtest=OcrBoCompileTest -Dspring.profiles.active=dev
```

Expected: PASS。

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrBoCompileTest.java
git commit -m "feat(ocr): add extraction domain objects"
```

---

### Task 2: 规则文件与候选匹配服务

**Files:**
- Create: `src/main/resources/ocr/renji-ocr-rules.json`
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExtractionRuleService.java`
- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExtractionRuleServiceTest.java`

- [ ] **Step 1: 写红灯测试**

Create `OcrExtractionRuleServiceTest.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRule;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OcrExtractionRuleServiceTest {

    private final OcrExtractionRuleService service = new OcrExtractionRuleService();

    @Test
    public void shouldLoadRulesByVersion() {
        List<OcrExtractionRule> rules = service.loadRules("renji-20260603");
        assertFalse(rules.isEmpty());
        assertTrue(rules.stream().anyMatch(rule -> "T值".equals(rule.getExamItemName())));
    }

    @Test
    public void shouldFindCandidatesWithLooseMatching() {
        List<OcrExtractionRule> candidates = service.findCandidates(
                "骨密度检测",
                "骨密度检测",
                "T 值",
                "http://example.com/bone-density.jpg",
                "renji-20260603");

        assertFalse(candidates.isEmpty());
        assertEquals("T值", candidates.get(0).getExamItemName());
    }

    @Test
    public void shouldReturnEmptyCandidatesForUnrelatedContext() {
        List<OcrExtractionRule> candidates = service.findCandidates(
                "内科",
                "内科检查",
                "心率",
                "http://example.com/heart.jpg",
                "renji-20260603");

        assertTrue(candidates.isEmpty());
    }
}
```

- [ ] **Step 2: 运行测试确认红灯**

Run:

```bash
mvn test -Dtest=OcrExtractionRuleServiceTest -Dspring.profiles.active=dev
```

Expected: FAIL，原因是服务和规则文件不存在。

- [ ] **Step 3: 添加规则文件**

Create `src/main/resources/ocr/renji-ocr-rules.json`:

```json
[
  {
    "imageName": "肝脏瞬时弹性硬度值及脂肪变检测",
    "examItemName": "CAP值",
    "category": "检查结果",
    "expectedResult": "247",
    "unit": "dB/m",
    "referenceRange": ""
  },
  {
    "imageName": "肝脏瞬时弹性硬度值及脂肪变检测",
    "examItemName": "E值",
    "category": "检查结果",
    "expectedResult": "5",
    "unit": "kPa",
    "referenceRange": ""
  },
  {
    "imageName": "骨密度检测",
    "examItemName": "T值",
    "category": "检查结论/检查结果",
    "expectedResult": "-1.7",
    "unit": "",
    "referenceRange": ""
  },
  {
    "imageName": "电子内镜检查",
    "examItemName": "电子结肠镜检查",
    "category": "诊断",
    "expectedResult": "结肠、直肠未见异常",
    "unit": "",
    "referenceRange": ""
  },
  {
    "imageName": "免疫荧光染色诊断",
    "examItemName": "白细胞",
    "category": "检查结果",
    "expectedResult": "++",
    "unit": "",
    "referenceRange": "+一++"
  },
  {
    "imageName": "免疫荧光染色诊断",
    "examItemName": "上皮细胞",
    "category": "检查结果",
    "expectedResult": "+",
    "unit": "",
    "referenceRange": "++一++++"
  }
]
```

- [ ] **Step 4: 实现规则服务**

Create `OcrExtractionRuleService.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRule;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class OcrExtractionRuleService {

    public List<OcrExtractionRule> loadRules(String ruleVersion) {
        if (StrUtil.isBlank(ruleVersion)) {
            return new ArrayList<>();
        }
        String path = "ocr/" + ruleVersion.split("-202")[0] + "-ocr-rules.json";
        try (InputStream inputStream = new ClassPathResource(path).getInputStream()) {
            String json = IOUtils.toString(inputStream, StandardCharsets.UTF_8.name());
            return JSON.parseArray(json, OcrExtractionRule.class);
        } catch (Exception e) {
            log.error("加载OCR规则失败，ruleVersion={}", ruleVersion, e);
            return new ArrayList<>();
        }
    }

    public List<OcrExtractionRule> findCandidates(String deptName, String feeItemName, String examItemName,
                                                  String imageUrl, String ruleVersion) {
        return loadRules(ruleVersion).stream()
                .map(rule -> new ScoredRule(rule, score(rule, deptName, feeItemName, examItemName, imageUrl)))
                .filter(scored -> scored.score > 0)
                .sorted(Comparator.comparingInt(ScoredRule::getScore).reversed())
                .map(ScoredRule::getRule)
                .limit(10)
                .collect(Collectors.toList());
    }

    private int score(OcrExtractionRule rule, String deptName, String feeItemName, String examItemName, String imageUrl) {
        int score = 0;
        score += matchScore(rule.getExamItemName(), examItemName, 5);
        score += matchScore(rule.getImageName(), feeItemName, 3);
        score += matchScore(rule.getImageName(), deptName, 2);
        score += matchScore(rule.getImageName(), imageUrl, 1);
        return score;
    }

    private int matchScore(String ruleText, String contextText, int score) {
        String rule = normalize(ruleText);
        String context = normalize(contextText);
        if (StrUtil.isBlank(rule) || StrUtil.isBlank(context)) {
            return 0;
        }
        return context.contains(rule) || rule.contains(context) ? score : 0;
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("[\\s　()（）\\[\\]【】_\\-—]", "").toLowerCase();
    }

    private static class ScoredRule {
        private final OcrExtractionRule rule;
        private final int score;

        private ScoredRule(OcrExtractionRule rule, int score) {
            this.rule = rule;
            this.score = score;
        }

        private OcrExtractionRule getRule() {
            return rule;
        }

        private int getScore() {
            return score;
        }
    }
}
```

- [ ] **Step 5: 运行测试确认绿灯**

Run:

```bash
mvn test -Dtest=OcrExtractionRuleServiceTest -Dspring.profiles.active=dev
```

Expected: PASS。

- [ ] **Step 6: 提交**

```bash
git add src/main/resources/ocr/renji-ocr-rules.json.0702bak src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExtractionRuleService.java src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExtractionRuleServiceTest.java
git commit -m "feat(ocr): add extraction rule matching"
```

---

### Task 3: OCR 结果合并器

**Files:**
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrResultMerger.java`
- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrResultMergerTest.java`

- [ ] **Step 1: 写红灯测试**

Create `OcrResultMergerTest.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExamItemResult;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrSummaryMerge;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class OcrResultMergerTest {

    private final OcrResultMerger merger = new OcrResultMerger();

    @Test
    public void shouldAppendMissingExamItemValue() {
        DeptInfoRequest dept = dept("骨密度未见明显异常");
        FeeItemInfoRequest fee = fee(exam("T值", "-1.7"));
        OcrModelResult result = model(item("T值", "骨量减少，请注意预防。", "", ""));

        merger.merge(dept, fee, result);

        assertEquals("-1.7；骨量减少，请注意预防。", fee.getExamItemInfos().get(0).getExamItemValue());
    }

    @Test
    public void shouldNotDuplicateCoveredExamItemValue() {
        DeptInfoRequest dept = dept("");
        FeeItemInfoRequest fee = fee(exam("T值", "-1.7；骨量减少，请注意预防。"));
        OcrModelResult result = model(item("T值", "骨量减少，请注意预防。", "", ""));

        merger.merge(dept, fee, result);

        assertEquals("-1.7；骨量减少，请注意预防。", fee.getExamItemInfos().get(0).getExamItemValue());
    }

    @Test
    public void shouldUpdateMultipleExamItemsFromOneImage() {
        DeptInfoRequest dept = dept("");
        FeeItemInfoRequest fee = fee(exam("白细胞", ""), exam("上皮细胞", ""));
        OcrModelResult result = model(
                item("白细胞", "++", "", "+一++"),
                item("上皮细胞", "+", "", "++一++++"));

        merger.merge(dept, fee, result);

        assertEquals("++", fee.getExamItemInfos().get(0).getExamItemValue());
        assertEquals("+一++", fee.getExamItemInfos().get(0).getRangeValue());
        assertEquals("+", fee.getExamItemInfos().get(1).getExamItemValue());
        assertEquals("++一++++", fee.getExamItemInfos().get(1).getRangeValue());
    }

    @Test
    public void shouldApplySummaryReplace() {
        DeptInfoRequest dept = dept("未见明显异常");
        FeeItemInfoRequest fee = fee(exam("T值", ""));
        OcrModelResult result = model(item("T值", "-1.7", "", ""));
        OcrSummaryMerge summaryMerge = new OcrSummaryMerge();
        summaryMerge.setAction("REPLACE");
        summaryMerge.setMergedSummary("骨量减少，请注意预防。");
        result.setSummaryMerge(summaryMerge);

        merger.merge(dept, fee, result);

        assertEquals("骨量减少，请注意预防。", dept.getSummary());
    }

    private static DeptInfoRequest dept(String summary) {
        DeptInfoRequest request = new DeptInfoRequest();
        request.setDeptName("骨密度检测");
        request.setSummary(summary);
        return request;
    }

    private static FeeItemInfoRequest fee(ExamItemInfoRequest... items) {
        FeeItemInfoRequest request = new FeeItemInfoRequest();
        request.setFeeItemName("骨密度检测");
        request.setExamItemInfos(Arrays.asList(items));
        return request;
    }

    private static ExamItemInfoRequest exam(String name, String value) {
        ExamItemInfoRequest request = new ExamItemInfoRequest();
        request.setExamItemName(name);
        request.setExamItemValue(value);
        return request;
    }

    private static OcrExamItemResult item(String name, String value, String unit, String range) {
        OcrExamItemResult result = new OcrExamItemResult();
        result.setExamItemName(name);
        result.setResultValue(value);
        result.setUnit(unit);
        result.setReferenceRange(range);
        result.setConfidence(0.9D);
        return result;
    }

    private static OcrModelResult model(OcrExamItemResult... items) {
        OcrModelResult result = new OcrModelResult();
        result.setMatched(true);
        result.setConfidence(0.9D);
        result.setExamItems(Arrays.asList(items));
        result.setWarnings(Collections.emptyList());
        return result;
    }
}
```

- [ ] **Step 2: 运行测试确认红灯**

Run:

```bash
mvn test -Dtest=OcrResultMergerTest -Dspring.profiles.active=dev
```

Expected: FAIL，原因是 `OcrResultMerger` 不存在。

- [ ] **Step 3: 实现合并器**

Create `OcrResultMerger.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExamItemResult;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrSummaryMerge;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OcrResultMerger {

    private static final double MIN_CONFIDENCE = 0.75D;

    public boolean merge(DeptInfoRequest deptInfo, FeeItemInfoRequest feeItemInfo, OcrModelResult result) {
        if (deptInfo == null || feeItemInfo == null || result == null || !Boolean.TRUE.equals(result.getMatched())) {
            return false;
        }
        if (result.getConfidence() != null && result.getConfidence() < MIN_CONFIDENCE) {
            return false;
        }
        boolean changed = false;
        if (CollUtil.isNotEmpty(result.getExamItems())) {
            for (OcrExamItemResult itemResult : result.getExamItems()) {
                ExamItemInfoRequest target = findExamItem(feeItemInfo.getExamItemInfos(), itemResult.getExamItemName());
                if (target == null) {
                    continue;
                }
                changed |= mergeExamItem(target, itemResult);
            }
        }
        changed |= mergeSummary(deptInfo, result.getSummaryMerge());
        return changed;
    }

    private ExamItemInfoRequest findExamItem(List<ExamItemInfoRequest> examItems, String examItemName) {
        if (CollUtil.isEmpty(examItems) || StrUtil.isBlank(examItemName)) {
            return null;
        }
        String source = normalize(examItemName);
        return examItems.stream()
                .filter(item -> {
                    String target = normalize(item.getExamItemName());
                    return target.equals(source) || target.contains(source) || source.contains(target);
                })
                .findFirst()
                .orElse(null);
    }

    private boolean mergeExamItem(ExamItemInfoRequest target, OcrExamItemResult itemResult) {
        boolean changed = false;
        String appendValue = firstNotBlank(itemResult.getResultValue(), itemResult.getDiagnosisText());
        if (StrUtil.isNotBlank(appendValue) && !containsNormalized(target.getExamItemValue(), appendValue)) {
            target.setExamItemValue(appendText(target.getExamItemValue(), appendValue));
            changed = true;
        }
        if (StrUtil.isBlank(target.getUnit()) && StrUtil.isNotBlank(itemResult.getUnit())) {
            target.setUnit(itemResult.getUnit());
            changed = true;
        }
        if (StrUtil.isBlank(target.getRangeValue()) && StrUtil.isNotBlank(itemResult.getReferenceRange())) {
            target.setRangeValue(itemResult.getReferenceRange());
            changed = true;
        }
        return changed;
    }

    private boolean mergeSummary(DeptInfoRequest deptInfo, OcrSummaryMerge summaryMerge) {
        if (summaryMerge == null || StrUtil.isBlank(summaryMerge.getAction())) {
            return false;
        }
        if ("KEEP".equalsIgnoreCase(summaryMerge.getAction())) {
            return false;
        }
        if ("APPEND".equalsIgnoreCase(summaryMerge.getAction()) && StrUtil.isNotBlank(summaryMerge.getAppendText())
                && !containsNormalized(deptInfo.getSummary(), summaryMerge.getAppendText())) {
            deptInfo.setSummary(appendText(deptInfo.getSummary(), summaryMerge.getAppendText()));
            return true;
        }
        if ("REPLACE".equalsIgnoreCase(summaryMerge.getAction()) && StrUtil.isNotBlank(summaryMerge.getMergedSummary())) {
            deptInfo.setSummary(summaryMerge.getMergedSummary());
            return true;
        }
        return false;
    }

    private String appendText(String original, String append) {
        if (StrUtil.isBlank(original)) {
            return append;
        }
        return original + "；" + append;
    }

    private boolean containsNormalized(String original, String append) {
        return StrUtil.isNotBlank(original) && normalize(original).contains(normalize(append));
    }

    private String firstNotBlank(String first, String second) {
        return StrUtil.isNotBlank(first) ? first : second;
    }

    private String normalize(String value) {
        return value == null ? "" : value.replaceAll("[\\s　；;。,.，、：:()（）\\[\\]【】]", "").toLowerCase();
    }
}
```

- [ ] **Step 4: 运行测试确认绿灯**

Run:

```bash
mvn test -Dtest=OcrResultMergerTest -Dspring.profiles.active=dev
```

Expected: PASS。

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrResultMerger.java src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrResultMergerTest.java
git commit -m "feat(ocr): merge model results into exam BOs"
```

---

### Task 4: 提示词构建器

**Files:**
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrPromptBuilder.java`
- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrPromptBuilderTest.java`

- [ ] **Step 1: 写红灯测试**

Create `OcrPromptBuilderTest.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRule;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrTaskContext;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OcrPromptBuilderTest {

    @Test
    public void promptShouldContainContextAndJsonContractWithoutPrivateFields() {
        OcrPromptBuilder builder = new OcrPromptBuilder();
        String prompt = builder.build(context());

        assertTrue(prompt.contains("骨密度检测"));
        assertTrue(prompt.contains("T值"));
        assertTrue(prompt.contains("summaryMerge"));
        assertTrue(prompt.contains("只返回JSON"));
        assertFalse(prompt.contains("张三"));
        assertFalse(prompt.contains("身份证"));
        assertFalse(prompt.contains("OCR_MODEL_API_KEY"));
    }

    private OcrTaskContext context() {
        DeptInfoRequest dept = new DeptInfoRequest();
        dept.setDeptName("骨密度检测");
        dept.setSummary("未见明显异常");

        FeeItemInfoRequest fee = new FeeItemInfoRequest();
        fee.setFeeItemName("骨密度检测");

        ExamItemCheckUrl image = new ExamItemCheckUrl();
        image.setExamCheckFileUrl("http://example.com/bone.jpg");

        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setImageName("骨密度检测");
        rule.setExamItemName("T值");
        rule.setCategory("检查结论/检查结果");

        OcrTaskContext context = new OcrTaskContext();
        context.setPatientCode("26041600084");
        context.setDeptInfo(dept);
        context.setFeeItemInfo(fee);
        context.setImage(image);
        context.setCandidateRules(Collections.singletonList(rule));
        return context;
    }
}
```

- [ ] **Step 2: 运行测试确认红灯**

Run:

```bash
mvn test -Dtest=OcrPromptBuilderTest -Dspring.profiles.active=dev
```

Expected: FAIL，原因是 `OcrPromptBuilder` 不存在。

- [ ] **Step 3: 实现提示词构建器**

Create `OcrPromptBuilder.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrTaskContext;
import org.springframework.stereotype.Component;

@Component
public class OcrPromptBuilder {

    public String build(OcrTaskContext context) {
        return "你是体检报告图片结构化提取助手。请根据图片内容和候选规则提取数据，只返回JSON，不要返回解释。"
                + "\n患者编号：" + safe(context.getPatientCode())
                + "\n科室名称：" + safe(context.getDeptInfo().getDeptName())
                + "\n当前科室小结：" + safe(context.getDeptInfo().getSummary())
                + "\n收费项名称：" + safe(context.getFeeItemInfo().getFeeItemName())
                + "\n候选规则：" + JSON.toJSONString(context.getCandidateRules())
                + "\n要求：不得编造图片中不存在的值；不确定时matched=false；保留中文医学原文。"
                + "\n科室小结合并动作只能是KEEP、APPEND、REPLACE。"
                + "\n返回JSON结构："
                + "{\"matched\":true,\"confidence\":0.9,\"matchedRules\":[],"
                + "\"examItems\":[{\"examItemName\":\"\",\"resultValue\":\"\",\"unit\":\"\","
                + "\"referenceRange\":\"\",\"diagnosisText\":\"\",\"confidence\":0.9}],"
                + "\"summaryMerge\":{\"action\":\"KEEP\",\"appendText\":\"\",\"mergedSummary\":\"\",\"reason\":\"\"},"
                + "\"warnings\":[]}";
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
```

- [ ] **Step 4: 运行测试确认绿灯**

Run:

```bash
mvn test -Dtest=OcrPromptBuilderTest -Dspring.profiles.active=dev
```

Expected: PASS。

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrPromptBuilder.java src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrPromptBuilderTest.java
git commit -m "feat(ocr): add multimodal prompt builder"
```

---

### Task 5: 图片适配服务

**Files:**
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrImagePayloadService.java`
- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrImagePayloadServiceTest.java`

- [ ] **Step 1: 写红灯测试**

Create `OcrImagePayloadServiceTest.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrImagePayload;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class OcrImagePayloadServiceTest {

    @Test
    public void urlModeShouldReturnOriginalUrl() {
        OcrImagePayloadService service = new OcrImagePayloadService();

        OcrImagePayload payload = service.fromUrl("http://example.com/a.jpg", "url", 1024);

        assertEquals("http://example.com/a.jpg", payload.getImageUrl());
        assertEquals(0L, payload.getBytes());
    }

    @Test
    public void base64ModeShouldRejectBlankUrl() {
        OcrImagePayloadService service = new OcrImagePayloadService();

        OcrImagePayload payload = service.fromUrl("", "base64", 1024);

        assertTrue(payload.getImageUrl() == null || payload.getImageUrl().isEmpty());
    }
}
```

- [ ] **Step 2: 运行测试确认红灯**

Run:

```bash
mvn test -Dtest=OcrImagePayloadServiceTest -Dspring.profiles.active=dev
```

Expected: FAIL，原因是服务不存在。

- [ ] **Step 3: 实现图片适配服务**

Create `OcrImagePayloadService.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrImagePayload;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URL;
import java.util.Base64;

@Slf4j
@Service
public class OcrImagePayloadService {

    public OcrImagePayload fromUrl(String imageUrl, String imageMode, long maxImageBytes) {
        OcrImagePayload payload = new OcrImagePayload();
        if (StrUtil.isBlank(imageUrl)) {
            return payload;
        }
        if ("url".equalsIgnoreCase(imageMode)) {
            payload.setImageUrl(imageUrl);
            payload.setBytes(0L);
            return payload;
        }
        try (InputStream inputStream = new URL(imageUrl).openStream()) {
            byte[] bytes = IOUtils.toByteArray(inputStream);
            if (maxImageBytes > 0 && bytes.length > maxImageBytes) {
                log.warn("OCR图片超过大小限制，url={}，bytes={}", imageUrl, bytes.length);
                return payload;
            }
            payload.setMimeType(resolveMimeType(imageUrl));
            payload.setBytes(bytes.length);
            payload.setImageUrl("data:" + payload.getMimeType() + ";base64," + Base64.getEncoder().encodeToString(bytes));
            return payload;
        } catch (Exception e) {
            log.error("OCR图片下载失败，url={}", imageUrl, e);
            return payload;
        }
    }

    private String resolveMimeType(String imageUrl) {
        String lower = imageUrl.toLowerCase();
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/jpeg";
    }
}
```

- [ ] **Step 4: 运行测试确认绿灯**

Run:

```bash
mvn test -Dtest=OcrImagePayloadServiceTest -Dspring.profiles.active=dev
```

Expected: PASS。

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrImagePayloadService.java src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrImagePayloadServiceTest.java
git commit -m "feat(ocr): adapt image urls for model input"
```

---

### Task 6: 模型客户端

**Files:**
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/MultimodalModelClient.java`
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/impl/MultimodalModelClientImpl.java`
- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/MultimodalModelClientImplTest.java`

- [ ] **Step 1: 写红灯测试**

Create `MultimodalModelClientImplTest.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;
import com.hjk.init.hems.hemsinterface.service.common.ocr.impl.MultimodalModelClientImpl;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MultimodalModelClientImplTest {

    @Test
    public void shouldParseJsonFromModelResponse() {
        MultimodalModelClientImpl client = new MultimodalModelClientImpl();
        String response = "{\"choices\":[{\"message\":{\"content\":\"{\\\"matched\\\":true,\\\"confidence\\\":0.9}\"}}]}";

        OcrModelResult result = client.parseResponse(response);

        assertTrue(result.getMatched());
        assertEquals(0.9D, result.getConfidence(), 0.001D);
    }

    @Test
    public void shouldReturnUnmatchedForInvalidJson() {
        MultimodalModelClientImpl client = new MultimodalModelClientImpl();

        OcrModelResult result = client.parseResponse("not json");

        assertFalse(Boolean.TRUE.equals(result.getMatched()));
    }

    @Test
    public void shouldBuildRequestBodyWithoutApiKey() {
        MultimodalModelClientImpl client = new MultimodalModelClientImpl();
        OcrModelRequest request = new OcrModelRequest();
        request.setPrompt("只返回JSON");
        request.setImageUrl("data:image/jpeg;base64,abc");
        request.setModelName("Qwen/Qwen3.5-27B-3");
        request.setMaxTokens(1024);

        String body = client.buildRequestBody(request);

        assertTrue(body.contains("Qwen/Qwen3.5-27B-3"));
        assertTrue(body.contains("data:image/jpeg;base64,abc"));
        assertFalse(body.contains("Bearer"));
    }
}
```

- [ ] **Step 2: 运行测试确认红灯**

Run:

```bash
mvn test -Dtest=MultimodalModelClientImplTest -Dspring.profiles.active=dev
```

Expected: FAIL，原因是模型客户端不存在。

- [ ] **Step 3: 实现接口和客户端**

Create `MultimodalModelClient.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;

public interface MultimodalModelClient {
    OcrModelResult extract(OcrModelRequest request);
}
```

Create `impl/MultimodalModelClientImpl.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;
import com.hjk.init.hems.hemsinterface.service.common.ocr.MultimodalModelClient;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

@Slf4j
@Service
public class MultimodalModelClientImpl implements MultimodalModelClient {

    @Value("${hems.ocr.model-url:}")
    private String modelUrl;
    @Value("${hems.ocr.api-key:}")
    private String apiKey;
    @Value("${hems.ocr.timeout-ms:30000}")
    private Integer timeoutMs;

    @Override
    public OcrModelResult extract(OcrModelRequest request) {
        if (StrUtil.isBlank(modelUrl) || StrUtil.isBlank(apiKey)) {
            return unmatched();
        }
        HttpPost post = new HttpPost(modelUrl);
        post.setHeader("Content-Type", "application/json");
        post.setHeader("Authorization", "Bearer " + apiKey);
        post.setConfig(RequestConfig.custom()
                .setConnectTimeout(timeoutMs)
                .setConnectionRequestTimeout(timeoutMs)
                .setSocketTimeout(timeoutMs)
                .build());
        post.setEntity(new StringEntity(buildRequestBody(request), StandardCharsets.UTF_8));
        try (CloseableHttpClient client = HttpClients.createDefault();
             CloseableHttpResponse response = client.execute(post)) {
            if (response.getStatusLine().getStatusCode() != 200) {
                log.error("OCR模型响应非200，status={}", response.getStatusLine().getStatusCode());
                return unmatched();
            }
            InputStream content = response.getEntity().getContent();
            return parseResponse(IOUtils.toString(content, StandardCharsets.UTF_8.name()));
        } catch (Exception e) {
            log.error("OCR模型调用失败", e);
            return unmatched();
        }
    }

    public String buildRequestBody(OcrModelRequest request) {
        JSONObject root = new JSONObject();
        root.put("model", request.getModelName());
        root.put("stream", false);
        root.put("max_tokens", request.getMaxTokens());

        JSONArray messages = new JSONArray();
        JSONObject message = new JSONObject();
        message.put("role", "user");
        JSONArray content = new JSONArray();
        JSONObject text = new JSONObject();
        text.put("type", "text");
        text.put("text", request.getPrompt());
        content.add(text);
        JSONObject image = new JSONObject();
        image.put("type", "image_url");
        JSONObject imageUrl = new JSONObject();
        imageUrl.put("url", request.getImageUrl());
        image.put("image_url", imageUrl);
        content.add(image);
        message.put("content", content);
        messages.add(message);
        root.put("messages", messages);
        return root.toJSONString();
    }

    public OcrModelResult parseResponse(String responseBody) {
        try {
            JSONObject root = JSON.parseObject(responseBody);
            String content = root.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content");
            return JSON.parseObject(stripMarkdown(content), OcrModelResult.class);
        } catch (Exception e) {
            log.error("OCR模型响应解析失败", e);
            return unmatched();
        }
    }

    private String stripMarkdown(String content) {
        if (content == null) {
            return "";
        }
        return content.replace("```json", "").replace("```", "").trim();
    }

    private OcrModelResult unmatched() {
        OcrModelResult result = new OcrModelResult();
        result.setMatched(false);
        result.setConfidence(0D);
        return result;
    }
}
```

- [ ] **Step 4: 运行测试确认绿灯**

Run:

```bash
mvn test -Dtest=MultimodalModelClientImplTest -Dspring.profiles.active=dev
```

Expected: PASS。

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/MultimodalModelClient.java src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/impl/MultimodalModelClientImpl.java src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/MultimodalModelClientImplTest.java
git commit -m "feat(ocr): add multimodal model client"
```

---

### Task 7: OCR 追溯记录

**Files:**
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/domain/tr/OcrExamResultRecord.java`
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/mapper/tr/OcrExamResultRecordMapper.java`
- Create: `src/main/resources/mapper/tr/OcrExamResultRecordMapper.xml`
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultRecordService.java`
- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultRecordServiceTest.java`

- [ ] **Step 1: 写红灯测试**

Create `OcrExamResultRecordServiceTest.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.tr.OcrExamResultRecord;
import com.hjk.init.hems.hemsinterface.mapper.tr.OcrExamResultRecordMapper;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class OcrExamResultRecordServiceTest {

    @Mock
    private OcrExamResultRecordMapper mapper;
    @InjectMocks
    private OcrExamResultRecordService service;

    @Test
    public void shouldIgnoreRecordInsertFailure() {
        when(mapper.insertSelective(any(OcrExamResultRecord.class))).thenThrow(new RuntimeException("db error"));

        service.save(record());

        verify(mapper).insertSelective(any(OcrExamResultRecord.class));
    }

    private OcrExamResultRecord record() {
        OcrExamResultRecord record = new OcrExamResultRecord();
        record.setPatientCode("26041600084");
        record.setApplyStatus("APPLIED");
        return record;
    }
}
```

- [ ] **Step 2: 运行测试确认红灯**

Run:

```bash
mvn test -Dtest=OcrExamResultRecordServiceTest -Dspring.profiles.active=dev
```

Expected: FAIL，原因是记录实体和服务不存在。

- [ ] **Step 3: 创建实体、Mapper 和服务**

Create `OcrExamResultRecord.java`:

```java
package com.hjk.init.hems.hemsinterface.domain.tr;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.Table;

@Data
@Table(name = "OcrExamResultRecord")
public class OcrExamResultRecord {
    @Id
    @Column(name = "ID_OcrExamResultRecord")
    private Integer idOcrExamResultRecord;
    @Column(name = "PatientCode")
    private String patientCode;
    @Column(name = "DeptCode")
    private String deptCode;
    @Column(name = "DeptName")
    private String deptName;
    @Column(name = "FeeItemCode")
    private String feeItemCode;
    @Column(name = "FeeItemName")
    private String feeItemName;
    @Column(name = "ExamItemCode")
    private String examItemCode;
    @Column(name = "ExamItemName")
    private String examItemName;
    @Column(name = "ImageUrl")
    private String imageUrl;
    @Column(name = "ImageType")
    private String imageType;
    @Column(name = "RuleVersion")
    private String ruleVersion;
    @Column(name = "CandidateRulesJson")
    private String candidateRulesJson;
    @Column(name = "MatchedRulesJson")
    private String matchedRulesJson;
    @Column(name = "ModelName")
    private String modelName;
    @Column(name = "PromptHash")
    private String promptHash;
    @Column(name = "RequestContextJson")
    private String requestContextJson;
    @Column(name = "RawResponseJson")
    private String rawResponseJson;
    @Column(name = "ParsedResultJson")
    private String parsedResultJson;
    @Column(name = "BeforeExamItemJson")
    private String beforeExamItemJson;
    @Column(name = "AfterExamItemJson")
    private String afterExamItemJson;
    @Column(name = "BeforeSummary")
    private String beforeSummary;
    @Column(name = "AfterSummary")
    private String afterSummary;
    @Column(name = "Matched")
    private Integer matched;
    @Column(name = "Confidence")
    private Double confidence;
    @Column(name = "SummaryAction")
    private String summaryAction;
    @Column(name = "ApplyStatus")
    private String applyStatus;
    @Column(name = "ErrorCode")
    private String errorCode;
    @Column(name = "ErrorMessage")
    private String errorMessage;
    @Column(name = "ElapsedMs")
    private Long elapsedMs;
    @Column(name = "CreateTime")
    private String createTime;
}
```

Create `OcrExamResultRecordMapper.java`:

```java
package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.tr.OcrExamResultRecord;
import tk.mybatis.mapper.common.Mapper;

public interface OcrExamResultRecordMapper extends Mapper<OcrExamResultRecord> {
}
```

Create `OcrExamResultRecordMapper.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN"
        "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.hjk.init.hems.hemsinterface.mapper.tr.OcrExamResultRecordMapper">
</mapper>
```

Create `OcrExamResultRecordService.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.tr.OcrExamResultRecord;
import com.hjk.init.hems.hemsinterface.mapper.tr.OcrExamResultRecordMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Slf4j
@Service
public class OcrExamResultRecordService {

    @Resource
    private OcrExamResultRecordMapper ocrExamResultRecordMapper;

    public void save(OcrExamResultRecord record) {
        try {
            ocrExamResultRecordMapper.insertSelective(record);
        } catch (Exception e) {
            log.error("OCR追溯记录写入失败，patientCode={}，status={}", record.getPatientCode(), record.getApplyStatus(), e);
        }
    }
}
```

- [ ] **Step 4: 运行测试确认绿灯**

Run:

```bash
mvn test -Dtest=OcrExamResultRecordServiceTest -Dspring.profiles.active=dev
```

Expected: PASS。

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/hjk/init/hems/hemsinterface/domain/tr/OcrExamResultRecord.java src/main/java/com/hjk/init/hems/hemsinterface/mapper/tr/OcrExamResultRecordMapper.java src/main/resources/mapper/tr/OcrExamResultRecordMapper.xml src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultRecordService.java src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultRecordServiceTest.java
git commit -m "feat(ocr): record extraction trace"
```

---

### Task 8: OCR 增强编排服务

**Files:**
- Create: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultEnhanceService.java`
- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultEnhanceServiceTest.java`

- [ ] **Step 1: 写红灯测试**

Create `OcrExamResultEnhanceServiceTest.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.*;
import com.hjk.init.hems.hemsinterface.service.SysConfigService;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@RunWith(MockitoJUnitRunner.class)
public class OcrExamResultEnhanceServiceTest {

    @Mock private SysConfigService sysConfigService;
    @Mock private OcrExtractionRuleService ruleService;
    @Mock private OcrPromptBuilder promptBuilder;
    @Mock private OcrImagePayloadService imagePayloadService;
    @Mock private MultimodalModelClient modelClient;
    @Mock private OcrResultMerger merger;
    @Mock private OcrExamResultRecordService recordService;
    @InjectMocks private OcrExamResultEnhanceService service;

    @Test
    public void switchOffShouldReturnOriginalData() {
        when(sysConfigService.getConfigValue("ocrEnhanceEnabled")).thenReturn("0");
        List<PatientInfoRequest> requests = Collections.singletonList(patient());

        List<PatientInfoRequest> result = service.enhance(requests);

        assertEquals(requests, result);
        verifyNoInteractions(modelClient);
    }

    @Test
    public void successfulOcrShouldMergeAndRecord() {
        ReflectionTestUtils.setField(service, "ruleVersion", "renji-20260603");
        ReflectionTestUtils.setField(service, "modelName", "Qwen/Qwen3.5-27B-3");
        ReflectionTestUtils.setField(service, "imageMode", "url");
        ReflectionTestUtils.setField(service, "maxTokens", 1024);
        ReflectionTestUtils.setField(service, "maxImageBytes", 1024L);
        when(sysConfigService.getConfigValue("ocrEnhanceEnabled")).thenReturn("1");
        OcrExtractionRule rule = new OcrExtractionRule();
        rule.setExamItemName("T值");
        when(ruleService.findCandidates(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Collections.singletonList(rule));
        OcrImagePayload payload = new OcrImagePayload();
        payload.setImageUrl("http://example.com/a.jpg");
        when(imagePayloadService.fromUrl(anyString(), anyString(), anyLong())).thenReturn(payload);
        when(promptBuilder.build(any(OcrTaskContext.class))).thenReturn("只返回JSON");
        OcrModelResult modelResult = new OcrModelResult();
        modelResult.setMatched(true);
        modelResult.setConfidence(0.9D);
        when(modelClient.extract(any(OcrModelRequest.class))).thenReturn(modelResult);
        when(merger.merge(any(DeptInfoRequest.class), any(FeeItemInfoRequest.class), any(OcrModelResult.class))).thenReturn(true);

        service.enhance(Collections.singletonList(patient()));

        verify(merger).merge(any(DeptInfoRequest.class), any(FeeItemInfoRequest.class), any(OcrModelResult.class));
        verify(recordService).save(any());
    }

    private PatientInfoRequest patient() {
        ExamItemCheckUrl image = new ExamItemCheckUrl();
        image.setExamCheckFileUrl("http://example.com/a.jpg");
        image.setExamCheckFileType("1");

        ExamItemInfoRequest exam = new ExamItemInfoRequest();
        exam.setExamItemId("1");
        exam.setExamItemName("T值");
        exam.setExamItemCheckUrls(Collections.singletonList(image));

        FeeItemInfoRequest fee = new FeeItemInfoRequest();
        fee.setFeeItemCode("F1");
        fee.setFeeItemName("骨密度检测");
        fee.setExamItemInfos(Collections.singletonList(exam));

        DeptInfoRequest dept = new DeptInfoRequest();
        dept.setDeptCode("D1");
        dept.setDeptName("骨密度检测");
        dept.setFeeItemInfos(Collections.singletonList(fee));

        PatientInfoRequest patient = new PatientInfoRequest();
        patient.setPatientCode("26041600084");
        patient.setDeptInfos(Arrays.asList(dept));
        return patient;
    }
}
```

- [ ] **Step 2: 运行测试确认红灯**

Run:

```bash
mvn test -Dtest=OcrExamResultEnhanceServiceTest -Dspring.profiles.active=dev
```

Expected: FAIL，原因是编排服务不存在。

- [ ] **Step 3: 实现编排服务**

Create `OcrExamResultEnhanceService.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.*;
import com.hjk.init.hems.hemsinterface.domain.tr.OcrExamResultRecord;
import com.hjk.init.hems.hemsinterface.service.SysConfigService;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
public class OcrExamResultEnhanceService {

    @Resource private SysConfigService sysConfigService;
    @Resource private OcrExtractionRuleService ruleService;
    @Resource private OcrPromptBuilder promptBuilder;
    @Resource private OcrImagePayloadService imagePayloadService;
    @Resource private MultimodalModelClient modelClient;
    @Resource private OcrResultMerger merger;
    @Resource private OcrExamResultRecordService recordService;

    @Value("${hems.ocr.rule-version:}")
    private String ruleVersion;
    @Value("${hems.ocr.model-name:}")
    private String modelName;
    @Value("${hems.ocr.image-mode:base64}")
    private String imageMode;
    @Value("${hems.ocr.max-tokens:2048}")
    private Integer maxTokens;
    @Value("${hems.ocr.max-image-bytes:5242880}")
    private Long maxImageBytes;

    public List<PatientInfoRequest> enhance(List<PatientInfoRequest> patients) {
        if (CollUtil.isEmpty(patients) || !isEnabled()) {
            return patients;
        }
        for (PatientInfoRequest patient : patients) {
            enhancePatient(patient);
        }
        return patients;
    }

    private boolean isEnabled() {
        String enabled = sysConfigService.getConfigValue("ocrEnhanceEnabled");
        return ("1".equals(enabled) || "true".equalsIgnoreCase(enabled))
                && StrUtil.isNotBlank(ruleVersion)
                && StrUtil.isNotBlank(modelName);
    }

    private void enhancePatient(PatientInfoRequest patient) {
        if (CollUtil.isEmpty(patient.getDeptInfos())) {
            return;
        }
        for (DeptInfoRequest dept : patient.getDeptInfos()) {
            if (CollUtil.isEmpty(dept.getFeeItemInfos())) {
                continue;
            }
            for (FeeItemInfoRequest fee : dept.getFeeItemInfos()) {
                handleFee(patient, dept, fee);
            }
        }
    }

    private void handleFee(PatientInfoRequest patient, DeptInfoRequest dept, FeeItemInfoRequest fee) {
        if (CollUtil.isEmpty(fee.getExamItemInfos())) {
            return;
        }
        for (ExamItemInfoRequest exam : fee.getExamItemInfos()) {
            if (CollUtil.isEmpty(exam.getExamItemCheckUrls())) {
                continue;
            }
            for (ExamItemCheckUrl image : exam.getExamItemCheckUrls()) {
                handleImage(patient, dept, fee, exam, image);
            }
        }
    }

    private void handleImage(PatientInfoRequest patient, DeptInfoRequest dept, FeeItemInfoRequest fee,
                             ExamItemInfoRequest exam, ExamItemCheckUrl image) {
        long start = System.currentTimeMillis();
        OcrExamResultRecord record = baseRecord(patient, dept, fee, exam, image);
        List<OcrExtractionRule> candidates = ruleService.findCandidates(
                dept.getDeptName(), fee.getFeeItemName(), exam.getExamItemName(), image.getExamCheckFileUrl(), ruleVersion);
        record.setCandidateRulesJson(JSON.toJSONString(candidates));
        if (CollUtil.isEmpty(candidates)) {
            record.setApplyStatus(OcrApplyStatus.SKIPPED_NO_RULE.name());
            save(record, start);
            return;
        }
        OcrImagePayload payload = imagePayloadService.fromUrl(image.getExamCheckFileUrl(), imageMode, maxImageBytes);
        if (StrUtil.isBlank(payload.getImageUrl())) {
            record.setApplyStatus(OcrApplyStatus.SKIPPED_IMAGE_FAILED.name());
            save(record, start);
            return;
        }
        OcrTaskContext context = new OcrTaskContext();
        context.setPatientCode(patient.getPatientCode());
        context.setDeptInfo(dept);
        context.setFeeItemInfo(fee);
        context.setImage(image);
        context.setCandidateRules(candidates);
        OcrModelRequest request = new OcrModelRequest();
        request.setPrompt(promptBuilder.build(context));
        request.setImageUrl(payload.getImageUrl());
        request.setModelName(modelName);
        request.setMaxTokens(maxTokens);
        OcrModelResult result = modelClient.extract(request);
        record.setParsedResultJson(JSON.toJSONString(result));
        record.setMatched(Boolean.TRUE.equals(result.getMatched()) ? 1 : 0);
        record.setConfidence(result.getConfidence());
        boolean changed = merger.merge(dept, fee, result);
        record.setApplyStatus(changed ? OcrApplyStatus.APPLIED.name() : OcrApplyStatus.NO_CHANGE.name());
        save(record, start);
    }

    private OcrExamResultRecord baseRecord(PatientInfoRequest patient, DeptInfoRequest dept, FeeItemInfoRequest fee,
                                           ExamItemInfoRequest exam, ExamItemCheckUrl image) {
        OcrExamResultRecord record = new OcrExamResultRecord();
        record.setPatientCode(patient.getPatientCode());
        record.setDeptCode(dept.getDeptCode());
        record.setDeptName(dept.getDeptName());
        record.setFeeItemCode(fee.getFeeItemCode());
        record.setFeeItemName(fee.getFeeItemName());
        record.setExamItemCode(exam.getExamItemId());
        record.setExamItemName(exam.getExamItemName());
        record.setImageUrl(image.getExamCheckFileUrl());
        record.setImageType(image.getExamCheckFileType());
        record.setRuleVersion(ruleVersion);
        record.setModelName(modelName);
        record.setBeforeSummary(dept.getSummary());
        record.setBeforeExamItemJson(JSON.toJSONString(Collections.singletonList(exam)));
        return record;
    }

    private void save(OcrExamResultRecord record, long start) {
        record.setElapsedMs(System.currentTimeMillis() - start);
        record.setCreateTime(DateUtil8.getNowTime_EN());
        recordService.save(record);
    }
}
```

- [ ] **Step 4: 运行测试确认绿灯**

Run:

```bash
mvn test -Dtest=OcrExamResultEnhanceServiceTest -Dspring.profiles.active=dev
```

Expected: PASS。

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultEnhanceService.java src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultEnhanceServiceTest.java
git commit -m "feat(ocr): orchestrate exam result enhancement"
```

---

### Task 9: 配置文件

**Files:**
- Modify: `src/main/resources/application-dev.yml`
- Modify: `src/main/resources/application-prod.yml`

- [ ] **Step 1: 写配置存在性测试**

Create `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrConfigurationFileTest.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common.ocr;

import org.junit.Test;
import org.springframework.core.io.ClassPathResource;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.Map;

import static org.junit.Assert.assertTrue;

public class OcrConfigurationFileTest {

    @Test
    public void devConfigShouldContainOcrSection() throws Exception {
        assertHasOcrSection("application-dev.yml");
    }

    @Test
    public void prodConfigShouldContainOcrSection() throws Exception {
        assertHasOcrSection("application-prod.yml");
    }

    private void assertHasOcrSection(String file) throws Exception {
        try (InputStream inputStream = new ClassPathResource(file).getInputStream()) {
            Map<String, Object> root = new Yaml().load(inputStream);
            Map<String, Object> hems = (Map<String, Object>) root.get("hems");
            assertTrue(hems.containsKey("ocr"));
        }
    }
}
```

- [ ] **Step 2: 运行测试确认红灯**

Run:

```bash
mvn test -Dtest=OcrConfigurationFileTest -Dspring.profiles.active=dev
```

Expected: FAIL，原因是配置文件还没有 `hems.ocr`。

- [ ] **Step 3: 在 `application-dev.yml` 增加配置**

Add:

```yaml
hems:
  ocr:
    model-url: http://172.28.18.248:3000/v1/chat/completions
    model-name: Qwen/Qwen3.5-27B-3
    api-key: ${OCR_MODEL_API_KEY:}
    timeout-ms: 30000
    max-tokens: 2048
    max-images-per-patient: 20
    rule-version: renji-20260603
    image-mode: base64
    max-image-bytes: 5242880
```

- [ ] **Step 4: 在 `application-prod.yml` 增加配置模板**

Add the same `hems.ocr` block. Production deployments for each hospital will override the values in their modified `prod` file.

- [ ] **Step 5: 运行测试确认绿灯**

Run:

```bash
mvn test -Dtest=OcrConfigurationFileTest -Dspring.profiles.active=dev
```

Expected: PASS。

- [ ] **Step 6: 提交**

```bash
git add src/main/resources/application-dev.yml src/main/resources/application-prod.yml src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrConfigurationFileTest.java
git commit -m "chore(ocr): add model configuration"
```

---

### Task 10: 接入 `PatientExamResultDataEntry`

**Files:**
- Modify: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/PatientExamResultDataEntry.java`
- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/PatientExamResultDataEntryOcrHookTest.java`

- [ ] **Step 1: 写红灯测试**

Create `PatientExamResultDataEntryOcrHookTest.java`:

```java
package com.hjk.init.hems.hemsinterface.service.common;

import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;
import com.hjk.init.hems.hemsinterface.service.common.ocr.OcrExamResultEnhanceService;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class PatientExamResultDataEntryOcrHookTest {

    @Test
    public void enhancePatientRequestsShouldDelegateToOcrService() throws Exception {
        PatientExamResultDataEntry entry = new PatientExamResultDataEntry();
        ReflectionTestUtils.setField(entry, "ocrExamResultEnhanceService", new FakeOcrService());
        Method method = PatientExamResultDataEntry.class.getDeclaredMethod("enhancePatientRequests", List.class);
        method.setAccessible(true);

        List<PatientInfoRequest> result = (List<PatientInfoRequest>) method.invoke(entry, Collections.singletonList(new PatientInfoRequest()));

        assertEquals("called", result.get(0).getPatientCode());
    }

    private static class FakeOcrService extends OcrExamResultEnhanceService {
        @Override
        public List<PatientInfoRequest> enhance(List<PatientInfoRequest> patients) {
            patients.get(0).setPatientCode("called");
            return patients;
        }
    }
}
```

- [ ] **Step 2: 运行测试确认红灯**

Run:

```bash
mvn test -Dtest=PatientExamResultDataEntryOcrHookTest -Dspring.profiles.active=dev
```

Expected: FAIL，原因是 `enhancePatientRequests` 和 OCR 服务注入不存在。

- [ ] **Step 3: 修改 `PatientExamResultDataEntry`**

Add import:

```java
import com.hjk.init.hems.hemsinterface.service.common.ocr.OcrExamResultEnhanceService;
```

Add field near other `@Resource` fields:

```java
@Resource
private OcrExamResultEnhanceService ocrExamResultEnhanceService;
```

Add helper method:

```java
private List<PatientInfoRequest> enhancePatientRequests(List<PatientInfoRequest> patientInfoRequests) {
    if (ocrExamResultEnhanceService == null) {
        return patientInfoRequests;
    }
    return ocrExamResultEnhanceService.enhance(patientInfoRequests);
}
```

In `execute(Integer state)`, after:

```java
List<PatientInfoRequest> patientInfoRequests = handleResultExamDataByFeeItem(examDataList, conclusionDataList);
```

add:

```java
patientInfoRequests = enhancePatientRequests(patientInfoRequests);
```

Repeat the same call in other methods that build patient requests and immediately import results, especially `executeFinalReport()` and overloaded `execute(...)` flows, unless implementation scope intentionally limits OCR to `execute(Integer)` only.

- [ ] **Step 4: 运行测试确认绿灯**

Run:

```bash
mvn test -Dtest=PatientExamResultDataEntryOcrHookTest -Dspring.profiles.active=dev
```

Expected: PASS。

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/hjk/init/hems/hemsinterface/service/common/PatientExamResultDataEntry.java src/test/java/com/hjk/init/hems/hemsinterface/service/common/PatientExamResultDataEntryOcrHookTest.java
git commit -m "feat(ocr): hook enhancement into result import"
```

---

### Task 11: 回归验证

**Files:**
- No new files unless tests reveal a defect.

- [ ] **Step 1: 运行 OCR 聚焦测试**

Run:

```bash
mvn test -Dtest=OcrBoCompileTest,OcrExtractionRuleServiceTest,OcrResultMergerTest,OcrPromptBuilderTest,OcrImagePayloadServiceTest,MultimodalModelClientImplTest,OcrExamResultRecordServiceTest,OcrExamResultEnhanceServiceTest,PatientExamResultDataEntryOcrHookTest -Dspring.profiles.active=dev
```

Expected: PASS。

- [ ] **Step 2: 运行已有关键测试**

Run:

```bash
mvn test -Dtest=PatientExamResultDataEntryMd5Test -Dspring.profiles.active=dev
```

Expected: PASS，确认 OCR 接入没有破坏既有稳定 MD5 行为。

- [ ] **Step 3: 运行更完整测试**

Run:

```bash
mvn test -Dspring.profiles.active=dev
```

Expected: PASS。若因项目既有外部依赖导致失败，记录失败测试、失败原因和与本次 OCR 改动的关系。

- [ ] **Step 4: 查看 git 状态**

Run:

```bash
git status --short
```

Expected: 只剩用户已有未跟踪文件或无变更。

---

## 自审结果

- 设计规格覆盖：计划覆盖总开关、dev/prod 配置、规则语义候选、图片 HTTP/base64 适配、多图片、多检查项、小结合并、模型失败不阻塞、OCR 追溯记录、TDD 和主流程接入。
- 细化程度扫描：计划中未发现未细化的要求。
- 类型一致性：BO、服务和测试中的类名、字段名、方法名在任务之间保持一致。
- 风险提示：`OcrExamResultRecord` 对应数据库表需要在实际部署前建表；本计划只创建实体和 Mapper，不包含数据库迁移工具，因为项目当前未见统一 migration 机制。
