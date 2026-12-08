# OCR Rule Targeted Extraction Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 按新版 `OCR提取范围.xlsx` 实现“实际科室/收费项/检查项先命中，图片语义匹配在同一次多模态 OCR 调用内完成，且只抽取已确定目标”的 OCR 增强流程。

**Architecture:** 规则文件继续作为本地配置源，`matchItems` 表示实际业务三元组，`imageName` 表示图片/报告语义线索，`examItemName` 表示目标抽取项。流程仍由 `OcrExamResultEnhanceService` 同步内联处理，prompt 改为 `String` 模板和 `%s` 占位，模型只负责图片语义匹配与指定目标抽取。

**Tech Stack:** Java 8, Spring Boot, FastJSON, JUnit 4/JUnit 5, Mockito, openpyxl 仅用于本地读取 Excel 辅助生成规则。

---

## 文件结构

- Modify: `src/main/resources/ocr/renji-ocr-rules.json`
  - 用新版 Excel 的 40 条目标规则更新配置。
  - `matchItems[].deptName/feeItemName/examItemName` 来自 Excel 前 3 列。
  - `imageName` 来自 Excel 第 4 列。
  - `examItemName` 来自 Excel 第 5 列。

- Modify: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrPromptBuilder.java`
  - 改成直接 `String` prompt 模板。
  - 变量用 `%s` 占位，通过 `String.format` 或等价方式替换。
  - prompt 明确模型只做图片语义匹配与指定目标抽取。

- Modify: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultEnhanceService.java`
  - 保持检查项命中后处理检查项下所有图片。
  - 在请求上下文中补充当前图片文件名、图片 URL、目标规则 JSON。
  - 对模型返回 `matched=false` 的图片记录追溯但不合并。

- Modify: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrResultMerger.java`
  - 确认合并阶段只接受候选规则中的目标检查项。
  - 防止模型返回规则外检查项时污染 BO。

- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExtractionRuleServiceTest.java`
  - 覆盖新版三元组和多目标规则命中。

- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrPromptBuilderTest.java`
  - 覆盖 String 模板、`%s` 占位、图片语义匹配要求和目标限定要求。

- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultEnhanceServiceTest.java`
  - 覆盖检查项命中后多图处理、图片不匹配不回填。

- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrResultMergerTest.java`
  - 覆盖规则外检查项忽略。

---

### Task 1: 更新规则配置为新版 Excel 语义

**Files:**
- Modify: `src/main/resources/ocr/renji-ocr-rules.json`
- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExtractionRuleServiceTest.java`

- [ ] **Step 1: 写失败测试，验证新版三元组命中多目标**

在 `OcrExtractionRuleServiceTest` 增加测试：

```java
@Test
public void shouldFindTargetsByActualDeptFeeAndExamItemFromNewExcel() {
    List<OcrExtractionRule> candidates = service.findCandidates(
            "病理科",
            "生殖道分泌物免疫荧光染色诊断",
            "生殖道分泌物免疫荧光染色诊断",
            "http://example.com/immunofluorescence.jpg",
            "renji-20260603");

    assertEquals(15, candidates.size());
    assertTrue(candidates.stream().anyMatch(rule -> "白细胞".equals(rule.getExamItemName())));
    assertTrue(candidates.stream().anyMatch(rule -> "AV评分".equals(rule.getExamItemName())));
    assertTrue(candidates.stream().allMatch(rule -> "免疫荧光染色诊断".equals(rule.getImageName())));
}
```

- [ ] **Step 2: 写失败测试，验证旧的收费项/科室不再误命中**

在 `OcrExtractionRuleServiceTest` 增加测试：

```java
@Test
public void shouldNotMatchWhenActualBusinessTripleIsDifferentFromNewExcel() {
    List<OcrExtractionRule> candidates = service.findCandidates(
            "检验科",
            "免疫荧光染色诊断",
            "白细胞",
            "http://example.com/immunofluorescence.jpg",
            "renji-20260603");

    assertTrue(candidates.isEmpty());
}
```

- [ ] **Step 3: 运行测试确认红灯**

Run:

```powershell
mvn "-Dtest=OcrExtractionRuleServiceTest" -Dspring.profiles.active=dev test
```

Expected:

- 当前环境如果 Maven 父 POM 仍无法下载，会失败在 `spring-boot-starter-parent`。
- 使用现有窄编译方式运行时，新测试应因旧 JSON 仍使用旧三元组而失败。

