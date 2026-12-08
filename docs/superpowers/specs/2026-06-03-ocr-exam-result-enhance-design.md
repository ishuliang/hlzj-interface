# OCR体检结果增强设计方案

## 背景

本项目通过 `PatientExamResultDataEntry#execute(Integer)` 拉取第三方体检数据。现有主流程会从 `wj` 数据库查询结构化检查数据和结论数据，组装为 `PatientInfoRequest`、`DeptInfoRequest`、`FeeItemInfoRequest`、`ExamItemInfoRequest` 等 BO，然后通过既有导入逻辑写入 HEMS 主库 `tr`。

现在部分第三方检查结果不是结构化字段，而是以图片报告形式提供。第一批需要提取的范围来自 `D:\helian\智能主检标准化\仁济\OCR提取范围.xlsx`。本方案目标是在不破坏现有导入链路的前提下，从图片中提取目标内容，合并回现有 BO，再复用原导入逻辑落库。

## 目标

- 新增通用 OCR 增强能力，处理图片形式的检查结果。
- OCR 能力由 `SysConfig` 总开关控制。不同医院连接各自数据库，因此开关值按医院独立生效。
- OCR 规则匹配采用语义匹配，不使用简单字符串等值匹配。
- 提取结果在数据库导入前合并到现有 BO。
- 科室小结最终需要包含所有已知检查问题，并避免重复堆叠。
- 每次 OCR 尝试都写入追溯记录，便于排查问题。
- OCR 失败不阻塞原体检数据导入。
- 实现阶段必须遵循 TDD：先红灯测试，再绿灯实现，最后重构。

## 非目标

- 首版不做 OCR 结果人工复核页面。
- 首版不做运行时编辑 OCR 规则。
- 首版不引入异步队列、后台重试任务或多模型兜底链路。
- 首版不做 OCR 结果缓存。
- 首版不根据模型结果自动创建当前 BO 中不存在的检查项。
- 首版不绕过现有 `importPatientResult` 流程直接更新体检结果表。

## 现有流程

当前 `execute(Integer)` 主流程如下：

1. 查询可拉取结果的体检编号。
2. 从 `wj` 数据库查询检查结果数据。
3. 从 `wj` 数据库查询结论数据。
4. 通过 `handleResultExamDataByFeeItem(...)` 组装 `List<PatientInfoRequest>`。
5. 遍历体检人，调用 `importPatientResult(...)` 导入数据库。

OCR 增强插入点应放在 BO 组装后、导入前：

```java
List<PatientInfoRequest> patientInfoRequests =
        handleResultExamDataByFeeItem(examDataList, conclusionDataList);
patientInfoRequests = ocrExamResultEnhanceService.enhance(patientInfoRequests);
```

`PatientExamResultDataEntry` 只负责注入并调用增强服务。规则加载、提示词构建、模型调用、结果合并、OCR 记录写入都放到独立服务中，避免继续扩大这个核心类的职责。

## 阶段全览

1. 设计确认
   确认同步内联增强、语义匹配、多图片和多检查项处理、小结合并规则、OCR 追溯记录、失败不阻塞等核心设计。

2. 设计规格文档
   将确认后的设计写入本文档。

3. 设计规格自审
   检查是否存在遗漏、歧义、矛盾、不可测试要求、隐私泄露或范围漂移。

4. 用户审阅
   用户审阅并确认设计规格后，才进入实现计划阶段。

5. 实现计划
   在设计规格通过后，拆分详细实现计划，明确每一步先写哪些测试，再写哪些实现。

6. TDD 实施
   每个模块按红灯、绿灯、重构推进。

7. 集成验证
   验证开关关闭、开关开启、BO 增强、OCR 记录、失败不阻塞等关键路径。

## 架构设计

新增通用 OCR 组件，建议放在：

`com.hjk.init.hems.hemsinterface.service.common.ocr`

### `OcrExamResultEnhanceService`

OCR 增强主服务。接收 `List<PatientInfoRequest>`，判断 OCR 能力开关，遍历 BO 树，组织 OCR 任务上下文，调用规则匹配、图片适配、模型提取、结果合并，并写入 OCR 追溯记录。

### `OcrExtractionRuleService`

负责加载 OCR 提取规则。初版将 `OCR提取范围.xlsx` 转换为项目资源中的版本化 JSON 文件，例如：

`src/main/resources/ocr/renji-ocr-rules.json`

生产环境不依赖本地 Excel 路径，规则随代码版本管理，并通过 `rule-version` 追溯。

### `OcrPromptBuilder`

根据当前科室、收费项、检查项、图片和候选规则构建多模态提示词。提示词必须明确 JSON 返回契约，并且不能包含姓名、身份证、手机号、API key 等不必要的隐私或敏感信息。

