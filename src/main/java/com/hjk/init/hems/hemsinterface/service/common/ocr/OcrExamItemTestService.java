package com.hjk.init.hems.hemsinterface.service.common.ocr;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrModelResult;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrSingleExamItemTestRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrSingleExamItemTestResponse;
import com.hjk.init.hems.hemsinterface.domain.tr.OcrExamResultRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@Slf4j
public class OcrExamItemTestService {

    @Resource
    private OcrExamResultEnhanceService ocrExamResultEnhanceService;

    public OcrSingleExamItemTestResponse execute(OcrSingleExamItemTestRequest request) {
        long start = System.currentTimeMillis();
        log.info("OCR单项测试入口，deptName={}，feeItemName={}，examItemName={}，imageCount={}，deptSummaryPresent={}",
                request.getDeptName(), request.getFeeItemName(), request.getExamItemName(),
                request.getImageUrls() == null ? 0 : request.getImageUrls().size(),
                StrUtil.isNotBlank(request.getDeptSummary()));
        PatientInfoRequest patientInfoRequest = buildPatientInfoRequest(request);
        log.info("OCR单项测试BO构造完成，patientCode={}，deptCount={}，feeCount={}，examItemCount={}，imageCount={}",
                patientInfoRequest.getPatientCode(),
                patientInfoRequest.getDeptInfos() == null ? 0 : patientInfoRequest.getDeptInfos().size(),
                patientInfoRequest.getDeptInfos().get(0).getFeeItemInfos() == null
                        ? 0 : patientInfoRequest.getDeptInfos().get(0).getFeeItemInfos().size(),
                patientInfoRequest.getDeptInfos().get(0).getFeeItemInfos().get(0).getExamItemInfos() == null
                        ? 0 : patientInfoRequest.getDeptInfos().get(0).getFeeItemInfos().get(0).getExamItemInfos().size(),
                patientInfoRequest.getDeptInfos().get(0).getFeeItemInfos().get(0).getExamItemInfos().get(0).getExamItemCheckUrls() == null
                        ? 0 : patientInfoRequest.getDeptInfos().get(0).getFeeItemInfos().get(0).getExamItemInfos().get(0).getExamItemCheckUrls().size());
        List<OcrExamResultRecord> traceRecords = ocrExamResultEnhanceService.enhanceForTestRecords(patientInfoRequest);

        DeptInfoRequest deptInfo = patientInfoRequest.getDeptInfos().get(0);
        FeeItemInfoRequest feeItemInfo = deptInfo.getFeeItemInfos().get(0);
        ExamItemInfoRequest examItemInfo = feeItemInfo.getExamItemInfos().get(0);

        OcrSingleExamItemTestResponse response = new OcrSingleExamItemTestResponse();
        response.setRequest(request);
        response.setIdPatient(request.getIdPatient());
        response.setPatientCode(patientInfoRequest.getPatientCode());
        response.setIdPatientExamItem(examItemInfo.getIdPatientExamItem());
        response.setDeptInfo(deptInfo);
        response.setFeeItemInfo(feeItemInfo);
        response.setExamItemInfo(examItemInfo);
        response.setDeptName(deptInfo.getDeptName());
        response.setDeptSummary(deptInfo.getSummary());
        response.setFeeItemName(feeItemInfo.getFeeItemName());
        response.setExamItemName(examItemInfo.getExamItemName());
        response.setExamItemValue(examItemInfo.getExamItemValue());
        response.setExamItemUnit(examItemInfo.getUnit());
        response.setExamItemRange(examItemInfo.getRangeValue());
        response.setExtractResults(parseExtractResults(traceRecords));
        response.setTraceRecords(traceRecords);
        logTraceRecords(traceRecords);
        log.info("OCR单项测试完成，deptName={}，feeItemName={}，examItemName={}，traceCount={}，extractResultCount={}，examItemValuePresent={}，deptSummaryChanged={}，elapsedMs={}",
                response.getDeptName(), response.getFeeItemName(), response.getExamItemName(),
                traceRecords == null ? 0 : traceRecords.size(),
                response.getExtractResults() == null ? 0 : response.getExtractResults().size(),
                StrUtil.isNotBlank(response.getExamItemValue()),
                !safeEquals(request.getDeptSummary(), response.getDeptSummary()),
                System.currentTimeMillis() - start);
        return response;
    }

    private List<OcrModelResult> parseExtractResults(List<OcrExamResultRecord> traceRecords) {
        List<OcrModelResult> results = new ArrayList<>();
        if (CollUtil.isEmpty(traceRecords)) {
            return results;
        }
        for (OcrExamResultRecord record : traceRecords) {
            if (StrUtil.isNotBlank(record.getParsedResultJson())) {
                results.add(JSON.parseObject(record.getParsedResultJson(), OcrModelResult.class));
            }
        }
        return results;
    }