- [ ] **Step 4: 更新 `renji-ocr-rules.json`**

从 `D:/helian/智能主检标准化/仁济/OCR提取范围.xlsx` 读取 40 条数据，生成 JSON 规则：

```json
{
  "matchItems": [
    {
      "deptName": "病理科",
      "feeItemName": "生殖道分泌物免疫荧光染色诊断",
      "examItemName": "生殖道分泌物免疫荧光染色诊断"
    }
  ],
  "imageName": "免疫荧光染色诊断",
  "examItemName": "白细胞",
  "category": "检查结果",
  "expectedResult": "++",
  "unit": "",
  "referenceRange": "+一++"
}
```

保留已有规则字段，不新增数据库字段。

- [ ] **Step 5: 跑规则服务测试确认绿灯**

Run:

```powershell
mvn "-Dtest=OcrExtractionRuleServiceTest" -Dspring.profiles.active=dev test
```

Expected:

- Maven 可用时测试通过。
- Maven 不可用时，用现有手工 javac/JUnit 方式运行 `OcrExtractionRuleServiceTest`，新增测试通过。

- [ ] **Step 6: 提交**

```powershell
git add src/main/resources/ocr/renji-ocr-rules.json src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExtractionRuleServiceTest.java
git commit -m "fix(ocr): 按新版业务三元组更新提取规则"
```

---

### Task 2: 将 PromptBuilder 改为 String 模板并强化目标限定

**Files:**
- Modify: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrPromptBuilder.java`
- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrPromptBuilderTest.java`

- [ ] **Step 1: 写失败测试，验证 prompt 使用目标化语义**

在 `OcrPromptBuilderTest` 增加测试：

```java
@Test
void buildPromptRequiresImageSemanticMatchAndOnlyTargetRules() {
    String prompt = builder.build(context());

    assertThat(prompt)
            .contains("图片语义匹配")
            .contains("targetRules")
            .contains("只允许抽取 targetRules 中列出的目标")
            .contains("不匹配时返回 matched=false")
            .contains("当前业务检查项已经由系统命中");
}
```

- [ ] **Step 2: 写失败测试，验证模板保留 `%s` 占位设计**

为了不暴露生产 prompt 常量，可通过源码测试：

```java
@Test
void promptBuilderSourceShouldUseStringTemplateWithPercentPlaceholders() throws Exception {
    String source = new String(Files.readAllBytes(Paths.get(
            "src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrPromptBuilder.java")),
            StandardCharsets.UTF_8);

    assertThat(source).contains("OCR_EXTRACTION_PROMPT_TEMPLATE");
    assertThat(source).contains("%s");
    assertThat(source).doesNotContain("new StringBuilder()");
}
```

- [ ] **Step 3: 运行测试确认红灯**

Run:

```powershell
mvn "-Dtest=OcrPromptBuilderTest" -Dspring.profiles.active=dev test
```

Expected:

- 当前实现仍有 `StringBuilder`，源码测试失败。

- [ ] **Step 4: 改 `OcrPromptBuilder` 为直接 String 模板**

核心结构：

```java
private static final String OCR_EXTRACTION_PROMPT_TEMPLATE =
        "你是医院体检 OCR 多模态结构化抽取助手。\\n"
      + "当前业务检查项已经由系统根据科室、收费项、检查项命中，请不要重新选择检查项。\\n"
      + "你需要先判断图片是否与 targetRules 中的 imageName 语义匹配。\\n"
      + "如果图片不是对应报告、无法确认或与目标不相关，必须返回 matched=false。\\n"
      + "只允许抽取 targetRules 中列出的目标，不允许新增检查项。\\n"
      + "业务上下文 businessContextJson：%s\\n"
      + "目标规则 targetRules：%s\\n"
      + "返回 JSON 契约 responseSchema：%s\\n"
      + "只返回 JSON，不要返回 Markdown、解释、前后缀或多余文本。";
```

`build` 中先生成：

```java
String businessContextJson = JSON.toJSONString(businessContext, SerializerFeature.WriteMapNullValue);
String targetRulesJson = JSON.toJSONString(candidateRules, SerializerFeature.WriteMapNullValue);
String responseSchemaJson = buildResponseSchemaJson();
return String.format(OCR_EXTRACTION_PROMPT_TEMPLATE, businessContextJson, targetRulesJson, responseSchemaJson);
```

- [ ] **Step 5: 保留结构化上下文和脱敏边界**

`buildBusinessContext` 继续只放必要字段：

