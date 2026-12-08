# 仁济 OCR 离线质检工具设计

## 背景

当前有一份 OCR 结果工作簿 `output.xlsx`，每行包含原始检查项信息、模型输出结果，以及对应的 Excel 内嵌图片。目标不是人工逐条复核，而是提供一个可重复执行的离线质检工具，自动抽样、自动判错、自动归因，帮助快速定位 OCR 结果中的结构性问题、规则问题和图文不一致问题。

第一版工具采用独立 Python 脚本实现，不接入线上服务，不写回数据库，不依赖 Spring Boot 运行链路。

## 目标

工具需要满足以下目标：

1. 从 `output.xlsx` 中提取记录、内嵌图片和模型输出字段。
2. 以图片为主实体建立 `image -> rows` 映射，避免同图多行重复质检。
3. 按检查项类型分组抽样，默认每类抽样 20 张图片，且支持配置。
4. 基于 OCR 规则、原始字段和轻量 OCR/关键词抽取，自动判断异常并生成错误原因。
5. 产出图片级报告、行级报告、汇总报告和异常样本快照。
6. 将执行时间控制在“样本级”而不是“全量级”，适合日常反复运行。

## 非目标

第一版不包含以下范围：

1. 不回写数据库。
2. 不接入线上接口或定时任务。
3. 不重跑多模态大模型。
4. 不提供前端页面。
5. 不建设长期监控系统。

## 输入

工具的输入由三部分组成：

1. `output.xlsx`
   OCR 结果工作簿，包含原始字段、模型输出和内嵌图片。
2. `renji-ocr-rules.json`
   路径：`src/main/resources/ocr/renji-ocr-rules.json`
   用于匹配检查项、识别图片类型和定义预期结果结构。
3. `ocr-validation-config.json`
   新增配置文件，用于定义抽样和质检策略，不与业务 OCR 规则混用。

## 核心设计

### 1. 主实体

质检主实体是“图片”而不是“行”。

原因如下：

1. 同一张图片可能关联多条记录，按行质检会重复计算。
2. 图片空白、图片挂错、图文类型不一致等问题，本质上都发生在图片层。
3. 先按图片得出结论，再映射回行，更适合后续生成明细报告。

系统中保留两个索引：

1. `row -> image`
2. `image -> rows`

其中 `image -> rows` 是核心索引。

### 2. 图片类型识别

图片类型识别优先复用 `renji-ocr-rules.json`。每条规则已具备以下信息：

1. `matchItems`
   描述该规则适用的 `DeptName / FeeItemName / ExamItemName`。
2. `imageName`
   描述该图片对应的报告类型。
3. `examItemName / category / expectedResult`
   描述该类型报告应提取的结果项和语义期望。

第一版按以下顺序确定图片类型：

1. 先用行上的 `DeptName + FeeItemName + ExamItemName` 匹配 `matchItems`。
2. 再按命中的规则集合中的 `imageName` 聚合，确定候选图片类型。
3. 如果同一图片关联多行，则优先使用出现次数最多的规则组合作为图片类型。
4. 如果完全找不到规则，标记为 `RULE_NOT_FOUND`。

### 3. 抽样策略

第一版只对样本执行质检，不全量处理所有图片。

#### 3.1 抽样单位

抽样单位是图片，不是行。

规则：

1. 同一图片只占一个抽样名额。
2. 样本选中后，图片关联的所有行都进入结果映射。

#### 3.2 抽样分组

按图片类型分组抽样，图片类型来自规则文件中的 `imageName` 和对应 `matchItems`。

#### 3.3 默认抽样策略

默认采用 `priority_then_random`：

1. 先抽高风险图片。
2. 不足样本数时，再随机补齐。

高风险优先级按以下顺序判定：

1. `Matched = 0`
2. `Confidence < threshold`
3. `ApplyStatus = NO_CHANGE`
4. `SummaryAction` 与结果字段存在明显冲突
5. 其他普通图片

#### 3.4 配置项

新增 `ocr-validation-config.json`，建议包含以下结构：

