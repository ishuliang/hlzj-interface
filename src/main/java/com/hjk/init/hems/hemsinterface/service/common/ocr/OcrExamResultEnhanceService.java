package com.hjk.init.hems.hemsinterface.service.common.ocr;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.*;
import com.hjk.init.hems.hemsinterface.domain.tr.OcrExamResultRecord;
import com.hjk.init.hems.hemsinterface.service.SysConfigService;
import com.hjk.init.hems.hemsinterface.util.MD5Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class OcrExamResultEnhanceService {

    private static final double MIN_CONFIDENCE = 0.75D;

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
    @Value("${hems.ocr.max-images-per-patient:20}")
    private Integer maxImagesPerPatient;

    public List<PatientInfoRequest> enhance(List<PatientInfoRequest> patients) {
        OcrEnableStatus enableStatus = resolveEnableStatus();
        int patientCount = CollUtil.isEmpty(patients) ? 0 : patients.size();
        log.info("OCR增强入口，patientCount={}，enabled={}，switchValue={}，ruleVersionConfigured={}，modelNameConfigured={}，imageMode={}，maxImagesPerPatient={}",
                patientCount, enableStatus.enabled, enableStatus.switchValue,
                StrUtil.isNotBlank(ruleVersion), StrUtil.isNotBlank(modelName),
                imageMode, safeMaxImagesPerPatient());
        if (CollUtil.isEmpty(patients)) {
            log.warn("OCR增强跳过，reason=EMPTY_PATIENTS");
            return patients;
        }
        // 无论 OCR 开关是否开启，都先补齐空的收费项小结，避免入库丢失卫宁科室小结。
        for (PatientInfoRequest patient : patients) {
            inheritFeeItemSummaryFromDept(patient);
        }
        if (!enableStatus.enabled) {
            log.warn("OCR增强跳过，reason={}，switchValue={}，ruleVersionConfigured={}，modelNameConfigured={}",
                    enableStatus.disabledReason, enableStatus.switchValue,
                    StrUtil.isNotBlank(ruleVersion), StrUtil.isNotBlank(modelName));
            return patients;
        }
        for (PatientInfoRequest patient : patients) {
            try {
                enhancePatient(patient);
            } catch (Exception e) {
                log.error("OCR增强患者级处理失败，patientCode={}，reason={}",
                        patient == null ? null : patient.getPatientCode(), e.getClass().getSimpleName());
            }
        }
        return patients;
    }

    public List<OcrModelResult> enhanceForTest(PatientInfoRequest patient) {
        List<OcrExamResultRecord> records = enhanceForTestRecords(patient);
        List<OcrModelResult> results = new ArrayList<>();
        for (OcrExamResultRecord record : records) {
            if (StrUtil.isNotBlank(record.getParsedResultJson())) {
                results.add(JSON.parseObject(record.getParsedResultJson(), OcrModelResult.class));
            }
        }
        return results;
    }

    public List<OcrExamResultRecord> enhanceForTestRecords(PatientInfoRequest patient) {
        List<OcrExamResultRecord> records = new ArrayList<>();
        OcrEnableStatus enableStatus = resolveEnableStatus();
        log.info("OCR测试增强入口，patientCode={}，enabled={}，switchValue={}，ruleVersionConfigured={}，modelNameConfigured={}",
                patient == null ? null : patient.getPatientCode(), enableStatus.enabled, enableStatus.switchValue,
                StrUtil.isNotBlank(ruleVersion), StrUtil.isNotBlank(modelName));
        if (patient == null) {
            log.warn("OCR测试增强跳过，reason=EMPTY_PATIENT");
            return records;
        }
        if (!enableStatus.enabled) {
            log.warn("OCR测试增强跳过，reason={}，switchValue={}", enableStatus.disabledReason, enableStatus.switchValue);
            return records;
        }
        // 测试链路与正式链路一致：收费项小结为空时先继承科室小结。
        inheritFeeItemSummaryFromDept(patient);
        collectTestRecords(patient, records);
        return records;
    }

    private OcrEnableStatus resolveEnableStatus() {
        String enabled = sysConfigService.getConfigValue("ocrEnhanceEnabled");
        boolean switchOn = "1".equals(enabled) || "true".equalsIgnoreCase(enabled) || "开".equals(enabled);
        if (!switchOn) {
            return new OcrEnableStatus(false, enabled, "SWITCH_OFF");
        }
        if (StrUtil.isBlank(ruleVersion)) {
            return new OcrEnableStatus(false, enabled, "RULE_VERSION_EMPTY");
        }
        if (StrUtil.isBlank(modelName)) {
            return new OcrEnableStatus(false, enabled, "MODEL_NAME_EMPTY");
        }
        return new OcrEnableStatus(true, enabled, "ENABLED");
    }

    private PatientOcrStats enhancePatient(PatientInfoRequest patient) {
        PatientOcrStats stats = new PatientOcrStats();
        if (patient == null || CollUtil.isEmpty(patient.getDeptInfos())) {
            log.warn("OCR增强患者跳过，patientCode={}，reason=EMPTY_DEPT", patient == null ? null : patient.getPatientCode());
            return stats;
        }
        long start = System.currentTimeMillis();
        log.info("OCR增强患者开始，patientCode={}，deptCount={}", patient.getPatientCode(), patient.getDeptInfos().size());
        int handledImages = 0;
        for (DeptInfoRequest dept : patient.getDeptInfos()) {
            if (CollUtil.isEmpty(dept.getFeeItemInfos())) {
                continue;
            }
            for (FeeItemInfoRequest fee : dept.getFeeItemInfos()) {
                if (CollUtil.isEmpty(fee.getExamItemInfos())) {
                    continue;
                }
                // 快照迭代：merger.merge 可能向 fee.getExamItemInfos() 新增派生检查项，
                // 直接迭代原列表会触发 ConcurrentModificationException 导致该患者 OCR 增强整体失败。
                for (ExamItemInfoRequest exam : new ArrayList<>(fee.getExamItemInfos())) {
                    if (CollUtil.isEmpty(exam.getExamItemCheckUrls())) {
                        continue;
                    }
                    for (ExamItemCheckUrl image : exam.getExamItemCheckUrls()) {
                        log.info("examName:{},urlNum:{}", exam.getExamItemName(),exam.getExamItemCheckUrls().size());
                        List<OcrExtractionRule> candidates = findQualifiedRulesForImage(dept, fee, exam, image);
                        if (CollUtil.isEmpty(candidates)) {
                            continue;
                        }
                        if (handledImages >= safeMaxImagesPerPatient()) {
                            log.warn("OCR增强患者达到图片上限，patientCode={}，handledImages={}，maxImagesPerPatient={}",
                                    patient.getPatientCode(), handledImages, safeMaxImagesPerPatient());
                            log.info("OCR增强患者完成，patientCode={}，handledImages={}，appliedCount={}，noChangeCount={}，skippedCount={}，errorCount={}，elapsedMs={}",
                                    patient.getPatientCode(), stats.handledImages, stats.appliedCount, stats.noChangeCount,
                                    stats.skippedCount, stats.errorCount, System.currentTimeMillis() - start);
                            return stats;
                        }
                        // OCR是旁路增强能力，单张图片失败不能影响同报告其它图片和原始结果入库。
                        OcrExamResultRecord record = handleImage(patient, dept, fee, exam, image, candidates);
                        stats.add(record);
                        handledImages++;
                    }
                }
            }
        }
        log.info("OCR增强患者完成，patientCode={}，handledImages={}，appliedCount={}，noChangeCount={}，skippedCount={}，errorCount={}，elapsedMs={}",
                patient.getPatientCode(), stats.handledImages, stats.appliedCount, stats.noChangeCount,
                stats.skippedCount, stats.errorCount, System.currentTimeMillis() - start);
        return stats;
    }

    private void collectTestRecords(PatientInfoRequest patient, List<OcrExamResultRecord> records) {
        if (patient == null || CollUtil.isEmpty(patient.getDeptInfos())) {
            return;
        }
        for (DeptInfoRequest dept : patient.getDeptInfos()) {
            if (CollUtil.isEmpty(dept.getFeeItemInfos())) {
                continue;
            }
            for (FeeItemInfoRequest fee : dept.getFeeItemInfos()) {
                if (CollUtil.isEmpty(fee.getExamItemInfos())) {
                    continue;
                }
                // 快照迭代，与正式链路 enhancePatient 保持一致，避免迭代中新增派生检查项触发 ConcurrentModificationException。
                for (ExamItemInfoRequest exam : new ArrayList<>(fee.getExamItemInfos())) {
                    if (CollUtil.isEmpty(exam.getExamItemCheckUrls())) {
                        continue;
                    }
                    for (ExamItemCheckUrl image : exam.getExamItemCheckUrls()) {
                        OcrExamResultRecord record = handleImage(patient, dept, fee, exam, image);
                        records.add(record);
                    }
                }
            }
        }
    }

    private int safeMaxImagesPerPatient() {
        return maxImagesPerPatient == null || maxImagesPerPatient <= 0 ? 20 : maxImagesPerPatient;
    }

    private List<OcrExtractionRule> findQualifiedRulesForImage(DeptInfoRequest dept, FeeItemInfoRequest fee,
                                                               ExamItemInfoRequest exam, ExamItemCheckUrl image) {
        if (image == null || StrUtil.isBlank(image.getExamCheckFileUrl())) {
            log.debug("OCR增强候选图片跳过，reason=IMAGE_URL_EMPTY，deptName={}，feeItemName={}，examItemName={}",
                    dept.getDeptName(), fee.getFeeItemName(), exam.getExamItemName());
            return Collections.emptyList();
        }
        List<OcrExtractionRule> candidates = ruleService.findCandidates(
                dept.getDeptName(), fee.getFeeItemName(), exam.getExamItemName(),
                buildImageMatchText(image), ruleVersion);
        if (CollUtil.isEmpty(candidates)) {
            log.debug("OCR增强候选图片跳过，reason=NO_RULE，deptName={}，feeItemName={}，examItemName={}，imageName={}，imageUrl={}",
                    dept.getDeptName(), fee.getFeeItemName(), exam.getExamItemName(),
                    image.getExamCheckFileName(), image.getExamCheckFileUrl());
            return Collections.emptyList();
        }
        return candidates;
    }

    private OcrExamResultRecord handleImage(PatientInfoRequest patient, DeptInfoRequest dept, FeeItemInfoRequest fee,
                                            ExamItemInfoRequest exam, ExamItemCheckUrl image) {
        return handleImage(patient, dept, fee, exam, image, null);
    }

    private OcrExamResultRecord handleImage(PatientInfoRequest patient, DeptInfoRequest dept, FeeItemInfoRequest fee,
                                            ExamItemInfoRequest exam, ExamItemCheckUrl image,
                                            List<OcrExtractionRule> qualifiedCandidates) {
        long start = System.currentTimeMillis();
        OcrExamResultRecord record = baseRecord(patient, dept, fee, exam, image);
        try {
            log.info("OCR增强单图开始，patientCode={}，deptName={}，feeItemName={}，examItemName={}，imageName={}，imageUrl={}",
                    patient.getPatientCode(), dept.getDeptName(), fee.getFeeItemName(), exam.getExamItemName(),
                    image == null ? null : image.getExamCheckFileName(),
                    image == null ? null : image.getExamCheckFileUrl());
            // 先处理坏图片输入，保证后续规则匹配、模型调用只面对有效URL。
            if (image == null || StrUtil.isBlank(image.getExamCheckFileUrl())) {
                log.warn("OCR增强单图跳过，reason=IMAGE_URL_EMPTY，patientCode={}，deptName={}，feeItemName={}，examItemName={}",
                        patient.getPatientCode(), dept.getDeptName(), fee.getFeeItemName(), exam.getExamItemName());
                record.setApplyStatus(OcrApplyStatus.SKIPPED_IMAGE_FAILED.name());
                return record;
            }

            // 规则筛选尽量在本地完成，减少不相关图片进入大模型带来的误抽取。
            List<OcrExtractionRule> candidates = qualifiedCandidates == null
                    ? ruleService.findCandidates(dept.getDeptName(), fee.getFeeItemName(), exam.getExamItemName(),
                    buildImageMatchText(image), ruleVersion)
                    : qualifiedCandidates;
            record.setCandidateRulesJson(JSON.toJSONString(sanitizeRulesForTrace(candidates)));
            int candidateRuleCount = CollUtil.isEmpty(candidates) ? 0 : candidates.size();
            log.info("OCR增强规则命中，patientCode={}，deptName={}，feeItemName={}，examItemName={}，imageName={}，candidateRuleCount={}",
                    patient.getPatientCode(), dept.getDeptName(), fee.getFeeItemName(), exam.getExamItemName(),
                    image.getExamCheckFileName(), candidateRuleCount);
            if (CollUtil.isEmpty(candidates)) {
                log.warn("OCR增强单图跳过，reason=NO_RULE，patientCode={}，deptName={}，feeItemName={}，examItemName={}，imageUrl={}",
                        patient.getPatientCode(), dept.getDeptName(), fee.getFeeItemName(), exam.getExamItemName(),
                        image.getExamCheckFileUrl());
                record.setApplyStatus(OcrApplyStatus.SKIPPED_NO_RULE.name());
                return record;
            }

            OcrImagePayload payload = imagePayloadService.fromUrl(
                    image.getExamCheckFileUrl(), imageMode, maxImageBytes == null ? 0L : maxImageBytes);
            if (payload == null || StrUtil.isBlank(payload.getImageUrl())) {
                log.warn("OCR增强单图跳过，reason=IMAGE_PAYLOAD_EMPTY，patientCode={}，imageMode={}，imageUrl={}",
                        patient.getPatientCode(), imageMode, image.getExamCheckFileUrl());
                record.setApplyStatus(OcrApplyStatus.SKIPPED_IMAGE_FAILED.name());
                return record;
            }
            log.info("OCR增强图片载荷完成，patientCode={}，imageMode={}，mimeType={}，bytes={}，imageUrl={}",
                    patient.getPatientCode(), imageMode, payload.getMimeType(), payload.getBytes(), image.getExamCheckFileUrl());

            OcrTaskContext context = new OcrTaskContext();
            context.setPatientCode(patient.getPatientCode());
            context.setDeptInfo(dept);
            context.setFeeItemInfo(fee);
            context.setImage(image);
            context.setCandidateRules(candidates);

            // prompt和请求上下文分开记录：前者仅存hash，后者保留脱敏后的追溯信息。
            String prompt = promptBuilder.build(context);
            record.setPromptHash(MD5Util.getMD5(prompt));
            record.setRequestContextJson(JSON.toJSONString(sanitizedContext(patient, dept, fee, exam, image, candidates)));
            log.info("OCR增强Prompt完成，patientCode={}，promptHash={}，candidateRuleCount={}",
                    patient.getPatientCode(), record.getPromptHash(), candidateRuleCount);

            OcrModelRequest request = new OcrModelRequest();
            request.setPrompt(prompt);
            request.setImageUrl(payload.getImageUrl());
            request.setModelName(modelName);
            request.setMaxTokens(maxTokens);

            OcrModelResult result = modelClient.extract(request);
            record.setParsedResultJson(JSON.toJSONString(result));
            record.setMatched(Boolean.TRUE.equals(result.getMatched()) ? 1 : 0);
            record.setConfidence(result.getConfidence());
            record.setMatchedRulesJson(JSON.toJSONString(result.getMatchedRules()));
            record.setRawResponseJson(JSON.toJSONString(result));
            if (result.getSummaryMerge() != null) {
                record.setSummaryAction(result.getSummaryMerge().getAction());
            }
            int matchedRuleCount = result.getMatchedRules() == null ? 0 : result.getMatchedRules().size();
            int extractedExamItemCount = result.getExamItems() == null ? 0 : result.getExamItems().size();
            log.info("OCR增强模型结果，patientCode={}，matched={}，confidence={}，matchedRuleCount={}，examItemCount={}，summaryAction={}",
                    patient.getPatientCode(), result.getMatched(), result.getConfidence(), matchedRuleCount,
                    extractedExamItemCount, record.getSummaryAction());

            if (!Boolean.TRUE.equals(result.getMatched())) {
                log.warn("OCR增强单图未匹配，patientCode={}，imageUrl={}，matched=false，confidence={}",
                        patient.getPatientCode(), image.getExamCheckFileUrl(), result.getConfidence());
                record.setApplyStatus(OcrApplyStatus.NO_CHANGE.name());
                return record;
            }

            if (result.getConfidence() != null && result.getConfidence() < MIN_CONFIDENCE) {
                log.warn("OCR增强单图低置信度跳过，patientCode={}，imageUrl={}，confidence={}，minConfidence={}",
                        patient.getPatientCode(), image.getExamCheckFileUrl(), result.getConfidence(), MIN_CONFIDENCE);
                record.setApplyStatus(OcrApplyStatus.SKIPPED_LOW_CONFIDENCE.name());
                return record;
            }

            // 合并只写回当前BO，后续仍沿用原有importPatientResult入库链路。
            boolean changed = merger.merge(dept, fee, result);
            record.setAfterSummary(fee.getSummary());
            record.setAfterExamItemJson(JSON.toJSONString(fee.getExamItemInfos()));
            record.setApplyStatus(changed ? OcrApplyStatus.APPLIED.name() : OcrApplyStatus.NO_CHANGE.name());
            log.info("OCR增强合并完成，patientCode={}，deptName={}，feeItemName={}，examItemName={}，changed={}，applyStatus={}",
                    patient.getPatientCode(), dept.getDeptName(), fee.getFeeItemName(), exam.getExamItemName(),
                    changed, record.getApplyStatus());
        } catch (Exception e) {
            log.error("OCR增强处理失败，patientCode={}，deptName={}，feeItemName={}，examItemName={}，imageUrl={}，reason={}",
                    patient.getPatientCode(), dept.getDeptName(), fee.getFeeItemName(), exam.getExamItemName(),
                    image == null ? null : image.getExamCheckFileUrl(), e.getClass().getSimpleName());
            record.setApplyStatus(OcrApplyStatus.SKIPPED_MODEL_FAILED.name());
            record.setErrorCode(e.getClass().getSimpleName());
            record.setErrorMessage(e.getMessage());
        } finally {
            save(record, start);
            log.info("OCR增强单图完成，patientCode={}，deptName={}，feeItemName={}，examItemName={}，imageUrl={}，applyStatus={}，matched={}，confidence={}，elapsedMs={}",
                    patient.getPatientCode(), dept.getDeptName(), fee.getFeeItemName(), exam.getExamItemName(),
                    image == null ? null : image.getExamCheckFileUrl(), record.getApplyStatus(),
                    record.getMatched(), record.getConfidence(), record.getElapsedMs());
        }
        return record;
    }

    private Map<String, Object> sanitizedContext(PatientInfoRequest patient, DeptInfoRequest dept, FeeItemInfoRequest fee,
                                                 ExamItemInfoRequest exam, ExamItemCheckUrl image,
                                                 List<OcrExtractionRule> candidates) {
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("patientCode", patient.getPatientCode());
        context.put("idPatient", patient.getPatientId());
        context.put("deptCode", dept.getDeptCode());
        context.put("deptName", dept.getDeptName());
        context.put("feeItemCode", fee.getFeeItemCode());
        context.put("feeItemName", fee.getFeeItemName());
        context.put("examItemId", exam.getExamItemId());
        context.put("idPatientExamItem", exam.getIdPatientExamItem());
        context.put("examItemName", exam.getExamItemName());
        context.put("imageName", image == null ? null : image.getExamCheckFileName());
        context.put("imageUrl", image == null ? null : image.getExamCheckFileUrl());
        context.put("targetImageNames", targetImageNames(candidates));
        context.put("candidateRules", sanitizeRulesForTrace(candidates));
        return context;
    }

    private List<Map<String, Object>> sanitizeRulesForTrace(List<OcrExtractionRule> candidates) {
        List<Map<String, Object>> rules = new ArrayList<>();
        if (CollUtil.isEmpty(candidates)) {
            return rules;
        }
        for (OcrExtractionRule candidate : candidates) {
            if (candidate == null) {
                continue;
            }
            Map<String, Object> rule = new LinkedHashMap<>();
            rule.put("matchItems", candidate.getMatchItems());
            rule.put("imageName", candidate.getImageName());
            rule.put("examItemName", candidate.getExamItemName());
            rule.put("category", candidate.getCategory());
            rule.put("unit", candidate.getUnit());
            rule.put("referenceRange", candidate.getReferenceRange());
            rules.add(rule);
        }
        return rules;
    }

    private List<String> targetImageNames(List<OcrExtractionRule> candidates) {
        List<String> imageNames = new ArrayList<>();
        if (CollUtil.isEmpty(candidates)) {
            return imageNames;
        }
        for (OcrExtractionRule candidate : candidates) {
            if (candidate == null || StrUtil.isBlank(candidate.getImageName())) {
                continue;
            }
            if (!imageNames.contains(candidate.getImageName())) {
                imageNames.add(candidate.getImageName());
            }
        }
        return imageNames;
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
        record.setImageUrl(image == null ? null : image.getExamCheckFileUrl());
        record.setImageType(image == null ? null : image.getExamCheckFileType());
        record.setRuleVersion(ruleVersion);
        record.setModelName(modelName);
        record.setBeforeSummary(fee.getSummary());
        record.setBeforeExamItemJson(JSON.toJSONString(fee.getExamItemInfos()));
        return record;
    }

    /**
     * 收费项小结为空时继承科室小结，保证 OCR 合并与入库都有收费项级小结可写。
     */
    private void inheritFeeItemSummaryFromDept(PatientInfoRequest patient) {
        if (patient == null || CollUtil.isEmpty(patient.getDeptInfos())) {
            return;
        }
        int inheritedCount = 0;
        for (DeptInfoRequest dept : patient.getDeptInfos()) {
            if (dept == null || CollUtil.isEmpty(dept.getFeeItemInfos()) || StrUtil.isBlank(dept.getSummary())) {
                continue;
            }
            for (FeeItemInfoRequest fee : dept.getFeeItemInfos()) {
                if (fee == null || StrUtil.isNotBlank(fee.getSummary())) {
                    continue;
                }
                fee.setSummary(dept.getSummary());
                inheritedCount++;
            }
        }
        if (inheritedCount > 0) {
            log.info("OCR增强前收费项小结继承科室小结完成，patientCode={}，inheritedCount={}",
                    patient.getPatientCode(), inheritedCount);
        }
    }

    private String buildImageMatchText(ExamItemCheckUrl image) {
        if (image == null) {
            return "";
        }
        StringBuilder matchText = new StringBuilder();
        if (StrUtil.isNotBlank(image.getExamCheckFileName())) {
            matchText.append(image.getExamCheckFileName()).append(' ');
        }
        if (StrUtil.isNotBlank(image.getExamCheckFileUrl())) {
            matchText.append(image.getExamCheckFileUrl()).append(' ')
                    .append(extractFileName(image.getExamCheckFileUrl()));
        }
        return matchText.toString();
    }

    private String extractFileName(String url) {
        if (StrUtil.isBlank(url)) {
            return "";
        }
        String withoutQuery = url;
        int queryIndex = withoutQuery.indexOf('?');
        if (queryIndex >= 0) {
            withoutQuery = withoutQuery.substring(0, queryIndex);
        }
        int slashIndex = withoutQuery.lastIndexOf('/');
        return slashIndex >= 0 ? withoutQuery.substring(slashIndex + 1) : withoutQuery;
    }

    private void save(OcrExamResultRecord record, long start) {
        record.setElapsedMs(System.currentTimeMillis() - start);
        record.setCreateTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        recordService.save(record);
    }

    private static class OcrEnableStatus {
        private final boolean enabled;
        private final String switchValue;
        private final String disabledReason;

        private OcrEnableStatus(boolean enabled, String switchValue, String disabledReason) {
            this.enabled = enabled;
            this.switchValue = switchValue;
            this.disabledReason = disabledReason;
        }
    }

    private static class PatientOcrStats {
        private int handledImages;
        private int appliedCount;
        private int noChangeCount;
        private int skippedCount;
        private int errorCount;

        private void add(OcrExamResultRecord record) {
            handledImages++;
            if (record == null || StrUtil.isBlank(record.getApplyStatus())) {
                errorCount++;
                return;
            }
            if (OcrApplyStatus.APPLIED.name().equals(record.getApplyStatus())) {
                appliedCount++;
                return;
            }
            if (OcrApplyStatus.NO_CHANGE.name().equals(record.getApplyStatus())) {
                noChangeCount++;
                return;
            }
            if (record.getApplyStatus().startsWith("SKIPPED_")) {
                skippedCount++;
                return;
            }
            errorCount++;
        }
    }
}