### `MultimodalModelClient`

封装兼容 OpenAI 格式的 `/v1/chat/completions` 调用。模型 URL、模型名称、API key、超时、max tokens 等从 `application-{profile}.yml` 读取。客户端负责处理 HTTP 失败、超时、空响应、JSON 解析失败等情况，并且不能打印或持久化密钥。

### `OcrResultMerger`

负责把模型返回结果合并回当前 BO 树。核心职责包括检查结果追加、单位和参考范围填充、科室小结 `KEEP`/`APPEND`/`REPLACE` 执行、文本去重、多图片聚合、多检查项映射。

### `OcrExamResultRecordService`

负责写入 OCR 追溯记录到 `tr` 数据库。记录写入失败只打日志，不阻塞主导入流程。

## 配置设计

`SysConfig` 表中只维护总开关：

- `ocrEnhanceEnabled`
  `1` 或 `true` 表示启用 OCR 增强，其他值都视为关闭。

其余模型和环境参数放在配置文件中。测试环境使用 `dev` 配置；生产环境使用各医院部署时修改后的 `prod` 配置。由于生产 profile 名称可能都叫 `prod`，不能依赖 profile 名称判断医院，应通过部署配置和当前数据库中的 `SysConfig` 开关共同决定是否启用 OCR。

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

OCR 执行条件：

- 当前医院数据库中的 `SysConfig.ocrEnhanceEnabled` 开启；
- 当前配置文件中存在完整的 `hems.ocr.*` 模型参数和规则版本。

如果模型 URL、模型名称、API key 或规则版本缺失，则跳过 OCR，原导入流程继续执行。

## 提取规则

首版使用从 `OCR提取范围.xlsx` 转换出的版本化 JSON 规则文件。每条规则建议包含：

- `imageName`：图片或报告名称；
- `examItemName`：目标检查项名称；
- `category`：识别要素类别；
- `expectedResult`：示例或目标结果；
- `unit`：单位；
- `referenceRange`：标准范围。

示例：

```json
{
  "imageName": "肝脏瞬时弹性硬度值及脂肪变检测",
  "examItemName": "CAP值",
  "category": "检查结果",
  "expectedResult": "247",
  "unit": "dB/m",
  "referenceRange": ""
}
```

匹配流程采用“本地候选缩小 + 模型语义确认”：

1. 本地宽松匹配缩小候选
   对科室名、收费项名、检查项名、图片 URL 或图片名称，与规则中的 `imageName`、`examItemName` 做归一化匹配。归一化包括去空格、去括号差异、符号差异、大小写差异和常见噪声。

2. 模型语义确认
   将候选规则和图片一起传给多模态模型，由模型判断图片实际对应哪些规则，并返回 `matchedRules`。

3. 满足条件才应用
   只有模型返回 `matched=true`、命中规则且置信度达标时，才合并结果。

如果没有候选规则，则记录 `SKIPPED_NO_RULE`，不调用模型。

## 图片处理

第三方图片来自 `ExamItemCheckUrl.examCheckFileUrl`，实际是 HTTP 链接。模型调用需要适配两种模式：

- `base64`：服务端先下载图片，再构造成 `data:image/jpeg;base64,...`；
- `url`：直接把原 HTTP 链接传给 `image_url.url`。

默认推荐 `base64`，因为模型服务不一定能访问内网 HTTP 链接。

图片下载失败、响应不是图片、图片超过 `max-image-bytes` 时，只跳过当前图片并写追溯记录，不影响其他图片和原导入流程。

首版按“每张图片独立调用模型”实现，原因是：

- 单张图片失败不会影响其他图片；
- 追溯记录更精确；
- 更容易定位哪张图片识别错误。

## 多图片与多检查项处理

一个检查项可能有多张图片。原则是：该检查项的 `examItemValue` 必须包含所有图片中提取到的有效内容。

合并规则：

- 原 `examItemValue` 为空：写入 OCR 提取内容；
- 原 `examItemValue` 已覆盖 OCR 内容：不重复追加；
- 原 `examItemValue` 有内容但缺失 OCR 内容：追加缺失内容；
- 多张图片提取到多个内容：聚合、去重后追加。

一个图片也可能对应多个检查项。模型允许在同一次图片识别中返回多个 `examItems`。合并器在当前收费项的 `examItemInfos` 中查找对应检查项：

- 能语义匹配到已有检查项：合并到该检查项；
- 找不到已有检查项：不新增检查项，记录 warning 和 `NO_CHANGE`。

`unit` 和 `rangeValue` 采用保守策略：

- 现有字段为空时才填充；
- 现有字段非空时，首版不覆盖，除非后续有明确规则允许覆盖。