    private PatientInfoRequest buildPatientInfoRequest(OcrSingleExamItemTestRequest request) {
        ExamItemInfoRequest examItemInfo = new ExamItemInfoRequest();
        examItemInfo.setExamItemId(resolveExamItemId(request));
        examItemInfo.setExamItemName(request.getExamItemName());
        examItemInfo.setExamItemValue(request.getExamItemValue());
        examItemInfo.setIdPatientExamItem(request.getIdPatientExamItem());
        examItemInfo.setExamItemCheckUrls(buildImageUrls(request.getImageUrls()));

        FeeItemInfoRequest feeItemInfo = new FeeItemInfoRequest();
        feeItemInfo.setFeeItemCode("OCR_TEST_FEE_ITEM");
        feeItemInfo.setFeeItemName(request.getFeeItemName());
        // 测试场景与卫宁一致：收费项小结初始可为空，由 OCR 增强前继承科室小结。
        feeItemInfo.setExamItemInfos(Collections.singletonList(examItemInfo));

        DeptInfoRequest deptInfo = new DeptInfoRequest();
        deptInfo.setDeptCode("OCR_TEST_DEPT");
        deptInfo.setDeptName(request.getDeptName());
        deptInfo.setSummary(request.getDeptSummary());
        deptInfo.setFeeItemInfos(Collections.singletonList(feeItemInfo));

        PatientInfoRequest patientInfoRequest = new PatientInfoRequest();
        patientInfoRequest.setPatientCode(resolvePatientCode(request));
        if (request.getIdPatient() != null) {
            patientInfoRequest.setPatientId(String.valueOf(request.getIdPatient()));
        }
        patientInfoRequest.setDeptInfos(Collections.singletonList(deptInfo));
        return patientInfoRequest;
    }

    private String resolvePatientCode(OcrSingleExamItemTestRequest request) {
        if (StrUtil.isNotBlank(request.getPatientCode())) {
            return request.getPatientCode();
        }
        if (request.getIdPatient() != null) {
            return String.valueOf(request.getIdPatient());
        }
        return "OCR_TEST_PATIENT";
    }

    private String resolveExamItemId(OcrSingleExamItemTestRequest request) {
        if (request.getIdPatientExamItem() != null) {
            return String.valueOf(request.getIdPatientExamItem());
        }
        return "OCR_TEST_EXAM_ITEM";
    }

    private List<ExamItemCheckUrl> buildImageUrls(List<String> imageUrls) {
        if (CollUtil.isEmpty(imageUrls)) {
            return Collections.emptyList();
        }
        List<ExamItemCheckUrl> checkUrls = new ArrayList<>();
        for (String imageUrl : imageUrls) {
            ExamItemCheckUrl checkUrl = new ExamItemCheckUrl();
            checkUrl.setExamCheckFileUrl(imageUrl);
            checkUrl.setExamCheckFileName(extractFileName(imageUrl));
            checkUrl.setExamCheckFileType("4");
            checkUrls.add(checkUrl);
            log.debug("OCR单项测试图片构造，imageUrl={}，fileName={}", imageUrl, checkUrl.getExamCheckFileName());
        }
        return checkUrls;
    }

    private String extractFileName(String imageUrl) {
        if (imageUrl == null) {
            return null;
        }
        String withoutQuery = imageUrl;
        int queryIndex = withoutQuery.indexOf('?');
        if (queryIndex >= 0) {
            withoutQuery = withoutQuery.substring(0, queryIndex);
        }
        int slashIndex = withoutQuery.lastIndexOf('/');
        return slashIndex >= 0 ? withoutQuery.substring(slashIndex + 1) : withoutQuery;
    }

    private void logTraceRecords(List<OcrExamResultRecord> traceRecords) {
        if (CollUtil.isEmpty(traceRecords)) {
            log.warn("OCR单项测试无追溯记录");
            return;
        }
        for (int i = 0; i < traceRecords.size(); i++) {
            OcrExamResultRecord record = traceRecords.get(i);
            log.info("OCR单项测试traceStatus，index={}，applyStatus={}，matched={}，confidence={}，elapsedMs={}，errorCode={}",
                    i, record.getApplyStatus(), record.getMatched(), record.getConfidence(),
                    record.getElapsedMs(), record.getErrorCode());
        }
    }

    private boolean safeEquals(String left, String right) {
        if (left == null) {
            return right == null;
        }
        return left.equals(right);
    }
}