```java
patientCode, deptName, deptCode, deptSummary, feeItemName, feeItemCode, imageName, imageUrl, actualExamItemName
```

不要放医生、身份证、手机号、API key 等无关字段。

- [ ] **Step 6: 跑 prompt 测试确认绿灯**

Run:

```powershell
mvn "-Dtest=OcrPromptBuilderTest" -Dspring.profiles.active=dev test
```

Expected:

- prompt 测试全部通过。

- [ ] **Step 7: 提交**

```powershell
git add src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrPromptBuilder.java src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrPromptBuilderTest.java
git commit -m "fix(ocr): 使用目标化提示词模板"
```

---

### Task 3: 增强流程记录图片语义匹配结果

**Files:**
- Modify: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultEnhanceService.java`
- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultEnhanceServiceTest.java`

- [ ] **Step 1: 写失败测试，验证 `matched=false` 不合并但记录**

在 `OcrExamResultEnhanceServiceTest` 增加测试：

```java
@Test
public void unmatchedImageShouldRecordNoChangeWithoutMerge() {
    when(sysConfigService.getConfigValue("ocrEnhanceEnabled")).thenReturn("1");
    when(ruleService.findCandidates(anyString(), anyString(), anyString(), anyString(), anyString()))
            .thenReturn(Collections.singletonList(rule()));
    OcrImagePayload payload = new OcrImagePayload();
    payload.setImageUrl("http://example.com/not-target.jpg");
    when(imagePayloadService.fromUrl(anyString(), anyString(), anyLong())).thenReturn(payload);
    when(promptBuilder.build(any(OcrTaskContext.class))).thenReturn("只返回JSON");
    OcrModelResult unmatched = new OcrModelResult();
    unmatched.setMatched(false);
    unmatched.setConfidence(0.95D);
    when(modelClient.extract(any(OcrModelRequest.class))).thenReturn(unmatched);

    service.enhance(Collections.singletonList(patient()));

    verifyZeroInteractions(merger);
    ArgumentCaptor<OcrExamResultRecord> captor = ArgumentCaptor.forClass(OcrExamResultRecord.class);
    verify(recordService).save(captor.capture());
    assertEquals("NO_CHANGE", captor.getValue().getApplyStatus());
    assertEquals(Integer.valueOf(0), captor.getValue().getMatched());
}
```

- [ ] **Step 2: 运行测试确认红灯**

Run:

```powershell
mvn "-Dtest=OcrExamResultEnhanceServiceTest" -Dspring.profiles.active=dev test
```

Expected:

- 当前代码只看低置信度，不区分 `matched=false`，可能进入合并或状态不清晰，测试失败。

- [ ] **Step 3: 修改增强服务的模型结果处理**

在 `modelClient.extract(request)` 后增加：

```java
record.setParsedResultJson(JSON.toJSONString(result));
record.setMatched(Boolean.TRUE.equals(result.getMatched()) ? 1 : 0);
record.setConfidence(result.getConfidence());
record.setMatchedRulesJson(JSON.toJSONString(result.getMatchedRules()));

if (!Boolean.TRUE.equals(result.getMatched())) {
    record.setApplyStatus(OcrApplyStatus.NO_CHANGE.name());
    return record;
}
```

保留已有低置信度判断，但放在 `matched=false` 判断之后。

- [ ] **Step 4: 将图片信息放入上下文**

修改 `sanitizedContext` 和 `OcrTaskContext` 使用处，确保记录：

```java
context.put("imageName", image == null ? null : image.getExamCheckFileName());
context.put("imageUrl", image == null ? null : image.getExamCheckFileUrl());
context.put("targetImageNames", distinct imageName from candidates);
```

- [ ] **Step 5: 跑增强服务测试确认绿灯**

Run:

```powershell
mvn "-Dtest=OcrExamResultEnhanceServiceTest" -Dspring.profiles.active=dev test
```

Expected:

- 增强流程测试通过。

- [ ] **Step 6: 提交**

```powershell
git add src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultEnhanceService.java src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamResultEnhanceServiceTest.java
git commit -m "fix(ocr): 记录图片语义不匹配结果"
```

---

### Task 4: 合并阶段只接受目标规则内检查项

**Files:**
- Modify: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrResultMerger.java`
- Test: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrResultMergerTest.java`

- [ ] **Step 1: 写失败测试，验证规则外检查项不回填**

在 `OcrResultMergerTest` 增加测试：