## 科室小结合并

以下类别提取结果参与科室小结合并：

- `检查结论`
- `临床意义`
- `疾病名称`
- `诊断`

小结是否追加或替换交给模型做语义判断，代码不维护“未见明显异常、阴性、正常范围”等关键词列表。

模型返回三种动作：

- `KEEP`：现有小结已经覆盖 OCR 内容，不处理；
- `APPEND`：现有小结有价值，但缺少 OCR 识别内容，需要追加；
- `REPLACE`：现有小结是正常类、阴性类或明显不完整，而 OCR 识别到明确异常或诊断内容，需要替换。

代码只做受限执行：

- 未知 action 不改小结；
- `APPEND` 必须有非空 `appendText`；
- `REPLACE` 必须有非空 `mergedSummary`；
- 执行前做一次简单精确去重，避免完全重复追加。

最终目标是科室小结包含所有已知检查问题，同时避免机械重复。

## 模型请求契约

模型调用使用兼容 OpenAI 格式的对话补全接口：

- `model`：配置的模型名称；
- `messages[0].content`：文本提示词 + 一张图片；
- `stream`：`false`；
- `max_tokens`：配置的 token 上限。

提示词要求模型：

- 只返回 JSON；
- 只提取图片中真实可见内容；
- 不编造图片中不存在的值或医学结论；
- 基于候选规则做语义匹配；
- 保留中文医学原文；
- 图片不可读或不匹配候选规则时返回 `matched=false`；
- 对科室小结做语义覆盖判断，并返回合并动作。

期望 JSON：

```json
{
  "matched": true,
  "confidence": 0.92,
  "matchedRules": [
    {
      "imageName": "骨密度检测",
      "examItemName": "T值",
      "category": "检查结论/检查结果"
    }
  ],
  "examItems": [
    {
      "examItemName": "T值",
      "resultValue": "-1.7",
      "unit": "",
      "referenceRange": "",
      "diagnosisText": "骨量减少，请注意预防。",
      "confidence": 0.9
    }
  ],
  "summaryMerge": {
    "action": "REPLACE",
    "appendText": "",
    "mergedSummary": "骨量减少，请注意预防。",
    "reason": "原科室小结未覆盖图片中的异常结论"
  },
  "warnings": []
}
```

低置信度结果只记录不应用。初始建议阈值为 `0.75`。

## OCR 追溯记录

新增 `tr` 库表和对应实体、Mapper、Service，例如 `OcrExamResultRecord`。

建议字段：

- 患者与层级：
  `patientCode`、`deptCode`、`deptName`、`feeItemCode`、`feeItemName`、`examItemCode`、`examItemName`
- 图片信息：
  `imageUrl`、`imageType`
- 规则信息：
  `ruleVersion`、`candidateRulesJson`、`matchedRulesJson`
- 模型信息：
  `modelName`、`promptHash`、`requestContextJson`、`rawResponseJson`、`parsedResultJson`
- 合并前后：
  `beforeExamItemJson`、`afterExamItemJson`、`beforeSummary`、`afterSummary`
- 执行动作：
  `matched`、`confidence`、`summaryAction`、`applyStatus`
- 异常信息：
  `errorCode`、`errorMessage`
- 耗时与时间：
  `elapsedMs`、`createTime`

`applyStatus` 建议取值：

- `SKIPPED_NO_RULE`
- `SKIPPED_IMAGE_FAILED`
- `SKIPPED_MODEL_FAILED`
- `SKIPPED_PARSE_FAILED`
- `SKIPPED_LOW_CONFIDENCE`
- `NO_CHANGE`
- `APPLIED`

全局开关关闭时，不建议对每张图片写记录，避免制造大量噪音；只记录患者级日志即可。

追溯记录不能保存 API key，也不能保存图片 base64。记录图片 URL、上下文、候选规则、模型响应和合并前后状态，保证后续能定位问题来源。

## 失败处理

OCR 增强是非阻塞增强层：

- 模型超时或 HTTP 失败不阻塞体检数据导入；
- JSON 解析失败不阻塞体检数据导入；
- OCR 记录写入失败不阻塞体检数据导入；
- 图片下载失败只影响当前图片；
- 同一体检人的某张图片失败，不影响其他图片。

即使 OCR 完全跳过，原结构化数据和图片记录仍按现有流程导入。

## 幂等设计

同步任务可能重复执行，因此 OCR 增强必须避免重复追加：

- 检查项结果追加前做文本归一化和去重；
- 科室小结由模型判断语义覆盖，代码再做简单精确去重保护；
- 实际数据库写入仍通过现有 `importPatientResult` 完成；
- OCR 增强后的 BO 参与现有稳定 MD5 计算，确保有意义的 OCR 变更能触发更新。