```json
{
  "defaultSampleSize": 20,
  "samplingStrategy": "priority_then_random",
  "confidenceThreshold": 0.95,
  "includeOnlyRowsWithEmbeddedImage": true,
  "deduplicateByImage": true,
  "typeOverrides": {
    "眼底检测": {
      "sampleSize": 20
    },
    "电子内镜检查": {
      "sampleSize": 20
    },
    "消化疾病研究所病理": {
      "sampleSize": 20
    }
  },
  "priorityRules": {
    "preferMatchedZero": true,
    "preferLowConfidence": true,
    "preferNoChange": true
  },
  "outputOptions": {
    "generateSampleCards": true,
    "exportJsonSummary": true
  }
}
```

`renji-ocr-rules.json` 只保留业务识别规则，不存放抽样数量等质检运行参数。

## 质检流程

### 1. 数据加载

读取 Excel 后，提取以下信息：

1. 所有行的基础字段。
2. 内嵌图片及其锚定行号。
3. `ParsedResultJson`、`MatchedRulesJson`、`BeforeSummary`、`AfterSummary`、`Matched`、`Confidence`、`SummaryAction`、`ApplyStatus` 等字段。

建立统一的数据模型：

1. `RowRecord`
2. `ImageRecord`
3. `ValidationContext`

### 2. 轻量 OCR

第一版不做完整图像理解，只做“质检关键词抽取”。

提取重点如下：

1. 模板类关键词
   如 `眼底照相报告单`、`电子内镜检查报告单`、`病理报告单`、`免疫荧光染色诊断报告单`、`基因检测`。
2. 结论类关键词
   如 `未见明显异常`、`阳性`、`阴性`、`正常范围内`。
3. 病理类关键词
   如 `病理诊断`、`镜下诊断`、`活动性`、`萎缩`、`肠化`。
4. 数值类关键词
   如 `+`、`++`、`1186`、`0.97` 等。

轻量 OCR 的输出不直接覆盖原始模型结果，只作为质检证据使用。

### 3. 自动判错

自动判错分为“硬错误”和“软错误”。

#### 3.1 硬错误

可直接判定的问题：

1. `IMAGE_MISSING`
   行记录存在图片引用，但 Excel 中没有对应内嵌图片。
2. `IMAGE_BLANK`
   图片为空白、近空白或无法提取有效内容。
3. `IMAGE_EXAM_MISMATCH`
   图片内容类型与检查项类型明显不一致。
4. `RULE_NOT_FOUND`
   该记录无法匹配到任何 OCR 规则。
5. `MATCH_EXPECTED_BUT_FAILED`
   图片存在明显有效结论，但最终未命中规则。
6. `SUMMARY_ACTION_CONFLICT`
   `SummaryAction` 与 `BeforeSummary / AfterSummary / ApplyStatus` 冲突。

#### 3.2 软错误

高风险但不做绝对判定的问题：

1. `LOW_CONFIDENCE`
2. `TEXT_RESULT_MISMATCH`
3. `MULTIROW_INCONSISTENT`
4. `RULE_PARTIAL_HIT`
5. `UNUSUAL_NO_CHANGE`

### 4. 错误原因归因

每条异常都输出以下信息：

1. `ErrorCodes`
   支持多值。
2. `ErrorReason`
   面向人工阅读的解释。
3. `EvidenceSummary`
   面向快速复核的证据摘要，例如：
   - 图片模板关键词
   - 轻量 OCR 提取结果
   - 原始 `Matched / Confidence / SummaryAction`
   - 规则文件中的预期 `imageName / examItemName`

## 输出设计

输出目录建议统一为：

`{用户传入的输出根目录}/validation-result/{执行时间戳}/`

### 1. 图片级报告

文件名建议：`image_validation.xlsx`

一张图片一条记录，字段包括：

1. `ImageId`
2. `ImageWorkbookPath`
3. `ImageUrl`
4. `ImageType`
5. `RelatedRowNumbers`
6. `DeptName`
7. `ExamItemName`
8. `RuleImageName`
9. `ValidationStatus`
10. `ErrorCodes`
11. `ErrorReason`
12. `EvidenceSummary`
13. `Matched`
14. `Confidence`
15. `ApplyStatus`
16. `BeforeSummary`
17. `AfterSummary`