```java
@Test
public void shouldIgnoreModelReturnedExamItemOutsideMatchedRules() {
    FeeItemInfoRequest fee = fee(item("T值", "", "", ""));
    DeptInfoRequest dept = dept("未见明显异常", fee);
    OcrExtractionRule rule = new OcrExtractionRule();
    rule.setExamItemName("T值");
    OcrModelResult result = result(item("Z值", "1.0", "", "", ""));
    result.setMatchedRules(Collections.singletonList(rule));

    boolean changed = merger.merge(dept, fee, result);

    assertFalse(changed);
    assertEquals("", fee.getExamItemInfos().get(0).getExamItemValue());
}
```

- [ ] **Step 2: 运行测试确认红灯**

Run:

```powershell
mvn "-Dtest=OcrResultMergerTest" -Dspring.profiles.active=dev test
```

Expected:

- 如果当前实现只按 BO 里的检查项名查找，且模型返回了 BO 中存在但规则外的项，会失败。

- [ ] **Step 3: 修改 `OcrResultMerger`**

在合并检查项前构建允许集合：

```java
Set<String> allowedExamItemNames = buildAllowedExamItemNames(result.getMatchedRules());
```

合并时增加：

```java
if (!allowedExamItemNames.isEmpty() && !allowedExamItemNames.contains(normalize(ocrItem.getExamItemName()))) {
    continue;
}
```

`normalize` 复用当前类已有归一化逻辑；没有则新增仅用于比较的私有方法。

- [ ] **Step 4: 跑合并测试确认绿灯**

Run:

```powershell
mvn "-Dtest=OcrResultMergerTest" -Dspring.profiles.active=dev test
```

Expected:

- 合并测试通过。

- [ ] **Step 5: 提交**

```powershell
git add src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrResultMerger.java src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrResultMergerTest.java
git commit -m "fix(ocr): 限定模型结果回填目标"
```

---

### Task 5: 测试接口验证单检查项多图目标化 OCR

**Files:**
- Inspect: `src/main/java/com/hjk/init/hems/hemsinterface/controller/common/TestController.java`
- Inspect: `src/main/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamItemTestService.java`
- Inspect: `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrSingleExamItemTestRequest.java`
- Inspect: `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrSingleExamItemTestResponse.java`
- Test: `src/test/java/com/hjk/init/hems/hemsinterface/controller/common/OcrExamItemTestControllerSourceTest.java`
- Modify: `src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamItemTestServiceTest.java`
- Optional Modify: `src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrSingleExamItemTestResponse.java`

- [ ] **Step 1: 确认生产 HTTP 测试接口入口**

确认 `TestController` 中存在接口：

```java
@PostMapping("ocr/exam-item")
public ResultData<OcrSingleExamItemTestResponse> testOcrExamItem(
        @Valid @RequestBody OcrSingleExamItemTestRequest request) {
    OcrSingleExamItemTestResponse response = ocrExamItemTestService.execute(request);
    return new ResultData<>(response);
}
```

完整路径为：

```text
POST /common/test/ocr/exam-item
```

该接口用于生产环境手动验证单个检查项 OCR 全流程，不参与第三方报告自动拉取入口。

- [ ] **Step 2: 确认接口流程全览**

`OcrExamItemTestService#execute` 的流程必须保持为：

```text
请求入参
  -> 构造 PatientInfoRequest
  -> 构造 1 个 DeptInfoRequest，写入 deptName/deptSummary
  -> 构造 1 个 FeeItemInfoRequest，写入 feeItemName
  -> 构造 1 个 ExamItemInfoRequest，写入 examItemName
  -> 将 imageUrls 全部转换为 ExamItemCheckUrl 列表
  -> 调用 OcrExamResultEnhanceService#enhanceForTestRecords
  -> 返回增强后的科室小结、检查项结果、单位、范围、extractResults、traceRecords
```

图片 URL 转换要求：

```java
checkUrl.setExamCheckFileUrl(imageUrl);
checkUrl.setExamCheckFileName(extractFileName(imageUrl));
checkUrl.setExamCheckFileType("4");
```

`extractFileName` 必须去掉 query string，例如 `http://example.com/b.jpg?token=1` 的文件名应为 `b.jpg`。

- [ ] **Step 3: 写测试确认多图 trace 和目标规则可见**

在 `OcrExamItemTestServiceTest` 增加或扩展现有测试：

