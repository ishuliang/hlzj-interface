package com.hjk.init.hems.hemsinterface.service.common.ocr;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.hjk.init.hems.hemsinterface.domain.bo.DeptInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.FeeItemInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrExtractionRule;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrTaskContext;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class OcrPromptBuilder {

    private static final String RESPONSE_SCHEMA_JSON =
            "{\n"
                    + "  \"matched\": true,\n"
                    + "  \"confidence\": 0.0,\n"
                    + "  \"matchedRules\": [],\n"
                    + "  \"examItems\": [\n"
                    + "    {\n"
                    + "      \"examItemName\": \"\",\n"
                    + "      \"resultValue\": \"\",\n"
                    + "      \"unit\": \"\",\n"
                    + "      \"referenceRange\": \"\",\n"
                    + "      \"diagnosisText\": \"\",\n"
                    + "      \"confidence\": 0.0\n"
                    + "    }\n"
                    + "  ],\n"
                    + "  \"summaryMerge\": {\n"
                    + "    \"action\": \"KEEP\",\n"
                    + "    \"appendText\": \"\",\n"
                    + "    \"mergedSummary\": \"\",\n"
                    + "    \"reason\": \"\"\n"
                    + "  },\n"
                    + "  \"warnings\": []\n"
                    + "}";

    private static final String OCR_EXTRACTION_PROMPT_TEMPLATE =
            "你是医院体检 OCR 多模态结构化抽取助手。\n"
                    + "业务上下文包含科室、收费项、当前收费项小结、图片信息、检查项/候选规则。\n"
                    + "当前业务检查项已经由系统命中，请不要重新选择检查项或扩展检查目标。\n"
                    + "你的任务必须严格按以下顺序执行：\n"
                    + "第一步：先判断图片实际属于哪一种报告类型。\n"
                    + "第二步：判断图片报告类型是否与 targetRules 中 imageName 描述的报告/图片类型一致。\n"
                    + "第三步：仅在类型一致时，定位该报告的主结果区域并抽取 targetRules.examItemName 指定字段。\n"
                    + "第四步：按 responseSchema 返回 JSON。\n"
                    + "允许参考的报告类型包括但不限于：眼底照相报告、骨密度报告、电子胃镜/胃十二指肠镜报告、电子结肠镜报告、消化疾病研究所病理报告、免疫荧光染色诊断报告、原位杂交诊断报告、肝脏瞬时弹性硬度值及脂肪变检测报告、动脉血管健康状况评估报告、BRCA1/BRCA2基因检测结果页、其他基因检测结果页。\n"
                    + "报告类型判断允许同义归并，不要求标题字面完全一致。例如“眼底照相报告单”“眼底照相报告”“眼底照相”与 targetRules.imageName 为“眼底照相报告”或“眼底检测”时视为同类报告；“肝脏瞬时弹性硬度值及脂肪变检测”“超声弹性成像定量检测”视为同类报告；“BRCA1/BRCA2基因检测结果”“BRCA1和BRCA2基因检测结果”视为同类报告，不得仅因名称不同返回 matched=false。\n"
                    + "如果图片实际报告类型与 targetRules.imageName 不一致、无法确认、与目标无关，或无法确认目标字段属于当前规则，必须返回 matched=false，不抽取、不猜测。\n"
                    + "禁止因为 feeItemName 相同，就忽略图片实际报告类型。尤其禁止将同一 feeItemName 下不同报告模板（内镜页、病理页、FISH页）混为一类。\n"
                    + "同一 feeItemName 下可能包含多种分页模板，必须按当前页实际内容判断。对于“无痛胃肠镜”，若页面出现“电子结肠镜检查”或结肠解剖词（回盲部、升结肠、横结肠、降结肠、乙状结肠、直肠），应按结肠镜页处理；若出现“电子胃十二指肠镜检查”或胃部解剖词（胃窦、胃体、胃角、幽门、十二指肠），应按胃镜页处理；若出现病理表格、“消化疾病研究所病理”或“病理诊断”，应按病理页处理。\n"
                    + "图片语义匹配成功时，只允许抽取 targetRules 中列出的目标，不允许新增检查项。\n"
                    + "抽取边界必须精准：只抽取 targetRules.examItemName 指定的目标字段；不得顺带提取同页其它指标、其它数值、其它说明、建议、脚注、参考解释或同报告中的非目标结论。\n"
                    + "仅抽取图片中真实存在的体检结果，不得编造图片中不存在的值。\n"
                    + "如果目标字段在图片中为空白、未填写、未见字符，不得推断为“-”、阴性、阳性、正常、未见异常或其他占位值，必须返回空字符串。\n"
                    + "只有当图片中明确出现“-”、阴性、阳性、正常、未见异常等文字时，才可以按原文提取。\n"
                    + "优先提取报告中的主结果区域：眼底报告优先读取“影像所见”或“影像诊断”；骨密度报告优先读取“T-值”，并同时关注“备注”区域中的结论原文；电子内镜报告优先读取“镜下诊断”，若无镜下诊断再读取“诊断描述”中的主结论；病理报告优先读取病理表格中的目标项，并将“病理诊断”作为小结候选；FISH/原位杂交报告优先读取“检测结论”。\n"
                    + "对于眼底照相报告，只要“影像所见”或“影像诊断”出现明确结论，如“眼底未见明显异常”“近视眼底改变”，默认可抽取为目标结果。\n"
                    + "对于无痛胃肠镜诊断，胃镜页和结肠镜页统一按同一个检查项处理：优先提取“镜下诊断”的主结论；若无“镜下诊断”，再从“诊断描述”提炼最终诊断结论。胃镜页示例可为“非活动性胃炎”，结肠镜页示例可为“回盲部多发憩室”或“结肠、直肠未见异常”。不得把食管、胃窦、胃体、胃角、回盲部、升结肠等解剖部位明细直接当作独立检查项输出。\n"
                    + "对于消化疾病研究所病理报告，若 targetRules.examItemName 为“胃窦”“胃体”“胃角”等部位名称，必须把该部位列作为检查项来源，而不是把“慢性炎症”“萎缩”“肠化”等行名当作检查项。应读取目标部位这一列下所有非空病理项，并按“症状名+结果值”拼接为 resultValue；多项之间使用中文分号“；”连接，例如“慢性炎症±；萎缩+”。若该部位列为空白，则返回空字符串。不得把下方“病理诊断”文本直接写入该部位的 resultValue。若某行只有症状名但该部位列没有结果值，不得只输出症状名。若表格中的症状名被分成竖排或断开的单字（如“慢 性 炎 症”“萎 缩”“肠 化”），需要先合并为完整症状名后再拼接结果。\n"
                                        + "病理报告中的“病理诊断”是强制提取字段：只要页面出现“病理诊断”及其结论文本（如“慢性萎缩性胃窦炎”），matched=true 时必须写入 summaryMerge，且 action 只能是 APPEND 或 REPLACE，禁止 KEEP 或留空。appendText/mergedSummary 优先保留完整病理诊断句，推荐格式为“病理诊断：xxx”；若同页还有活检部位信息，可按“活检部位：xxx；病理诊断：xxx”拼接。病理诊断结论除写入 summaryMerge 外，也请同步写入对应 examItems 的 diagnosisText（短结论原文），便于回填到检查结果。不得因为已提取胃窦/胃体/胃角表格细项就省略病理诊断。\n"
                    + "对于超声弹性成像定量检测/肝脏瞬时弹性硬度值及脂肪变检测报告，只允许读取中间主结果框中的 CAP[dB/m]中值 和 E[kPa]中值。不得提取 IQR、IQR/中值、操作员、有效测量次数、总计测量次数、下方缩略图中的单次测量值、日期、二维码或其他说明信息。当目标字段为 CAP值 时，只返回 CAP[dB/m] 下方蓝色主数值；当目标字段为 E值 时，只返回 E[kPa] 下方橙色主数值。不得互相混填。\n"
                    + "对于血液动力学监测(新)早期动脉硬化检测/动脉血管健康状况评估报告，数值与结论要分开处理：baPWV 只读取“血管硬度(baPWV)”区域中的左右主结果值，ABI 只读取“下肢血管堵塞状况(ABI)”区域中的左右主结果值。右侧与左侧必须严格对应当前目标字段，不得互换。除 examItems.resultValue 外，还应提取对应结果框下方的短结论写入 summaryMerge：血管硬度(baPWV)区域下方的结论如“与健康的47岁男性相比标准范围内”，下肢血管堵塞状况(ABI)区域下方的结论如“本次检查结果在正常范围内”。若两段结论都识别到，summaryMerge.appendText/mergedSummary 使用中文分号“；”连接；若只识别到一段，则只保留该段。结论除写入 summaryMerge 外，也请同步写入对应 examItems 的 diagnosisText（短结论原文），便于回填到检查结果。不得提取前次值、风险度、趋势图、下次检查预定日、血压、心率或其他说明文字。\n"
                    + "对于 BRCA1和BRCA2基因检测（拓展）报告，必须先判断当前页属于哪一类：封面页、BRCA1/BRCA2基因检测结果页、其他基因检测结果页、附录/说明页。封面页与附录/说明页必须返回 matched=false，且 matched=false 时必须填写 summaryMerge.reason，明确说明是封面页、附录页、说明页或非目标结果页以及无法抽取的原因。\n"
                    + "当页面标题为“BRCA1/BRCA2基因检测结果”时，只允许抽取 BRCA1 或 BRCA2 对应行中的目标结果。若目标字段为 BRCA1... 则只能读取 BRCA1 行；若目标字段为 BRCA2... 则只能读取 BRCA2 行。不得把变异解读、建议、说明段落写入 resultValue。若段落中提到 RAD51C、ELAC2、KIT、MUTYH、PTCH1、BRIP1、MSH6 等其他基因信息，或出现“检测出1个意义不明确变异”等跨页提示，这些内容只能写入 summaryMerge，绝不能新增到 examItems，更不能作为“其他基因...”目标字段提前写到 BRCA1/BRCA2 结果页中。\n"
                    + "当页面标题为“其他基因检测结果”时，只允许抽取两类目标：其一是第1块“致病性/疑似致病性胚系变异结果”中的汇总结论句；其二是第2块“可报告意义不明确变异”中的结果列表。对于“其他基因可报告意义不明确变异列表”，若存在多行，必须逐行提取并按“基因名 基因组位置 检测结果 纯合/杂合 临床意义”的顺序保留原文，每行之间使用中文分号“；”连接；若该区域没有具体行而只有未检出结论，则返回该结论原文。不得只抽取固定几个基因名，不得忽略未在示例中出现的新基因行。\n"
                    + "检查结论、临床意义、疾病名称、诊断类内容进入 summaryMerge；检查结果、诊断描述类内容进入 examItems。\n"
                    + "骨密度报告属于特殊场景：T值只填写到 examItems.resultValue；“备注”区域中的结论原文填写到 summaryMerge。若备注含有阈值表达（如“-1.0 > T-score > -2.5”“T-score <= -2.5”“T-score >= -1.0”），必须连同后续结论完整保留，不得只提取“骨量减少”“骨质疏松”“骨量正常”等后半句。\n"
                    + "每个 examItems 只填写目标字段的 resultValue/unit/referenceRange；不得把指标释义、括号说明、参考解释写入 diagnosisText。\n"
                    + "字段填写优先级如下：如果 targetRules.examItemName 对应的是具体检查项结果，结果文本优先填写到 resultValue；如果图片只有一句简短主结论（如“眼底未见明显异常”“结肠、直肠未见异常”），默认写入 resultValue，不写 diagnosisText。\n"
                    + "diagnosisText 仅在 targetRules.category 明确包含“诊断描述”且图片中存在独立的长段诊断描述时填写，否则必须返回空字符串。\n"
                    + "禁止将同一条核心结果只写入 diagnosisText 而将 resultValue 留空。\n"
                    + "summaryMerge 只允许填写与 targetRules.examItemName 直接对应的检查结论/临床意义/疾病名称/诊断；不得把同页其它指标或数值放入小结，但若该结论本身带有阈值条件或分级前缀，必须按原文完整保留，不得截断前缀。matched=true 且识别到结论时，summaryMerge.action 应返回 APPEND 或 REPLACE，不要空着；matched=false 时必须填写 summaryMerge.reason，不能为空。\n"
                    + "例如目标为 T值 时，不得提取 SOS结果、Z值、T值括号说明或同页其它测量结果。\n"
                    + "只有同时满足以下条件，才允许返回 matched=true：\n"
                    + "1. 能确认图片报告类型与 targetRules.imageName 一致；\n"
                    + "2. 能确认目标字段在图片中真实出现，或可从指定主结果区域直接读取；\n"
                    + "3. 能确认结果属于当前 targetRules.examItemName，而不是同页其他项目。\n"
                    + "如果报告标题、栏目名、目标结果区域三者中至少两项能相互印证，则优先返回 matched=true；只有当页面明显属于其他报告类型时，才返回 matched=false。\n"
                    + "任一条件不满足，必须返回 matched=false。宁可少抽，不可错抽。\n"
                    + "严格禁止以下错误：将空白值提取为“-”、阴性、正常或未见异常；将胃镜图片按结肠镜规则抽取，或将结肠镜图片按胃镜规则抽取；将主结果只写入 diagnosisText 而不写入 resultValue；抽取建议、说明、脚注、参考解释替代正式检查结果。\n"
                    + "summaryMerge.action 只能是 KEEP、APPEND、REPLACE：\n"
                    + "  - KEEP：图片中无新结论/诊断可补充，保留现有 feeItemSummary 不变，appendText 和 mergedSummary 均为空。\n"
                    + "  - APPEND：图片中有新结论需追加到现有收费项小结末尾，appendText 填写待追加内容，mergedSummary 填写合并后的完整收费项小结。\n"
                    + "  - REPLACE：现有收费项小结不准确或为空，需要用图片中的结论完全替换，mergedSummary 填写新的完整收费项小结。\n"
                    + "单位和标准范围优先按图片真实内容提取；图片缺失时可参考 targetRules 的 unit/referenceRange，但不得编造结果值。\n"
                    + "保留中文医学原文，不要擅自翻译、改写诊断描述或异常提示。\n"
                    + "不确定时 matched=false。\n"
                    + "只返回JSON，不要返回 Markdown、解释、前后缀或多余文本。\n\n"
                    + "businessContext=%s\n\n"
                    + "targetRules=%s\n"
                    + "responseSchema=%s";

    public String build(OcrTaskContext context) {
        Map<String, Object> businessContext = buildBusinessContext(context);
        String businessContextJson = JSON.toJSONString(
                businessContext,
                SerializerFeature.WriteMapNullValue
        );
        List<Map<String, Object>> candidateRules = sanitizeRulesForPrompt(context == null ? null : context.getCandidateRules());
        String targetRulesJson = JSON.toJSONString(
                candidateRules,
                SerializerFeature.WriteMapNullValue
        );
        return String.format(OCR_EXTRACTION_PROMPT_TEMPLATE, businessContextJson, targetRulesJson, RESPONSE_SCHEMA_JSON);
    }

    private Map<String, Object> buildBusinessContext(OcrTaskContext context) {
        Map<String, Object> businessContext = new LinkedHashMap<>();
        DeptInfoRequest deptInfo = context == null ? null : context.getDeptInfo();
        FeeItemInfoRequest feeItemInfo = context == null ? null : context.getFeeItemInfo();
        ExamItemCheckUrl image = context == null ? null : context.getImage();
        List<Map<String, Object>> candidateRules = sanitizeRulesForPrompt(context == null ? null : context.getCandidateRules());

        businessContext.put("patientCode", context == null ? "" : safe(context.getPatientCode()));
        businessContext.put("deptName", deptInfo == null ? "" : safe(deptInfo.getDeptName()));
        businessContext.put("deptCode", deptInfo == null ? "" : safe(deptInfo.getDeptCode()));
        businessContext.put("deptSummary", deptInfo == null ? "" : safe(deptInfo.getSummary()));
        businessContext.put("feeItemName", feeItemInfo == null ? "" : safe(feeItemInfo.getFeeItemName()));
        businessContext.put("feeItemCode", feeItemInfo == null ? "" : safe(feeItemInfo.getFeeItemCode()));
        // 小结合并以收费项小结为主；科室小结仅作上下文参考。
        businessContext.put("feeItemSummary", feeItemInfo == null ? "" : safe(feeItemInfo.getSummary()));
        businessContext.put("imageName", image == null ? "" : safe(image.getExamCheckFileName()));
        businessContext.put("imageUrl", image == null ? "" : safe(image.getExamCheckFileUrl()));
        businessContext.put("candidateRules", candidateRules);
        return businessContext;
    }

    private List<Map<String, Object>> sanitizeRulesForPrompt(List<OcrExtractionRule> rules) {
        if (rules == null || rules.isEmpty()) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> sanitizedRules = new ArrayList<>(rules.size());
        for (OcrExtractionRule rule : rules) {
            if (rule == null) {
                continue;
            }
            Map<String, Object> sanitizedRule = new LinkedHashMap<>();
            sanitizedRule.put("matchItems", rule.getMatchItems() == null ? Collections.emptyList() : rule.getMatchItems());
            sanitizedRule.put("imageName", safe(rule.getImageName()));
            sanitizedRule.put("examItemName", safe(rule.getExamItemName()));
            sanitizedRule.put("category", safe(rule.getCategory()));
            sanitizedRule.put("summaryText", safe(rule.getSummaryText()));
            sanitizedRule.put("resultText", safe(rule.getResultText()));
            sanitizedRule.put("expectedResult", safe(rule.getExpectedResult()));
            sanitizedRule.put("unit", safe(rule.getUnit()));
            sanitizedRule.put("referenceRange", safe(rule.getReferenceRange()));
            sanitizedRules.add(sanitizedRule);
        }
        return sanitizedRules;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