OCR 追溯记录允许保留多次尝试记录，这是为了审计和排查模型表现变化。

## 隐私与日志

- 不向模型传姓名、身份证、手机号等不必要个人信息；
- 可以传患者编号，用于追溯；
- 不记录或持久化 API key；
- 不持久化图片 base64；
- 日志只记录患者编号、科室、收费项、检查项、图片 URL、状态和耗时等必要信息。

## TDD 计划

实现必须遵循红灯、绿灯、重构。

### 1. 规则服务

红灯测试：

- 能按规则版本加载规则；
- 能通过宽松匹配找到候选规则；
- 能处理 `T 值` 与 `T值` 这类空格和符号差异；
- 无关上下文返回空候选；
- 候选规则按相关性排序。

绿灯实现：

- 新增规则 BO；
- 实现 JSON 规则加载；
- 实现归一化和候选评分。

重构：

- 如有必要，抽取文本归一化工具方法。

### 2. 结果合并器

红灯测试：

- 空 `examItemValue` 能被填充；
- 已有 `examItemValue` 能追加缺失 OCR 内容；
- 已覆盖内容不会重复追加；
- 多张图片结果能聚合到同一检查项；
- 一张图片结果能更新多个已有检查项；
- 模型返回的检查项在当前收费项下找不到时，不新增检查项；
- 科室小结 `KEEP`、`APPEND`、`REPLACE` 执行正确；
- 低置信度不修改 BO。

绿灯实现：

- 新增模型返回和合并结果 BO；
- 实现保守字段填充和文本追加；
- 实现小结动作执行。

重构：

- 保持检查项匹配和字段合并职责分离。

### 3. 提示词构建器

红灯测试：

- 提示词包含科室、收费项、检查项、当前小结和候选规则；
- 提示词包含 JSON 返回契约；
- 提示词不包含姓名、身份证、手机号、API key；
- 提示词明确要求只返回 JSON。

绿灯实现：

- 使用固定基础模板 + 当前任务上下文构建提示词。

### 4. 模型客户端

红灯测试：

- 能构造合法的兼容 OpenAI 格式请求 JSON；
- 能解析成功响应；
- 能处理非 200 响应；
- 能处理超时或 IO 异常；
- 能处理空响应；
- 能处理非 JSON 响应；
- 如实现可行，能处理 markdown 包裹 JSON 的响应。

绿灯实现：

- 复用现有 HTTP 依赖；
- 如现有工具不足，补充 JSON body、header、timeout 支持。

### 5. OCR 增强服务

红灯测试：

- 开关关闭时不调用规则服务和模型客户端；
- 当前医院数据库中的 OCR 能力开关关闭时跳过 OCR；
- 模型参数或规则版本配置缺失时跳过 OCR；
- 无候选规则时写 `SKIPPED_NO_RULE`；
- 图片失败时写 `SKIPPED_IMAGE_FAILED`；
- OCR 成功时合并 BO 并写 `APPLIED`；
- 模型失败时写失败状态且 BO 不变；
- 多图片、多返回检查项场景能正确处理。

绿灯实现：

- 串联配置检查、BO 遍历、图片适配、模型调用、结果合并和记录写入。

### 6. `PatientExamResultDataEntry` 集成点

红灯测试：

- OCR 开启时，增强服务在 BO 构建后、导入前调用；
- OCR 关闭时，不调用增强服务；
- OCR 返回未变化 BO 时，原导入行为保持不变。

绿灯实现：

- 注入 OCR 增强服务；
- 在主流程增加一个调用点。

## 验证命令

运行测试时按项目要求指定配置环境。OCR 相关测试默认使用测试环境 `dev`：

```bash
mvn test -Dspring.profiles.active=dev
```

开发过程中优先跑聚焦测试：

```bash
mvn test -Dtest=OcrResultMergerTest -Dspring.profiles.active=dev
mvn test -Dtest=OcrExamResultEnhanceServiceTest -Dspring.profiles.active=dev
```

完成前需要运行相关 OCR 测试，并在项目状态允许时运行更完整的 Maven 测试。

## 首版实施范围

首版涉及文件和区域：

- `domain/bo/ocr/*`
- `domain/tr/OcrExamResultRecord.java`
- `mapper/tr/OcrExamResultRecordMapper.java`
- `service/common/ocr/*`
- `src/main/resources/ocr/renji-ocr-rules.json`
- `application-dev.yml` 和生产部署时各医院修改后的 `application-prod.yml` 中的 `hems.ocr.*`
- `PatientExamResultDataEntry.java` 调用点
- 上述服务对应的 JUnit/Mockito 测试

实现时应保持 `PatientExamResultDataEntry` 的改动最小，不做无关重构。