```java
assertEquals(2, response.getTraceRecords().size());
assertEquals(2, response.getExtractResults().size());
assertEquals("APPLIED", response.getTraceRecords().get(0).getApplyStatus());
assertEquals("NO_CHANGE", response.getTraceRecords().get(1).getApplyStatus());
assertEquals(2, captor.getValue().getDeptInfos().get(0).getFeeItemInfos().get(0)
        .getExamItemInfos().get(0).getExamItemCheckUrls().size());
assertEquals("b.jpg", captor.getValue().getDeptInfos().get(0).getFeeItemInfos().get(0)
        .getExamItemInfos().get(0).getExamItemCheckUrls().get(1).getExamCheckFileName());
```

- [ ] **Step 4: 如响应缺少关键信息则补字段**

如果生产测试需要直接看到目标规则，可在 `OcrSingleExamItemTestResponse` 增加：

```java
private List<OcrExamResultRecord> traceRecords;
```

该字段当前已存在时不新增。

- [ ] **Step 5: 跑测试确认绿灯**

Run:

```powershell
mvn "-Dtest=OcrExamItemTestServiceTest,OcrExamItemTestControllerSourceTest" "-Dspring.profiles.active=dev" test
```

Expected:

- 单检查项多图测试通过。
- controller source test 确认接口仍为 `@PostMapping("ocr/exam-item")`，且请求/响应 BO 未被误删。

- [ ] **Step 6: 更新生产 curl 示例**

在最终回复中给出 curl 示例；必要时也可写入交付说明：

```bash
curl -X POST 'http://<host>:<port>/common/test/ocr/exam-item' \
  -H 'Content-Type: application/json' \
  -d '{
    "deptName": "病理科",
    "deptSummary": "未见明显异常",
    "feeItemName": "生殖道分泌物免疫荧光染色诊断",
    "examItemName": "生殖道分泌物免疫荧光染色诊断",
    "imageUrls": [
      "http://example.com/path/a.jpg",
      "http://example.com/path/b.jpg"
    ]
  }'
```

- [ ] **Step 7: 提交**

```powershell
git add src/test/java/com/hjk/init/hems/hemsinterface/service/common/ocr/OcrExamItemTestServiceTest.java src/test/java/com/hjk/init/hems/hemsinterface/controller/common/OcrExamItemTestControllerSourceTest.java src/main/java/com/hjk/init/hems/hemsinterface/domain/bo/ocr/OcrSingleExamItemTestResponse.java
git commit -m "test(ocr): 覆盖单检查项多图测试接口"
```

---

### Task 6: 回归验证与收尾

**Files:**
- No source file required unless verification reveals a defect.

- [ ] **Step 1: 运行 OCR 相关测试**

Run:

```powershell
mvn "-Dtest=OcrExtractionRuleServiceTest,OcrPromptBuilderTest,OcrExamResultEnhanceServiceTest,OcrResultMergerTest,OcrExamItemTestServiceTest,MultimodalModelClientImplTest" -Dspring.profiles.active=dev test
```

Expected:

- Maven 环境可解析父 POM 时全部通过。
- 当前机器如果仍报 `aliyunmaven ... Permission denied: connect`，记录为构建依赖解析失败，并使用已有窄编译/JUnit 命令补充验证。

- [ ] **Step 2: 检查 diff**

Run:

```powershell
git diff --check
git status --short
```

Expected:

- `git diff --check` 无空白错误。
- 只剩用户/环境已有未跟踪文件，例如 `AGENTS.md`、`hs_err_pid34560.log`。

- [ ] **Step 3: 最终提交或确认已分任务提交**

如果前面每个任务已提交，则无需额外提交。若存在未提交实现文件：

```powershell
git add <changed-files>
git commit -m "fix(ocr): 完成目标化抽取流程"
```

- [ ] **Step 4: 最终回复**

最终回复包含：

- 已实现的行为。
- 关键文件。
- 测试命令和结果。
- Maven 若仍失败，说明失败在父 POM 下载。
- 生产测试 curl 示例。

---

## 自审

- Spec 覆盖：本计划覆盖新版 Excel 三元组、图片语义匹配放在同一次模型调用、String prompt 模板、目标规则限定、追溯记录和测试接口验证。
- 占位符扫描：本文没有未完成占位步骤；每个任务都有明确文件、测试、实现和提交命令。
- 类型一致性：沿用现有 `OcrExtractionRule`、`OcrExtractionRuleMatchItem`、`OcrTaskContext`、`OcrModelResult`、`OcrExamResultRecord` 类型，不新增数据库表字段。