### 2. 行级报告

文件名建议：`row_validation.xlsx`

在原始行基础上附加以下字段：

1. `ValidationStatus`
2. `ImageValidationStatus`
3. `ErrorCodes`
4. `ErrorReason`
5. `NeedReview`
6. `ReviewPriority`
7. `ImageGroupId`

### 3. 汇总报告

文件名建议：

1. `summary.json`
2. `summary.xlsx`

汇总内容包括：

1. 总图片数
2. 抽样图片数
3. 异常图片数
4. 各错误类型数量
5. 各检查项类型异常率
6. Top 异常检查项类型
7. Top 规则缺失项

### 4. 异常样本快照

目录建议：`samples/`

对异常样本生成带证据的快照图，包含：

1. 原图
2. 关联行号
3. 图片类型
4. 关键字段摘要
5. 错误原因

用于快速抽查，无需回到原始 Excel 手工定位。

## 脚本形态

第一版使用独立 Python 脚本工具，建议目录：

`scripts/ocr_validation/`

建议拆分为以下模块：

1. `main.py`
   命令行入口。
2. `excel_loader.py`
   负责读取 Excel、提取行和内嵌图片。
3. `rule_matcher.py`
   负责读取并匹配 `renji-ocr-rules.json`。
4. `sampler.py`
   负责按图片类型抽样。
5. `light_ocr.py`
   负责关键词抽取与模板识别。
6. `validators.py`
   负责错误判定与归因。
7. `report_writer.py`
   负责写出 Excel、JSON 和样本快照。

## 命令行接口

建议命令形式如下：

```bash
python scripts/ocr_validation/main.py \
  --excel "D:/documents/禾连资料/仁济/output/output.xlsx" \
  --rules "D:/project/idea/interface/src/main/resources/ocr/renji-ocr-rules.json" \
  --config "D:/project/idea/interface/src/main/resources/ocr/ocr-validation-config.json" \
  --output "D:/documents/禾连资料/仁济/output"
```

可选参数建议包含：

1. `--sample-size`
   覆盖默认抽样数。
2. `--types`
   仅处理指定图片类型。
3. `--rows`
   仅处理指定 Excel 行号。
4. `--skip-sample-cards`
   跳过异常样本快照生成。

## 第一版最小可交付范围

第一版必须交付以下能力：

1. 能从 Excel 建立 `image -> rows` 映射。
2. 能按图片类型抽样，默认每类 20，支持配置覆盖。
3. 能识别以下错误：
   - `IMAGE_MISSING`
   - `IMAGE_BLANK`
   - `IMAGE_EXAM_MISMATCH`
   - `RULE_NOT_FOUND`
   - `MATCH_EXPECTED_BUT_FAILED`
   - `TEXT_RESULT_MISMATCH`
   - `UNUSUAL_NO_CHANGE`
4. 能生成图片级报告、行级报告、汇总报告。
5. 能生成异常样本快照。

## 风险与后续扩展

### 风险

1. 某些报告模板 OCR 质量较差，轻量 OCR 证据可能不稳定。
2. `renji-ocr-rules.json` 中部分规则本身可能存在错配，需要通过质检结果反向修正规则。
3. 图片类型跨度较大时，通用关键词策略可能不够精准。

### 后续扩展

后续可按以下顺序增强：

1. 增加“图片模板分类器”，提升 `IMAGE_EXAM_MISMATCH` 准确率。
2. 为不同 `imageName` 增加专属校验器。
3. 增加全量模式和增量模式。
4. 增加数据库落表或管理页面。

## 验收标准

以下条件同时满足视为第一版可用：

1. 工具可在指定 Excel 上独立运行完成。
2. 每类检查项默认仅抽样 20 张图片，且可通过配置覆盖。
3. 报告中能明确看到图片级异常、行级映射和错误原因。
4. 对已知问题样本，至少能自动识别以下三类：
   - 空白图
   - 检查项与图片不一致
   - 有结论但未命中或未更新结果
