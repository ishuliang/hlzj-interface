package com.hjk.init.hems.hemsinterface.service.weining.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.exceptions.ExceptionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdcardUtil;
import jcifs.CIFSContext;
import jcifs.context.SingletonContext;
import jcifs.smb.NtlmPasswordAuthenticator;
import jcifs.smb.SmbFile;
import jcifs.smb.SmbFileInputStream;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.*;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.PatientExamResultRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.weining.QueryReportNoRequestParam;
import com.hjk.init.hems.hemsinterface.domain.dto.CalendarDataSyncRecordDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.Operate;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;
import com.hjk.init.hems.hemsinterface.enums.PushReportStatusEnum;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import com.hjk.init.hems.hemsinterface.service.SysConfigService;
import com.hjk.init.hems.hemsinterface.service.common.ocr.OcrExamResultEnhanceService;
import com.hjk.init.hems.hemsinterface.service.weining.DictDataService;
import com.hjk.init.hems.hemsinterface.service.weining.ExamDataService;
import com.hjk.init.hems.hemsinterface.util.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author zlp
 * @description
 * @since 2026/2/28
 */
@Slf4j
@Service("weiningExamDataService")
public class ExamDataServiceImpl implements ExamDataService {


    @Resource
    private VocapatientconclusionMapper vocapatientconclusionMapper;
    @Resource
    private DictUserMapper dictUserMapper;
    @Resource
    private VocapatientMapper vocapatientMapper;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private DictExamItemMapper dictExamItemMapper;
    @Resource
    private VocaPatientDepartMapper vocaPatientDepartMapper;
    @Resource
    private VocaPatientExamItemMapper vocaPatientExamItemMapper;
    @Resource
    private VocaPatientFeeItemMapper vocaPatientFeeItemMapper;
    @Resource
    private VocaPatientExtendMapper vocaPatientExtendMapper;
    @Resource
    private DictDepartMapper dictdepartMapper;
    @Resource
    private DictFeeItemMapper dictFeeItemMapper;
    @Resource
    private DictFeeExamMapper dictFeeExamMapper;

    @Resource
    private VocaPatientExamItemPictureMapper vocaPatientExamItemPictureMapper;
    @Resource
    private VocaPatientExamItemSignMapper vocaPatientExamItemSignMapper;
    @Resource
    private VocaPatientExamItemPictureConvertMapper vocaPatientExamItemPictureConvertMapper;
    @Resource
    private RedisUtil redisUtil;
    @Resource
    private SysCodeTypeMapper sysCodeTypeMapper;
    @Resource
    private DictConclusionMapper dictConclusionMapper;
    @Resource
    private CalendarDataSyncRecordMapper calendarDataSyncRecordMapper;
    @Resource
    private PrintTemplateConfigMapper printTemplateConfigMapper;
    @Resource
    private DictDataService dictDataService;
    @Resource
    private HttpRequestUtil httpRequestUtil;
    @Resource
    private WeiningApiProperties weiningApiProperties;
    @Resource
    private SysConfigService sysConfigService;
    @Resource
    private OcrExamResultEnhanceService ocrExamResultEnhanceService;


    // 操作人信息
    Integer operateId = -2;
    @Value("${hospital.operateName:主检系统}")
    String operateName;
    @Value("${spring.hospital:helian}")
    String springHospital;


    /**
     * redis init item
     */
    private static final String VERIFY_ITEM = "verify_report";
    /**
     * 过期时间
     */
    private static final Integer EXPIRE_TIME = 60 * 60 * 24 * 30 * 3;
    /**
     * 文件名
     */
    private static final String SYNC_CAL_DATA_FILENAME = "/app/shundelogs/syncCalendarDataRecord.json";
    /**
     * 固定角色id 默认医生
     */
    private static final Integer ROLE_ID = 10;
    /**
     * 默认密码 111111
     */
    private static final String defaultPassword = "111111";
    private static final String localDir = "/data/helianHome/staticfiles";
    public static final String DICT_VOCAPATIENT_STATE_INIT = "0";

    /**
     * saveSmb URL转换缓存，避免同一次请求中重复处理相同的UNC路径
     * key=原始UNC路径，value=转换后的HTTP URL
     */
    private static final Map<String, String> SMB_URL_CACHE = new ConcurrentHashMap<>();
    private static final Object PEOPLE_TYPE_LOCK = new Object();
    private static final String REPORT_IMPORT_LOCK_KEY_PREFIX = "weining:report:import:";
    private static final int REPORT_IMPORT_LOCK_EXPIRE_SECONDS = 600;
    private static final String WEINING_FORCE_END_NOTE_MARKER = "[WEINING_FORCE_END]";
    private static final Map<Integer, String> numStrMap = ImmutableMap.<Integer, String>builder()
            .put(1, "一、")
            .put(2, "二、")
            .put(3, "三、").build();


    @Override
    public void syncPatientByCodes(Integer state, List<String> patientCode) {
        if (CollUtil.isEmpty(patientCode)){
            return;
        }

        for (List<String> patientCodes : ListUtil.split(patientCode, 10)) {

            Integer pageNum = 1;
            Integer pageSize = 20;
            QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
            queryPatientCodeRequest.setPageNum(pageNum);
            queryPatientCodeRequest.setPageSize(pageSize);
            queryPatientCodeRequest.setStartTime("");
            queryPatientCodeRequest.setEndTime("");
            queryPatientCodeRequest.setState(state);// 状态：1=分科完成、2=总检完成，3-总审完成
            queryPatientCodeRequest.setPatientCodes(patientCodes);
            PatientInfoDataResponse patientInfoDataResponse = getPatientInfoRequestList(queryPatientCodeRequest);
            if (patientInfoDataResponse == null || CollUtil.isEmpty(patientInfoDataResponse.getRows())) {
                continue;
            }
            dictDataService.syncHospitalCodeDict(patientInfoDataResponse.getRows());
            // 保存检查结果
            List<PatientInfoRequest> patientInfoRequests = enhancePatientRequestsForOcr(
                    patientInfoDataResponse.getRows(), "weining.syncPatientByCodes");
            for (PatientInfoRequest patientInfoRequest : patientInfoRequests) {
                try {
                    patientInfoRequest.setStatus(String.valueOf(state));// 状态：1=分科完成、2=总检完成，3-总审完成
                    importPatientExamData(patientInfoRequest);
                } catch (Exception e) {
                    log.info("体检号：{}导入异常", patientInfoRequest.getPatientCode());
                    log.error("", e);
                }
            }
            // 一批报告同步完成，清空SMB URL缓存
            SMB_URL_CACHE.clear();
        }
    }

    private List<PatientInfoRequest> enhancePatientRequestsForOcr(List<PatientInfoRequest> patientInfoRequests, String source) {
        int patientCount = CollUtil.isEmpty(patientInfoRequests) ? 0 : patientInfoRequests.size();
        log.info("卫宁OCR增强准备，source={}，patientCount={}", source, patientCount);
        try {
            // 1. 先将UNC路径转换为可访问的HTTP URL（saveSmb内部有缓存去重）
            for (PatientInfoRequest patient : patientInfoRequests) {
                convertImageUrlsForOcr(patient);
            }
            log.info("卫宁OCR图片URL转换完成，缓存大小={}，source={}", SMB_URL_CACHE.size(), source);

            // 2. 再执行OCR增强
            List<PatientInfoRequest> enhancedPatientInfoRequests = ocrExamResultEnhanceService.enhance(patientInfoRequests);
            return enhancedPatientInfoRequests == null ? patientInfoRequests : enhancedPatientInfoRequests;
        } catch (Exception e) {
            // OCR只增强已拉取BO，失败时继续按原始数据入库，避免影响整批报告同步。
            log.error("OCR增强失败，继续使用卫宁原始体检结果数据，source={}，patientCount={}，reason={}",
                    source, patientCount, e.getClass().getSimpleName(), e);
            return patientInfoRequests;
        }
    }

    /**
     * 将患者数据中的图片UNC路径转换为可访问的HTTP URL
     * saveSmb方法内部已有缓存机制，相同URL不会重复处理
     *
     * @param patient 患者数据
     */
    private void convertImageUrlsForOcr(PatientInfoRequest patient) {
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
                for (ExamItemInfoRequest exam : fee.getExamItemInfos()) {
                    if (CollUtil.isEmpty(exam.getExamItemCheckUrls())) {
                        continue;
                    }
                    for (ExamItemCheckUrl image : exam.getExamItemCheckUrls()) {
                        String originalUrl = image.getExamCheckFileUrl();
                        if (StrUtil.isBlank(originalUrl)) {
                            continue;
                        }
                        String httpUrl = saveSmb(originalUrl);
                        if (StrUtil.isNotBlank(httpUrl)) {
                            image.setExamCheckFileUrl(httpUrl);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void syncPatientData(Integer state, Boolean isFilterByPatientCode, Date startTime, Integer offsetDays) {

        for (Integer i = 0; i <= offsetDays; i++) {
            // 按天请求
            // 默认起始时间为 前天0点0分0秒
            // 默认结束时间为 当天23点59分59秒
            Date startTime1 = DateUtil.offsetDay(startTime,-i);
            String startDate = DateUtil.beginOfDay(startTime1).toString();
            String endDate = DateUtil.endOfDay(startTime1).toString();
            log.info("state:{},拉取体检报告时间范围：{} - {}",state,startDate,endDate);
            Integer pageNum = 1;
            Integer pageSize = 20;
            QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
            queryPatientCodeRequest.setPageNum(pageNum);
            queryPatientCodeRequest.setPageSize(pageSize);
            queryPatientCodeRequest.setStartTime(startDate);
            queryPatientCodeRequest.setEndTime(endDate);
            queryPatientCodeRequest.setState(state);// 状态：1=分科完成、2=总检完成，3-总审完成
            queryPatientCodeRequest.setPatientCodes(Lists.newArrayList());

            do {
                PatientInfoDataResponse patientInfoDataResponse = getPatientInfoRequestList(queryPatientCodeRequest);
                if (patientInfoDataResponse == null || CollUtil.isEmpty(patientInfoDataResponse.getRows())) {
                    break;
                }
                dictDataService.syncHospitalCodeDict(patientInfoDataResponse.getRows());
                // OCR增强处理
                List<PatientInfoRequest> enhancedPatientInfoRequests = enhancePatientRequestsForOcr(
                        patientInfoDataResponse.getRows(), "weining.syncPatientData");
                // 保存检查结果
                for (PatientInfoRequest patientInfoRequest : enhancedPatientInfoRequests) {
                    try {
                        patientInfoRequest.setStatus(String.valueOf(state));// 状态：1=分科完成、2=总检完成，3-总审完成
                        importPatientExamData(patientInfoRequest);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                // 一页数据同步完成，清空SMB URL缓存
                SMB_URL_CACHE.clear();
                queryPatientCodeRequest.setPageNum(pageNum++);
            }while (true);
        }
    }

    @Override
    public void syncCalendarPatientData(Integer state, Boolean isFilterByPatientCode, Date startTime, Integer offsetDays) {

        for (Integer i = 0; i <= offsetDays; i++) {
            // 按天请求
            // 默认起始时间为 前天0点0分0秒
            // 默认结束时间为 当天23点59分59秒
            Date startTime1 = DateUtil.offsetDay(startTime,-i);
            String startDate = DateUtil.beginOfDay(startTime1).toString();
            String endDate = DateUtil.endOfDay(startTime1).toString();
            log.info("state:{},拉取体检报告时间范围：{} - {}",state,startDate,endDate);
            Integer pageNum = 1;
            Integer pageSize = 20;
            QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
            queryPatientCodeRequest.setPageNum(pageNum);
            queryPatientCodeRequest.setPageSize(pageSize);
            queryPatientCodeRequest.setStartTime(startDate);
            queryPatientCodeRequest.setEndTime(endDate);
            queryPatientCodeRequest.setState(state);// 状态：1=分科完成、2=总检完成，3-总审完成
            queryPatientCodeRequest.setPatientCodes(Lists.newArrayList());

            do {
                PatientInfoDataResponse patientInfoDataResponse = getPatientInfoRequestList(queryPatientCodeRequest);
                if (patientInfoDataResponse == null || CollUtil.isEmpty(patientInfoDataResponse.getRows())) {
                    break;
                }
                dictDataService.syncHospitalCodeDict(patientInfoDataResponse.getRows());
                // 保存检查结果
                for (PatientInfoRequest patientInfoRequest : patientInfoDataResponse.getRows()) {
                    try {
                        importPatientCalendarData(patientInfoRequest, Lists.newArrayList(), Lists.newArrayList());
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                // 一页数据同步完成，清空SMB URL缓存
                SMB_URL_CACHE.clear();
                queryPatientCodeRequest.setPageNum(pageNum++);
            }while (true);
        }
    }

    /**
     * 寻找可拉取的体检编号
     * @param queryPatientCodeRequest
     * @param isFilterByPatientCode 是否需要根据体检编号过滤
     * @return
     */
    private List<String> findCanPullPatientCodes(QueryPatientCodeRequest queryPatientCodeRequest, Boolean isFilterByPatientCode) {
        List<PatientCodeResponse> patientCodeResponses = queryReportNo(queryPatientCodeRequest);
        if (CollUtil.isEmpty(patientCodeResponses)) {
            return new ArrayList<>();
        }

        List<String> patientCodes = patientCodeResponses.stream().map(e -> e.getPatientCode()).collect(Collectors.toList());

        if (isFilterByPatientCode) {
            // 查询数据库是否有该报告编号
            Example example = new Example(VocaPatient.class).selectProperties("patientCode");
            example.createCriteria().andNotIn("isState", Arrays.asList("3","4"))
                    .andIn("patientCode", patientCodes);
            List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(example);
            // 排除数据库已存在的报告编号
            patientCodes.removeAll(vocaPatients.stream().map(VocaPatient::getPatientCode).collect(Collectors.toList()));
        }
        return patientCodes;
    }

    @Override
    public void importPatientExamData(PatientInfoRequest patientInfoRequest) {
        if (patientInfoRequest == null || StrUtil.isBlank(patientInfoRequest.getPatientCode())) {
            log.info("体检编号为空，数据录入失败");
            return;
        }
        String patientCode = patientInfoRequest.getPatientCode();
        executeWithReportImportLock(patientCode, "录入", false,
                () -> doImportPatientExamData(patientInfoRequest));
    }

    private void doImportPatientExamData(PatientInfoRequest patientInfoRequest) {
        if (CollUtil.isEmpty(patientInfoRequest.getDeptInfos())){
            log.info("体检编号:{}，科室数据为空录入失败", patientInfoRequest.getPatientCode());
            return;
        }
        // 报告数据更新到redis，需要再开数据量比较大
        // exportInitDataToRedis(patientInfoRequest);

        // 如果身份信息已存在且是分科完成的状态，直接返回，如果是分科中，将原数据清掉重新插入
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientCode", patientInfoRequest.getPatientCode());
        VocaPatient oldVocaPatient = vocapatientMapper.selectOneByExample(example);
        // 报告正在重跑或已在重跑队列（canPushReport=1 / isRunning=1），跳过同步
        if (isRerunningOrQueued(oldVocaPatient)) {
            log.info("体检编号[{}]正在重跑或已在重跑队列，跳过同步", oldVocaPatient.getPatientCode());
            return;
        }
        String md5 = MD5Util.getMD5(JSON.toJSONString(patientInfoRequest.getDeptInfos()));
        patientInfoRequest.setThirdReportMd5(md5);
        if (oldVocaPatient != null && !needReImport(oldVocaPatient, patientInfoRequest)){
            // 分科数据不需要修改：综述为空时补生成一次
            if (StrUtil.isBlank(oldVocaPatient.getSummaryReview())) {
                rebuildAndSaveSummaryReview(oldVocaPatient.getIdPatient());
            }
            return;
        }

        ExaminationFormImportBO examinationFormImportBO = new ExaminationFormImportBO();

        setPatientInfo(patientInfoRequest, examinationFormImportBO);
        examinationFormImportBO.setThirdReportMd5(md5);

        // log.info("体检报告对象：" + JSON.toJSONString(examinationFormImportBO));
        VocaPatient vocapatient = null;
        try {
            vocapatient = importPatientResult(examinationFormImportBO);
            log.info("体检编号：{}，录入完成",vocapatient.getPatientCode());
            // 拉取入库后按收费项小结生成综述
            rebuildAndSaveSummaryReview(vocapatient.getIdPatient());
        } catch (Exception e) {
            log.error("", e);
            log.error("体检编号：{}，录入异常",patientInfoRequest.getPatientCode());
        }
    }

    private <E extends Exception> boolean executeWithReportImportLock(String patientCode, String operation,
                                                                       boolean throwWhenOccupied,
                                                                       ReportImportAction<E> action) throws E {
        String lockKey = buildReportImportLockKey(patientCode);
        String lockValue = UUID.randomUUID().toString();
        boolean lockAcquired = false;
        try {
            lockAcquired = redisUtil.getLock(lockKey, lockValue, REPORT_IMPORT_LOCK_EXPIRE_SECONDS);
            if (!lockAcquired) {
                log.warn("卫宁报告正在{}中，patientCode:{}", operation, patientCode);
                if (throwWhenOccupied) {
                    throw new MyBusinessException(-1, "该体检单正在处理中，请稍后再试");
                }
                return false;
            }
            action.execute();
            return true;
        } finally {
            if (lockAcquired) {
                boolean released = redisUtil.releaseLock(lockKey, lockValue);
                log.info("释放卫宁报告{}锁结果:{}, patientCode:{}", operation, released, patientCode);
            }
        }
    }

    private String buildReportImportLockKey(String patientCode) {
        return REPORT_IMPORT_LOCK_KEY_PREFIX + normalizePatientCodeForLock(patientCode);
    }

    private String normalizePatientCodeForLock(String patientCode) {
        return StrUtil.trim(patientCode).toUpperCase(Locale.ROOT);
    }

    @FunctionalInterface
    private interface ReportImportAction<E extends Exception> {
        void execute() throws E;
    }

    private List<VocaPatientFeeItem> filterRenjiGeneticFeeItemSummaries(Integer idPatient, List<VocaPatientFeeItem> feeItemList) {
        if (CollUtil.isEmpty(feeItemList)) {
            return feeItemList;
        }
        Example examItemExample = new Example(VocaPatientExamItem.class);
        examItemExample.createCriteria().andEqualTo("idPatient", idPatient)
                .andIn("examItemName", Arrays.asList(
                        "ApoE2 (526 C>T)",
                        "ApoE4 (388 T>C)",
                        "ApoE基因型",
                        "MTHFR (677C>T)"
                ));
        List<VocaPatientExamItem> examItems = vocaPatientExamItemMapper.selectByExample(examItemExample);
        return RenjiGeneticSummaryFilter.filter(feeItemList, examItems);
    }

    /**
     * 按当前收费项小结重算并保存综述（SummaryReview）
     */
    private void rebuildAndSaveSummaryReview(Integer idPatient) {
        if (idPatient == null) {
            return;
        }
        try {
            List<VocaPatientFeeItem> feeItemList = vocaPatientFeeItemMapper.selectFeeItemSummaryForReview(idPatient);
            feeItemList = filterRenjiGeneticFeeItemSummaries(idPatient, feeItemList);
            String summaryReview = SummaryReviewUtil.buildFromFeeItemSummaries(feeItemList);
            vocapatientMapper.updateSummaryReview(idPatient, summaryReview);
            log.info("体检人idPatient={} 综述已生成并保存，综述={}", idPatient, summaryReview);
        } catch (Exception e) {
            log.error("生成综述失败，idPatient={}", idPatient, e);
        }
    }

    /**
     * 判断分科数据是否需要重置，如果分科数据md5与上次不一致或者处于分科状态则删除原始数据
     * @param oldVocaPatient
     * @param patientInfoRequest
     * @return
     */
    private boolean needReImport(VocaPatient oldVocaPatient, PatientInfoRequest patientInfoRequest) {
        if (Integer.parseInt(oldVocaPatient.getIsState()) >= 6){
            return false;
        }
        String thirdReportMd5 = oldVocaPatient.getThirdReportMd5();
        if (StrUtil.isBlank(thirdReportMd5)){
            oldVocaPatient.setThirdReportMd5(patientInfoRequest.getThirdReportMd5());
            vocapatientMapper.updateByPrimaryKeySelective(oldVocaPatient);
            return false;
        }else if (!StrUtil.equals(patientInfoRequest.getThirdReportMd5(), thirdReportMd5) && Integer.parseInt(oldVocaPatient.getIsState()) == 5){
            log.info("体检号{}，分科数据md5值发生变化更新分科数据，原始值{}，新值{}",oldVocaPatient.getPatientCode(), oldVocaPatient.getThirdReportMd5(), patientInfoRequest.getThirdReportMd5());
            resetPatientConclusionInfo(patientInfoRequest.getPatientCode());
            return true;
        } else if (Integer.parseInt(oldVocaPatient.getIsState()) < 5) {
            log.info("体检号{}，状态打回分科，重新同步分科数据", oldVocaPatient.getPatientCode());
            resetPatientConclusionInfo(patientInfoRequest.getPatientCode());
            return true;
        }
        return false;
    }

    /**
     * 报告是否正在重跑或已在重跑队列：canPushReport=1 在重跑队列，isRunning=1 正在重跑
     */
    private boolean isRerunningOrQueued(VocaPatient vocaPatient) {
        return vocaPatient != null
                && (Objects.equals(vocaPatient.getCanPushReport(), 1)
                || Objects.equals(vocaPatient.getIsRunning(), 1));
    }

    public VocaPatient importPatientResult(ExaminationFormImportBO examinationFormImportBO) throws InterruptedException {

        Operate operate = new Operate();
        operate.setIdOperate(operateId);
        operate.setOperateName(operateName);
        ThreadLocalUtil.setOperate(operate);
        // 身份信息入录
        long start = System.currentTimeMillis();
        VocaPatient vocapatient = savePatientInfo(examinationFormImportBO);
        vocapatient.setPic(null);
        log.info("身份信息录入成功：{}", vocapatient.getPatientCode());
        long end = System.currentTimeMillis();
        log.info("身份信息入录耗时：{}秒", (end - start) / 1000);
        // 科室、检查项入录
        Set<Integer> departIds = saveDepart(vocapatient.getIdPatient(), examinationFormImportBO);
        log.info("成功录入科室ID集合：" + JSON.toJSONString(departIds));
        // 更新体检人报告状态
        VocaPatient newVocapatient = new VocaPatient();
        newVocapatient.setIdPatient(vocapatient.getIdPatient());
        newVocapatient.setCanPushReport(PushReportStatusEnum.ENTERED.getStatus());
        newVocapatient.setPatientCode(vocapatient.getPatientThirdCode());
        if (StrUtil.equals(examinationFormImportBO.getStatus(), "2")){
            newVocapatient.setIsState("6");
            // 插入结论信息
            if (CollUtil.isNotEmpty(examinationFormImportBO.getConclusionAndSuggest())) {
                insertConclusions(vocapatient.getIdPatient(), examinationFormImportBO);
            }
            // 插入初检、终检老师信息
            setFinalExam(examinationFormImportBO,newVocapatient);
        } else if (StrUtil.equals(examinationFormImportBO.getStatus(), "3")) {
            newVocapatient.setIsState("8");
            // 插入结论信息
            if (CollUtil.isNotEmpty(examinationFormImportBO.getConclusionAndSuggest())) {
                insertConclusions(vocapatient.getIdPatient(), examinationFormImportBO);
            }
            // 插入初检、终检老师信息
            setFinalExam(examinationFormImportBO,newVocapatient);
        }else {
            newVocapatient.setIsState("5");
        }
        vocapatientMapper.updateByPrimaryKeySelective(newVocapatient);
        return vocapatient;
    }

    private void setFinalExam(ExaminationFormImportBO examinationFormImportBO, VocaPatient vocapatient) {
        if (StrUtil.isBlank(examinationFormImportBO.getFirstExamCode())){
            return;
        }
        Example example = new Example(DictUser.class);
        example.createCriteria().andEqualTo("thirdIdUser", examinationFormImportBO.getFirstExamCode());
        List<DictUser> firstDoctors = dictUserMapper.selectByExample(example);
        DictUser firstDoctor = null;
        if (CollUtil.isNotEmpty(firstDoctors)){
            firstDoctor = firstDoctors.get(0);
        }
        if (firstDoctor == null
                && StrUtil.isNotBlank(examinationFormImportBO.getFirstExamCode())
                && StrUtil.isNotBlank(examinationFormImportBO.getFirstExamName())){
            firstDoctor = insertUser(examinationFormImportBO.getFirstExamCode(), examinationFormImportBO.getFirstExamName());
        }
        if (firstDoctor == null){
            return;
        }

        vocapatient.setIdFinalExam(firstDoctor.getIdUser());
        vocapatient.setFinalExamName(firstDoctor.getUsername());
        vocapatient.setFinalExamTime(examinationFormImportBO.getFirstExamTime());
        vocapatient.setFirstInspectionDoctorNamePic(examinationFormImportBO.getFirstInspectionDoctorNamePic());

        if (StrUtil.isBlank(examinationFormImportBO.getFinalExamCode())){
            return;
        }
        Example example1 = new Example(DictUser.class);
        example1.createCriteria().andEqualTo("thirdIdUser", examinationFormImportBO.getFinalExamCode());
        List<DictUser> finalDoctors = dictUserMapper.selectByExample(example1);
        DictUser finalDoctor = null;
        if (CollUtil.isNotEmpty(finalDoctors)){
            finalDoctor = finalDoctors.get(0);
        }
        if (finalDoctor == null
                && StrUtil.isNotBlank(examinationFormImportBO.getFinalExamCode())
                && StrUtil.isNotBlank(examinationFormImportBO.getFinalExamName())){
            finalDoctor = insertUser(examinationFormImportBO.getFinalExamCode(), examinationFormImportBO.getFinalExamName());
        }
        if (finalDoctor == null){
            return;
        }
        vocapatient.setIdFinalJudgment(finalDoctor.getIdUser());
        vocapatient.setFinalJudgmentName(finalDoctor.getUsername());
        vocapatient.setFinalJudgmentTime(examinationFormImportBO.getFinalExamTime());
        vocapatient.setFinalInspectionDoctorNamePic(examinationFormImportBO.getFinalInspectionDoctorNamePic());
    }

    private DictUser insertUser(String userCode, String userName) {
        DictUser dictUser = new DictUser();
        // 展示名用姓名；登录名/三方编码仍用 userCode，避免重名冲突
        dictUser.setUsername(StrUtil.blankToDefault(StrUtil.trim(userName), userCode));
        dictUser.setThirdIdUser(userCode);
        dictUser.setLoginName(userCode);
        dictUser.setNumber(userCode);
        dictUser.setIsState("1");
        dictUser.setIdOperate(-1);
        dictUser.setIsSuper("0");
        dictUser.setIdRole(ROLE_ID);
        dictUser.setNote("系统同步");
        dictUser.setOperatename("管理员");
        dictUser.setOperatetime(DateUtil.now());
        dictUser.setLoginPassword(MD5Util.getMD5(defaultPassword));
        dictUserMapper.insert(dictUser);
        return dictUser;
    }

    /**
     * 插入结论
     * @param idPatient
     * @param examinationFormImportBO
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertConclusions(Integer idPatient, ExaminationFormImportBO examinationFormImportBO) {
        List<ConclusionAndSuggest> conclusionAndSuggestList = examinationFormImportBO.getConclusionAndSuggest();
        List<HealthGuidance> healthGuidanceList = examinationFormImportBO.getHealthGuidance();
        if (CollUtil.isEmpty(conclusionAndSuggestList)) {
            return;
        }
        Map<String,HealthGuidance> healthGuidanceMap = new HashMap<>();
        if (CollUtil.isNotEmpty(healthGuidanceList)) {
            healthGuidanceMap = healthGuidanceList.stream().collect(Collectors.toMap(HealthGuidance::getDiseaseName, e -> e, (v1,v2)->v1));
        }
        Map<String, DictDepart> deptMap = dictdepartMapper.selectAll().stream().collect(Collectors.toMap(DictDepart::getThirdIdDepart, Function.identity(), (v1, v2)->v1));

        List<Vocapatientconclusion> vocaPatientConclusionList = new ArrayList<>();
        for (ConclusionAndSuggest conclusionAndSuggest : conclusionAndSuggestList) {
            Vocapatientconclusion vocaPatientConclusion = new Vocapatientconclusion();
            vocaPatientConclusion.setIdPatient(idPatient);
            vocaPatientConclusion.setConclusionName(conclusionAndSuggest.getConclusionName());
            vocaPatientConclusion.setSuggest(conclusionAndSuggest.getSuggest());
            if (null != conclusionAndSuggest.getType() && NumberUtil.isNumber(conclusionAndSuggest.getType())) {
                vocaPatientConclusion.setHealthProblemType(Integer.valueOf(conclusionAndSuggest.getType()));
            }
            vocaPatientConclusion.setDisplayOrder(String.valueOf(conclusionAndSuggest.getConclusionOrder()));
            HealthGuidance healthGuidance = healthGuidanceMap.get(conclusionAndSuggest.getConclusionName());
            if (null != healthGuidance) {
                vocaPatientConclusion.setAnalysis(healthGuidance.getGuidance());
            }
            vocaPatientConclusion.setIsMerge(0);
            vocaPatientConclusion.setBasis("");
            vocaPatientConclusion.setManualSplit(0);
            vocaPatientConclusion.setSmartSplit(0);
            vocaPatientConclusion.setTrySmartSplited(0);
            vocaPatientConclusion.setCanSmartSplit(0);
            vocaPatientConclusion.setRuleResultType(1);
            vocaPatientConclusion.setDeleted(0);
            vocaPatientConclusion.setIsState("1");
            vocaPatientConclusion.setOperatetime(DateUtil8.getNowTime_EN());
            DictDepart dictDepart = deptMap.get(conclusionAndSuggest.getDeptCode());
            if (dictDepart == null){
                log.info("结论科室不存在：{}", conclusionAndSuggest.getDeptCode());
            }else {
                vocaPatientConclusion.setIdDepart(dictDepart.getIdDepart());
            }

            vocaPatientConclusionList.add(vocaPatientConclusion);
        }
        for (List<Vocapatientconclusion> vocaPatientConclusionPartition : Lists.partition(vocaPatientConclusionList, 10)) {
            int i = vocapatientconclusionMapper.insertList(vocaPatientConclusionPartition);
            log.info("插入结论信息：{}", i);
        }
    }
    /**
     * 身份信息录入
     */
    @Transactional(rollbackFor = Exception.class)
    public VocaPatient savePatientInfo(ExaminationFormImportBO examinationFormImportBO){

        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientCode", examinationFormImportBO.getPatientCode());
        VocaPatient oldVocaPatient = vocapatientMapper.selectOneByExample(example);
        if (oldVocaPatient != null) {
            return oldVocaPatient;
        }

        VocaPatient vocapatient = new VocaPatient();
        VocaPatientExtend vocaPatientExtend = new VocaPatientExtend();

        vocapatient.setPatientName(examinationFormImportBO.getPatientName());
        vocapatient.setPatientCode(examinationFormImportBO.getPatientCode());
        vocapatient.setIdentityCard(examinationFormImportBO.getPatientIdCard());
        vocapatient.setCardType("1");
        vocapatient.setSex(examinationFormImportBO.getPatientGender());
        if (NumberUtil.isNumber(examinationFormImportBO.getAge())){
            vocapatient.setAge(Integer.valueOf(examinationFormImportBO.getAge()));
        }
        vocapatient.setPhone(examinationFormImportBO.getPatientPhone());
        vocapatient.setMarriage(examinationFormImportBO.getMarriage());
        vocapatient.setBirthday(examinationFormImportBO.getPatientBirthDate());
        vocapatient.setOrderCode(examinationFormImportBO.getOrderCode());
        if (NumberUtil.isNumber(examinationFormImportBO.getOrgId())) {
            vocapatient.setIdOrg(Integer.valueOf(examinationFormImportBO.getOrgId()));
        }
        vocapatient.setOrgName(examinationFormImportBO.getOrgName());
        vocapatient.setBriefCode(Py.codeOf(vocapatient.getPatientName()));
        vocapatient.setIsState(DICT_VOCAPATIENT_STATE_INIT);
        vocapatient.setCreateTime(com.hjk.init.hems.hemsinterface.util.DateUtil.dateToString4(new Date()));
        vocapatient.setIdOperate(operateId);
        vocapatient.setOperateName(operateName);
        vocapatient.setOperateTime(com.hjk.init.hems.hemsinterface.util.DateUtil.dateToString4(new Date()));
        vocapatient.setIsReset(0);
        vocapatient.setStandardizeStatus(1);
        vocapatient.setPatientThirdCode(examinationFormImportBO.getPatientCode());
        vocapatient.setThirdUniquePatientNumber(examinationFormImportBO.getThirdUniquePatientNumber());
        vocapatient.setRegisterName(examinationFormImportBO.getRegisterName());
        vocapatient.setRegisterTime(examinationFormImportBO.getRegisterTime());
        vocapatient.setStartExamTime(examinationFormImportBO.getStartExamTime());
        vocapatient.setCheckFinishTime(examinationFormImportBO.getCheckFinishTime());
        vocapatient.setIdPatientLevel(examinationFormImportBO.getPatientLevel());
        vocapatient.setIsCalendarData(0);
        vocapatient.setGeneratePriority(6);
        vocapatient.setDepartment(examinationFormImportBO.getDepartment());
        vocapatient.setPic(examinationFormImportBO.getPic());
        vocapatient.setThirdReportMd5(examinationFormImportBO.getThirdReportMd5());
        vocapatient.setUrgentStatus(examinationFormImportBO.getUrgentStatus());
        vocapatient.setInitialReviewStatus(StrUtil.equals(examinationFormImportBO.getInitialReviewStatus(), "2") ? "2":"1");
        if(NumberUtil.isNumber(examinationFormImportBO.getFirstExamCode())){
            vocapatient.setIdFinalExam(Integer.valueOf(examinationFormImportBO.getFirstExamCode()));
        }
        vocapatient.setIsDisplayTrend(1);
        if (NumberUtil.isNumber(examinationFormImportBO.getIdGroup())) {
            vocapatient.setIdGroup(Integer.valueOf(examinationFormImportBO.getIdGroup()));
        }
        vocapatient.setHospitalCode(examinationFormImportBO.getHospitalCode());
        int insert = vocapatientMapper.insertWithId(vocapatient);
        if (insert <= 0) {
            throw new RuntimeException("身份信息入录失败：" + JSON.toJSONString(vocapatient));
        }

        vocaPatientExtend.setIdPatient(vocapatient.getIdPatient());
        vocaPatientExtend.setIdOperate(operateId);
        vocaPatientExtend.setOperateName(operateName);
        vocaPatientExtend.setOperateTime(com.hjk.init.hems.hemsinterface.util.DateUtil.dateToString4(new Date()));
        vocaPatientExtend.setPhysicalTypes(examinationFormImportBO.getPhysicalTypes());
        vocaPatientExtend.setPhysicalTypeName(examinationFormImportBO.getPhysicalTypesName());
        int insertExtend = vocaPatientExtendMapper.insertSelective(vocaPatientExtend);
        if (insertExtend <= 0) {
            throw new RuntimeException("身份扩展信息入录失败：" + JSON.toJSONString(vocaPatientExtend));
        }
        return vocapatient;
    }

    /**
     * 科室录入
     * @param idPatient
     * @param examinationFormImportBO
     */
    @Transactional(rollbackFor = Exception.class)
    public Set<Integer> saveDepart(Integer idPatient, ExaminationFormImportBO examinationFormImportBO) throws InterruptedException {

        Set<Integer> passDepart = new HashSet<>();

        List<ExaminationFormDepartImportBO> hospitalDepartmentList = examinationFormImportBO.getHospitalDepartmentList();
        // 对重复科室进行收费项合并
        hospitalDepartmentList = repeatDepartMerge(hospitalDepartmentList);
        for (ExaminationFormDepartImportBO departImportBO : hospitalDepartmentList) {
            mergePacsSingleExamFeeItems(examinationFormImportBO.getPatientCode(), departImportBO);
        }

        CountDownLatch countDownLatch = new CountDownLatch(hospitalDepartmentList.size());
        for (ExaminationFormDepartImportBO examinationFormDepartImportBO : hospitalDepartmentList) {
            threadPoolTaskExecutor.submit(() -> {
                try{
                    String deptName = examinationFormDepartImportBO.getDepartmentName();
                    // 特殊科室：空科室小结/空收费项小结用检查项结果补全
                    applySpecialDeptSummary(examinationFormDepartImportBO);
                    String deptSummary = examinationFormDepartImportBO.getDepartmentSummary();
                    // 找到合适的科室
                    Example example = new Example(DictDepart.class);
                    example.createCriteria().andEqualTo("departName", deptName);
                    DictDepart dictDepartOld = dictdepartMapper.selectOneByExample(example);
                    if (dictDepartOld == null) {
                        log.error("科室信息不存在: {}，开始新增", deptName);
                        // 新增科室
                        DictDepart dictdepart = new DictDepart();
                        dictdepart.setIsState("1");
                        dictdepart.setDepartType(examinationFormDepartImportBO.getDepartmentType());
                        dictdepart.setDepartName(deptName);
                        dictdepart.setBriefCode(Py.codeOf(dictdepart.getDepartName()));
                        dictdepart.setIdOperate(operateId);
                        dictdepart.setOperateName(operateName);
                        dictdepart.setOperateTime(DateUtil8.getNowTime_EN());
                        dictdepart.setIsShow(1);
                        dictdepart.setThirdIdDepart(examinationFormDepartImportBO.getDepartmentCode());
                        dictdepart.setDisplayOrder(examinationFormDepartImportBO.getDisplayOrder());
                        // dictdepart.setDataType(2);
                        dictdepartMapper.insertSelective(dictdepart);
                        log.info("科室新增成功: {}", deptName);
                    } else if (dictDepartOld.getThirdIdDepart() == null){
                        log.error("科室关联第三方科室ID信息不存在: {},开始更新", deptName);
                        // 更新科室
                        DictDepart dictdepart = new DictDepart();
                        dictdepart.setIdDepart(dictDepartOld.getIdDepart());
                        dictdepart.setThirdIdDepart(examinationFormDepartImportBO.getDepartmentCode());
                        dictdepart.setDisplayOrder(examinationFormDepartImportBO.getDisplayOrder());
                        int i = dictdepartMapper.updateByPrimaryKeySelective(dictdepart);
                        log.info("结果：{}，科室关联第三方科室id更新成功: {}", i,deptName);
                    }
                    //系统科室信息
                    Example example1 = new Example(DictDepart.class);
                    example1.createCriteria().andEqualTo("departName", deptName);
                    DictDepart dictdepart = dictdepartMapper.selectOneByExample(example1);
                    passDepart.add(dictdepart.getIdDepart());
                    // 保存业务科室信息
                    VocaPatientDepart vocapatientdepart = new VocaPatientDepart();
                    vocapatientdepart.setIdPatient(idPatient);
                    vocapatientdepart.setIdDepart(dictdepart.getIdDepart());
                    vocapatientdepart.setIsState("1");
                    vocapatientdepart.setDepartName(dictdepart.getDepartName());
                    vocapatientdepart.setSummary(deptSummary);
                    vocapatientdepart.setSummaryTime(examinationFormDepartImportBO.getDepartmentSummaryTime());
                    vocapatientdepart.setOperateTime(DateUtil8.getNowTime_EN());
                    DictUser generalDoctor = getGeneralDoctor(examinationFormDepartImportBO.getDoctorCode());
                    if (generalDoctor != null){
                        vocapatientdepart.setIdOperate(generalDoctor.getIdUser());
                        vocapatientdepart.setOperateName(generalDoctor.getUsername());
                    }else {
                        vocapatientdepart.setIdOperate(operateId);
                        vocapatientdepart.setOperateName(operateName);
                    }

                    vocapatientdepart.setThirdIdDepart(examinationFormDepartImportBO.getDepartmentCode());
                    int departInsert = vocaPatientDepartMapper.insertSelective(vocapatientdepart);
                    if (departInsert != 1) {
                        log.error("科室信息录入失败: {}", deptName);
                        return;
                    }
                    // 开始录入收费项
                    List<ExaminationFormFeeItemImportBO> examinationFormFeeItemImportBOList = examinationFormDepartImportBO.getExaminationFormFeeItemImportBOList();
                    saveFeeItem(idPatient,dictdepart.getIdDepart(), examinationFormFeeItemImportBOList, examinationFormDepartImportBO);
                }catch (Exception e) {
                    log.error("科室录入异常：{}", JSON.toJSONString(e));
                } finally {
                    countDownLatch.countDown();
                }
            });
        }
        countDownLatch.await();
        return passDepart;
    }

    protected DictUser getGeneralDoctor(String thirdDoctorId) {
        if (null == thirdDoctorId) {
            return null;
        }
        DictUser dictUser = null;
        try {
            dictUser = dictUserMapper.queryDictUserByThirdIdUser(thirdDoctorId);
        } catch (Exception e) {
            e.printStackTrace();
            log.error("thirdDoctorId：{}查询异常",thirdDoctorId);
        }
        return dictUser;
    }

    /**
     * 特殊科室小结处理：命中配置 SpecialDeptSummary 的科室名时，
     * 1) 收费项 summary 为空 → 按本收费项下检查项结果去重拼接后回写；
     * 2) 科室小结为空 → 用各收费项已有/补全后的 summary 再去重拼接后回写。
     * 接口已有小结不覆盖。
     */
    private void applySpecialDeptSummary(ExaminationFormDepartImportBO departImportBO) {
        if (departImportBO == null) {
            return;
        }
        String deptName = departImportBO.getDepartmentName();
        String specialDeptValues = sysConfigService.getConfigValue("SpecialDeptSummary");
        log.info("【小结特殊处理】科室名={}，SpecialDeptSummary配置={}，原始科室summary={}",
                deptName, specialDeptValues, departImportBO.getDepartmentSummary());
        if (StrUtil.isBlank(specialDeptValues) || StrUtil.isBlank(deptName)) {
            return;
        }
        List<String> valueList = StrUtil.split(specialDeptValues, ",");
        // 配置项可能带空格，匹配时 trim
        boolean matched = valueList.stream()
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .anyMatch(deptName::equals);
        if (!matched) {
            return;
        }

        List<ExaminationFormFeeItemImportBO> feeItemList = departImportBO.getExaminationFormFeeItemImportBOList();
        if (CollUtil.isEmpty(feeItemList)) {
            log.info("【小结特殊处理】科室={} 收费项列表为空，跳过", deptName);
            return;
        }

        // 1. 按收费项各自补全空 summary
        for (ExaminationFormFeeItemImportBO feeItem : feeItemList) {
            if (feeItem == null) {
                continue;
            }
            if (StrUtil.isNotBlank(feeItem.getSummary())) {
                continue;
            }
            String feeSummary = buildFeeItemSummary(feeItem);
            if (StrUtil.isNotBlank(feeSummary)) {
                feeItem.setSummary(feeSummary);
                log.info("【小结特殊处理】收费项={} 空小结已补全，长度={}", feeItem.getFeeItemName(), feeSummary.length());
            } else {
                log.info("【小结特殊处理】收费项={} 检查项无法拼出小结", feeItem.getFeeItemName());
            }
        }

        // 2. 科室小结为空时，用各收费项 summary 汇总去重
        if (StrUtil.isBlank(departImportBO.getDepartmentSummary())) {
            Set<String> deptValues = new LinkedHashSet<>();
            for (ExaminationFormFeeItemImportBO feeItem : feeItemList) {
                if (feeItem == null || StrUtil.isBlank(feeItem.getSummary())) {
                    continue;
                }
                deptValues.add(feeItem.getSummary().trim());
            }
            if (CollUtil.isNotEmpty(deptValues)) {
                String deptSummary = String.join("\n", deptValues);
                departImportBO.setDepartmentSummary(deptSummary);
                log.info("【小结特殊处理】科室={} 空小结已补全，收费项段数={}，长度={}",
                        deptName, deptValues.size(), deptSummary.length());
            } else {
                log.info("【小结特殊处理】科室={} 无法从收费项拼出科室小结", deptName);
            }
        } else {
            log.info("【小结特殊处理】科室={} 原小结非空，不覆盖", deptName);
        }
    }

    /**
     * 单个收费项：检查项结果去重拼接（保持顺序）。
     * 取值优先级：itemCheckResult → rangeValue → examItemValue
     */
    private String buildFeeItemSummary(ExaminationFormFeeItemImportBO feeItem) {
        if (feeItem == null || CollUtil.isEmpty(feeItem.getExaminationItemList())) {
            return "";
        }
        Set<String> values = new LinkedHashSet<>();
        for (ExaminationFormItemImportBO examItem : feeItem.getExaminationItemList()) {
            if (examItem == null) {
                continue;
            }
            String summaryValue = resolveExamItemSummaryValue(examItem);
            log.info("【buildFeeItemSummary】收费项={}，检查项={}，examItemValue={}，itemCheckResult={}，rangeValue={}，最终值={}",
                    feeItem.getFeeItemName(),
                    examItem.getItemName(),
                    StrUtil.sub(examItem.getExamItemValue(), 0, 30),
                    StrUtil.sub(examItem.getItemCheckResult(), 0, 30),
                    StrUtil.sub(examItem.getRangeValue(), 0, 30),
                    StrUtil.sub(summaryValue, 0, 50));
            if (StrUtil.isBlank(summaryValue)) {
                continue;
            }
            values.add(summaryValue.trim());
        }
        return String.join("\n", values);
    }

    /**
     * 检查项小结取值：itemCheckResult → rangeValue → examItemValue
     */
    private String resolveExamItemSummaryValue(ExaminationFormItemImportBO examItem) {
        if (examItem == null) {
            return "";
        }
        if (StrUtil.isNotBlank(examItem.getItemCheckResult())) {
            return examItem.getItemCheckResult();
        }
        if (StrUtil.isNotBlank(examItem.getRangeValue())) {
            return examItem.getRangeValue();
        }
        return StrUtil.blankToDefault(examItem.getExamItemValue(), "");
    }

    /**
     * 兼容旧逻辑：整科检查项结果去重拼接（现主要用于排查/兼容，业务入口请用 applySpecialDeptSummary）
     */
    private String dealItemSummary(ExaminationFormDepartImportBO examinationFormDepartImportBO) {
        if (examinationFormDepartImportBO == null
                || CollUtil.isEmpty(examinationFormDepartImportBO.getExaminationFormFeeItemImportBOList())) {
            return "";
        }
        Set<String> values = new LinkedHashSet<>();
        for (ExaminationFormFeeItemImportBO feeItem : examinationFormDepartImportBO.getExaminationFormFeeItemImportBOList()) {
            String feeSummary = buildFeeItemSummary(feeItem);
            if (StrUtil.isNotBlank(feeSummary)) {
                values.add(feeSummary.trim());
            }
        }
        return String.join("\n", values);
    }


    /**
     * 收费项录入
     * @param idPatient
     * @param departId
     * @param examinationFormFeeItemImportBOList
     * @param examinationFormDepartImportBO
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveFeeItem(Integer idPatient, Integer departId, List<ExaminationFormFeeItemImportBO> examinationFormFeeItemImportBOList, ExaminationFormDepartImportBO examinationFormDepartImportBO) {

        Set<DictFeeItem> passDictFeeItem = new HashSet<>();

        if (CollUtil.isEmpty(examinationFormFeeItemImportBOList)) {
            return;
        }
        // 查询所有收费项
        for (ExaminationFormFeeItemImportBO examinationFormFeeItemImportBO : examinationFormFeeItemImportBOList) {

            List<ExaminationFormItemImportBO> examinationItemList = examinationFormFeeItemImportBO.getExaminationItemList();

            DictFeeItem dictFeeItem = null;
            // 查询字典收费项
            Example example = new Example(DictFeeItem.class);
            example.createCriteria().andEqualTo("idDepart",departId)
                    .andEqualTo("feeItemName", examinationFormFeeItemImportBO.getFeeItemName());
            DictFeeItem dictFeeItemOld = dictFeeItemMapper.selectOneByExample(example);
            if (dictFeeItemOld != null) {
                passDictFeeItem.add(dictFeeItemOld);
                dictFeeItem = dictFeeItemOld;
            } else {
                // 新增字典收费项
                dictFeeItem = new DictFeeItem();
                dictFeeItem.setIsState(examinationFormFeeItemImportBO.getIsState());
                dictFeeItem.setFeeItemName(examinationFormFeeItemImportBO.getFeeItemName());
                dictFeeItem.setBriefCode(briefCodeOf(examinationFormFeeItemImportBO.getFeeItemName()));
                dictFeeItem.setIdOperate(operateId);
                dictFeeItem.setOperateName(operateName);
                dictFeeItem.setIdDepart(departId);
                dictFeeItem.setOperateTime(DateUtil8.getNowTime_EN());
                dictFeeItem.setPrice(new BigDecimal(1.0));
                dictFeeItem.setLimitDiscount("0");
                dictFeeItem.setIsConsum("0");
                dictFeeItem.setDisplayOrder(examinationFormFeeItemImportBO.getDisplayOrder());
                dictFeeItem.setInterfaceCode1(examinationFormFeeItemImportBO.getFeeItemCode());
                // dictFeeItem.setDataType(2);
                int i = dictFeeItemMapper.insertSelective(dictFeeItem);
                log.info("字典收费项:{},新增结果：{}",examinationFormFeeItemImportBO.getFeeItemName(), i);
                // 查询字典收费项
                Example example1 = new Example(DictFeeItem.class);
                example1.createCriteria().andEqualTo("idDepart",departId)
                        .andEqualTo("feeItemName", examinationFormFeeItemImportBO.getFeeItemName());
                DictFeeItem dictFeeItemNew = dictFeeItemMapper.selectOneByExample(example1);
                passDictFeeItem.add(dictFeeItemNew);
                dictFeeItem = dictFeeItemNew;
            }
            Example example1 = buildVocaPatientFeeItemExample(idPatient, dictFeeItem, examinationFormFeeItemImportBO);
            List<VocaPatientFeeItem> vocaPatientFeeItemList = vocaPatientFeeItemMapper.selectByExample(example1);
            if (vocaPatientFeeItemList.size() > 0) {
                updateExistingFeeItemForWeiningStatus(idPatient, examinationFormFeeItemImportBO, vocaPatientFeeItemList.get(0));
                continue;
            }
            if (shouldApplyRenjiWeiningFeeItemStatus(examinationFormFeeItemImportBO)) {
                log.info("卫宁仁济收费项未匹配到本地收费项，按新收费项录入，idPatient={}，feeItemCode={}，feeItemName={}",
                        idPatient, examinationFormFeeItemImportBO.getFeeItemCode(), examinationFormFeeItemImportBO.getFeeItemName());
            }
            VocaPatientFeeItem vocaPatientFeeItem = new VocaPatientFeeItem();
            vocaPatientFeeItem.setIdPatient(idPatient);
            vocaPatientFeeItem.setIdFeeItem(dictFeeItem.getIdFeeItem());
            vocaPatientFeeItem.setFeeItemName(dictFeeItem.getFeeItemName());
            vocaPatientFeeItem.setPrice(dictFeeItem.getPrice());
            vocaPatientFeeItem.setFactprice(dictFeeItem.getPrice());
            vocaPatientFeeItem.setIsSuitType("3");
            vocaPatientFeeItem.setIsFeeType("0");
            vocaPatientFeeItem.setIsDataFrom("0");
            vocaPatientFeeItem.setIsRegister("1");
            vocaPatientFeeItem.setIsFeeState("1");
            vocaPatientFeeItem.setOperateTime(DateUtil8.getNowTime_EN());
            vocaPatientFeeItem.setExamineName(examinationFormFeeItemImportBO.getCheckDoctorName());
            vocaPatientFeeItem.setExamineTime(examinationFormFeeItemImportBO.getCheckDate());
            vocaPatientFeeItem.setCheckDoctorNamePic(examinationFormFeeItemImportBO.getCheckDoctorNamePic());
            vocaPatientFeeItem.setReviewDoctorName(examinationFormFeeItemImportBO.getReviewDoctorName());
            vocaPatientFeeItem.setReviewDoctorNamePic(examinationFormFeeItemImportBO.getReviewDoctorNamePic());
            if ("2".equals(examinationFormFeeItemImportBO.getIsCheck())) {
                vocaPatientFeeItem.setIsExamine("3");
            } else {
                vocaPatientFeeItem.setIsExamine("1");
            }
            applyRenjiWeiningFeeItemStatus(vocaPatientFeeItem, examinationFormFeeItemImportBO);
            vocaPatientFeeItem.setIsConsum("0");
            if (CollUtil.isNotEmpty(examinationItemList)) {
                vocaPatientFeeItem.setExamineName(examinationItemList.get(0).getExamItemOperateName());
                vocaPatientFeeItem.setExamineTime(examinationItemList.get(0).getExamItemOperateTime());
            }
            vocaPatientFeeItem.setIdDepart(dictFeeItem.getIdDepart());
            vocaPatientFeeItem.setThirdFeeCode(examinationFormFeeItemImportBO.getFeeItemCode());
            vocaPatientFeeItem.setSummary(examinationFormFeeItemImportBO.getSummary());
            int i = vocaPatientFeeItemMapper.insertSelective(vocaPatientFeeItem);
            if (i != 1) {
                log.error("收费项信息录入失败: {}", vocaPatientFeeItem.getFeeItemName());
                return;
            }
            // 检查项录入
            saveExamItem(idPatient,dictFeeItem, examinationFormFeeItemImportBO.getExaminationItemList(), examinationFormDepartImportBO);
        }
    }

    private Example buildVocaPatientFeeItemExample(Integer idPatient, DictFeeItem dictFeeItem,
                                                   ExaminationFormFeeItemImportBO feeItemImportBO) {
        Example example = new Example(VocaPatientFeeItem.class);
        Example.Criteria criteria = example.createCriteria().andEqualTo("idPatient", idPatient);
        if (shouldApplyRenjiWeiningFeeItemStatus(feeItemImportBO)) {
            criteria.andEqualTo("thirdFeeCode", StrUtil.trim(feeItemImportBO.getFeeItemCode()));
        } else {
            criteria.andEqualTo("idFeeItem", dictFeeItem.getIdFeeItem());
        }
        return example;
    }

    private void updateExistingFeeItemForWeiningStatus(Integer idPatient,
                                                       ExaminationFormFeeItemImportBO feeItemImportBO,
                                                       VocaPatientFeeItem existingFeeItem) {
        if (!shouldApplyRenjiWeiningFeeItemStatus(feeItemImportBO)) {
            return;
        }
        if (existingFeeItem == null || existingFeeItem.getIdPatientFeeItem() == null) {
            log.warn("卫宁仁济收费项状态匹配结果无主键，跳过状态同步，idPatient={}，feeItemCode={}，feeItemName={}",
                    idPatient, feeItemImportBO.getFeeItemCode(), feeItemImportBO.getFeeItemName());
            return;
        }
        VocaPatientFeeItem update = new VocaPatientFeeItem();
        update.setIdPatientFeeItem(existingFeeItem.getIdPatientFeeItem());
        update.setIsExamine(existingFeeItem.getIsExamine());
        update.setNote(existingFeeItem.getNote());
        update.setThirdFeeCode(StrUtil.trim(feeItemImportBO.getFeeItemCode()));
        applyRenjiWeiningFeeItemStatus(update, feeItemImportBO);
        int updated = vocaPatientFeeItemMapper.updateByPrimaryKeySelective(update);
        if (updated != 1) {
            log.warn("卫宁仁济收费项状态更新失败，跳过继续同步，idPatient={}，idPatientFeeItem={}，feeItemCode={}，feeItemName={}，updated={}",
                    idPatient, existingFeeItem.getIdPatientFeeItem(), feeItemImportBO.getFeeItemCode(), feeItemImportBO.getFeeItemName(), updated);
        }
    }

    private boolean shouldApplyRenjiWeiningFeeItemStatus(ExaminationFormFeeItemImportBO feeItemImportBO) {
        if (feeItemImportBO == null || StrUtil.isBlank(feeItemImportBO.getFeeItemCode())) {
            return false;
        }
        if (feeItemImportBO.getDeclined() == null && feeItemImportBO.getForceEnd() == null) {
            return false;
        }
        return "renji".equalsIgnoreCase(springHospital)
                || "shanghairenji".equalsIgnoreCase(springHospital)
                || StrUtil.containsIgnoreCase(operateName, "仁济");
    }

    private void applyRenjiWeiningFeeItemStatus(VocaPatientFeeItem feeItem,
                                                ExaminationFormFeeItemImportBO feeItemImportBO) {
        if (!shouldApplyRenjiWeiningFeeItemStatus(feeItemImportBO) || feeItem == null) {
            return;
        }
        if (feeItemImportBO.getDeclined() != null) {
            feeItem.setIsExamine(Boolean.TRUE.equals(feeItemImportBO.getDeclined()) ? "3" : "1");
        }
        if (feeItemImportBO.getForceEnd() != null) {
            feeItem.setNote(applyForceEndNoteMarker(feeItem.getNote(), Boolean.TRUE.equals(feeItemImportBO.getForceEnd())));
        }
    }

    private String applyForceEndNoteMarker(String note, boolean forceEnd) {
        String cleanedNote = removeForceEndNoteMarker(note);
        if (!forceEnd) {
            return cleanedNote;
        }
        if (StrUtil.isBlank(cleanedNote)) {
            return WEINING_FORCE_END_NOTE_MARKER;
        }
        return cleanedNote + ";" + WEINING_FORCE_END_NOTE_MARKER;
    }

    private String removeForceEndNoteMarker(String note) {
        if (StrUtil.isBlank(note)) {
            return note;
        }
        String cleaned = note.replace(WEINING_FORCE_END_NOTE_MARKER, "")
                .replaceAll(";{2,}", ";")
                .replaceAll("^;|;$", "");
        return StrUtil.isBlank(cleaned) ? "" : cleaned;
    }

    /**
     * 检查项录入
     * @param idPatient
     * @param dictFeeItem
     * @param examinationItemList
     * @param examinationFormDepartImportBO
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveExamItem(Integer idPatient, DictFeeItem dictFeeItem, List<ExaminationFormItemImportBO> examinationItemList, ExaminationFormDepartImportBO examinationFormDepartImportBO) {

        if (CollUtil.isEmpty(examinationItemList)) {
            return;
        }

        //如果有血压检查项，做特殊处理成 两个检查项 收缩压和舒张压
//        examinationItemList = bloodPressureCheckItemHandle(examinationItemList);

        for (ExaminationFormItemImportBO examinationItem : examinationItemList) {
            // 保存检查项
            List<DictExamItem> dictExamItemList = dictExamItemMapper.selectByDeptAndFeeAndExam(
                    dictFeeItem.getIdDepart(), dictFeeItem.getIdFeeItem(), examinationItem.getItemName());
            if (dictExamItemList.size() == 0) {
                log.error("检查项信息不存在: {}，尝试插入字典检查信息", examinationItem.getItemName());
                DictExamItem dictExamItem = new DictExamItem();
                dictExamItem.setExamItemName(examinationItem.getItemName());
                dictExamItem.setBriefCode(briefCodeOf(examinationItem.getItemName()));
                dictExamItem.setIsState("1");
                dictExamItem.setIdOperate(operateId);
                dictExamItem.setOperateName(operateName);
                dictExamItem.setOperateTime(DateUtil8.getNowTime_EN());
                dictExamItem.setIdDepart(dictFeeItem.getIdDepart());
                dictExamItem.setInterfaceCode1(examinationItem.getItemCode());
                // 检查项类型判断 这里如果检查项的值为纯数字那么设置为计算型检查项，否则设置为录入型检查项
                // 1为录入型 2为计算型结果 3 为体征型结果
                if (NumberUtil.isNumber(examinationItem.getExamItemValue())) {
                    dictExamItem.setValuetype("2");
                } else {
                    dictExamItem.setValuetype("1");
                }
                dictExamItem.setDisplayOrder(examinationItem.getDisplayOrder());
                // main分支字段被删除
                // dictExamItem.setDataType(2);
                if ("LIS".equalsIgnoreCase(examinationFormDepartImportBO.getDepartmentType())) {
                    String lisBasisTemplate = sysConfigService.getConfigValue("lisBasisTemplate");
                    if (Strings.isBlank(lisBasisTemplate)) {
                        dictExamItem.setBasisTemplate("${itemName}：${itemValue}${unit}");
                    } else {
                        dictExamItem.setBasisTemplate(lisBasisTemplate);
                    }
                } else {
                    String pacsBasisTemplate = sysConfigService.getConfigValue("pacsBasisTemplate");
                    if (Strings.isBlank(pacsBasisTemplate)) {
                        dictExamItem.setBasisTemplate("${sourceSummary}");
                    } else {
                        dictExamItem.setBasisTemplate(pacsBasisTemplate);
                    }
                }
                // dictExamItem.setInterfaceCode1(examinationItem.getRptItemCode());
                int i = dictExamItemMapper.insertSelective(dictExamItem);
                log.info("字典检查项:{},新增结果：{}",examinationItem.getItemName(), i);
                if (i != 1 || dictExamItem.getIdExamItem() == null) {
                    throw new MyBusinessException(-1, "检查项字典新增失败或未返回主键：" + dictExamItem.getExamItemName());
                }
                // 使用本次插入返回的主键，避免同科室同名旧项抢占收费映射。
                dictExamItemList = Collections.singletonList(dictExamItem);

                // 插入检查项、收费项关联表
                DictFeeExam dictFeeExam = new DictFeeExam();
                dictFeeExam.setIdFeeItem(dictFeeItem.getIdFeeItem());
                dictFeeExam.setIdExamItem(dictExamItemList.get(0).getIdExamItem());
                dictFeeExam.setOperateTime(DateUtil8.getNowTime_EN());
                dictFeeExam.setIdOperate(operateId);
                dictFeeExam.setOperateName(operateName);

                Example example2 = new Example(DictFeeExam.class);
                example2.createCriteria().andEqualTo("idFeeItem", dictFeeItem.getIdFeeItem())
                        .andEqualTo("idExamItem", dictExamItemList.get(0).getIdExamItem());
                DictFeeExam dictFeeExam1 = dictFeeExamMapper.selectOneByExample(example2);
                if (dictFeeExam1 == null) {
                    int i1 = dictFeeExamMapper.insertSelective(dictFeeExam);
                    if (i1 != 1) {
                        log.error("检查项、收费项关联信息录入失败: {}", examinationItem.getItemName());
                    }
                }
            } else {
                // 插入检查项、收费项关联表
                DictFeeExam dictFeeExam = new DictFeeExam();
                dictFeeExam.setIdFeeItem(dictFeeItem.getIdFeeItem());
                dictFeeExam.setIdExamItem(dictExamItemList.get(0).getIdExamItem());
                dictFeeExam.setOperateTime(DateUtil8.getNowTime_EN());
                dictFeeExam.setIdOperate(operateId);
                dictFeeExam.setOperateName(operateName);

                Example example1 = new Example(DictFeeExam.class);
                example1.createCriteria().andEqualTo("idFeeItem", dictFeeItem.getIdFeeItem())
                        .andEqualTo("idExamItem", dictExamItemList.get(0).getIdExamItem());
                DictFeeExam dictFeeExam1 = dictFeeExamMapper.selectOneByExample(example1);
                if (dictFeeExam1 == null) {
                    int i1 = dictFeeExamMapper.insertSelective(dictFeeExam);
                    if (i1 != 1) {
                        log.error("检查项、收费项关联信息录入失败: {}", examinationItem.getItemName());
                    }
                }
            }
            DictExamItem dictExamItem = dictExamItemList.get(0);
            VocaPatientExamItem vocaPatientExamItem = new VocaPatientExamItem();
            vocaPatientExamItem.setIdPatient(idPatient);
            vocaPatientExamItem.setIdExamItem(dictExamItem.getIdExamItem());
            vocaPatientExamItem.setIdDepart(dictFeeItem.getIdDepart());
            vocaPatientExamItem.setOperateTime(DateUtil8.getNowTime_EN());
            vocaPatientExamItem.setExamItemName(examinationItem.getItemName());
            if ("PACS".equalsIgnoreCase(examinationFormDepartImportBO.getDepartmentType())){
                // 调换描述和检查项值保存位置
                vocaPatientExamItem.setExamItemValue(examinationItem.getItemImageDesc());
                vocaPatientExamItem.setDiagnosticResult(examinationItem.getExamItemValue());
            }else {
                vocaPatientExamItem.setExamItemValue(examinationItem.getExamItemValue());
                vocaPatientExamItem.setDiagnosticResult(examinationItem.getItemImageDesc());
            }

            vocaPatientExamItem.setNote(examinationItem.getExamItemNote());
            vocaPatientExamItem.setInterfaceCode1(examinationItem.getItemCode());
            vocaPatientExamItem.setFeeItemName(dictFeeItem.getFeeItemName());
            vocaPatientExamItem.setRangeValue(examinationItem.getRangeValue());
            vocaPatientExamItem.setUnit(examinationItem.getUnit());
            vocaPatientExamItem.setThirdItemCode(examinationItem.getRptItemCode());
            vocaPatientExamItem.setCheckDoctorNamePic(examinationItem.getCheckDoctorNamePic());
            vocaPatientExamItem.setCheckDoctorName(examinationItem.getCheckDoctorName());
            vocaPatientExamItem.setCheckDate(examinationItem.getCheckDate());
            vocaPatientExamItem.setReviewDoctorNamePic(examinationItem.getReviewDoctorNamePic());
            vocaPatientExamItem.setReviewDoctorName(examinationItem.getReviewDoctorName());
            vocaPatientExamItem.setCheckGroupName(examinationItem.getCheckGroupName());
            vocaPatientExamItem.setImageNumber(examinationItem.getImageNumber());
            vocaPatientExamItem.setCheckNumber(examinationItem.getCheckNumber());
            if (StrUtil.isNotBlank(examinationItem.getItemAbnormalFlag())) {
                vocaPatientExamItem.setLisTag(examinationItem.getItemAbnormalFlag());
                vocaPatientExamItem.setIdSevereLevel(3);
            }
            //查询业务收费项id
            Example example1 = new Example(VocaPatientFeeItem.class);
            example1.createCriteria().andEqualTo("idPatient", idPatient)
                    .andEqualTo("feeItemName", dictFeeItem.getFeeItemName());
            List<VocaPatientFeeItem> vocaPatientFeeItemList = vocaPatientFeeItemMapper.selectByExample(example1);
            if (CollUtil.isNotEmpty(vocaPatientFeeItemList)) {
                vocaPatientExamItem.setIdPatientFeeItem(vocaPatientFeeItemList.get(0).getIdPatientFeeItem());
            } else {
                log.error("检查项信息录入失败: {}，未找到对应的收费项：{}", examinationItem.getItemName(),dictFeeItem.getFeeItemName());
                continue;
            }
            int i = vocaPatientExamItemMapper.insertSelective(vocaPatientExamItem);
            if (i != 1) {
                log.error("检查项信息录入失败: {}", examinationItem.getItemName());
                return;
            } else {
                log.info("检查项信息录入成功：{}", examinationItem.getItemName());
            }
            // 查询检查项id
            Integer idPatientExamItem = null;
            Example example2 = new Example(VocaPatientExamItem.class);
            example2.createCriteria().andEqualTo("idPatient", idPatient)
                    .andEqualTo("examItemName", dictExamItem.getExamItemName())
                    .andEqualTo("idPatientFeeItem", vocaPatientExamItem.getIdPatientFeeItem());

            List<VocaPatientExamItem> oldVocaPatientExamItemList = vocaPatientExamItemMapper.selectByExample(example2);

            if (CollUtil.isNotEmpty(oldVocaPatientExamItemList)) {
                idPatientExamItem = oldVocaPatientExamItemList.get(0).getIdPatientExamItem();
            }
            if (null == idPatientExamItem) {
                log.error("检查项信息录入失败: {}", examinationItem.getItemName());
                continue;
            }
            // 如果属于pacs科室
            if ("PACS".equalsIgnoreCase(examinationFormDepartImportBO.getDepartmentType())) {
                VocaPatientExamItemSign vocapatientexamitemsign = new VocaPatientExamItemSign();
                vocapatientexamitemsign.setIdPatient(idPatient);
                vocapatientexamitemsign.setIdPatientExamItem(idPatientExamItem);
                vocapatientexamitemsign.setExamItemSignName(examinationItem.getItemName());
                vocapatientexamitemsign.setSignValue(examinationItem.getItemImageDesc());
                vocapatientexamitemsign.setIdSevereLevel(0);
                vocapatientexamitemsign.setOperateTime(DateUtil8.getNowTime_EN());
                vocaPatientExamItemSignMapper.insertSelective(vocapatientexamitemsign);
            }
            List<ExamItemCheckUrl> examItemCheckUrls = examinationItem.getExamItemCheckUrls();
            if (CollUtil.isEmpty(examItemCheckUrls)) {
                continue;
            }
            for (ExamItemCheckUrl checkUrlItem : examItemCheckUrls) {
                if (StrUtil.isBlank(checkUrlItem.getExamCheckFileUrl())) {
                    continue;
                }
                String url = checkUrlItem.getExamCheckFileUrl();
                if (!Objects.equals(examinationItem.getIsCalendarData(), 1)){
                    // 历年数据不拉图片
                    url = saveSmb(checkUrlItem.getExamCheckFileUrl());
                }
                VocaPatientExamItemPicture examitemPicture = new VocaPatientExamItemPicture();
                examitemPicture.setIdPatient(vocaPatientExamItem.getIdPatient());
                examitemPicture.setIdPatientExamItem(idPatientExamItem);
                examitemPicture.setIdDepart(vocaPatientExamItem.getIdDepart());
                examitemPicture.setPictureUrl(url);
                examitemPicture.setCollectionTime(DateUtil.now());
                examitemPicture.setFileFrom(1);
                examitemPicture.setIsState("1");
                if (StrUtil.isNotBlank(checkUrlItem.getExamCheckFileType())) {
                    examitemPicture.setFileType(Integer.valueOf(checkUrlItem.getExamCheckFileType()));
                }
                vocaPatientExamItemPictureMapper.insertSelective(examitemPicture);

                List<VocaPatientExamItemPictureConvert> vocaPatientExamItemPictureConvertList = new ArrayList<>();
                VocaPatientExamItemPictureConvert vocaPatientExamItemPictureConvert = new VocaPatientExamItemPictureConvert();
                vocaPatientExamItemPictureConvert.setPictureCode(url);
                vocaPatientExamItemPictureConvert.setPictureUrl(url);
                Operate operate = new Operate();
                operate.setIdOperate(operateId);
                operate.setOperateName(operateName);
                vocaPatientExamItemPictureConvertList.add(form(vocaPatientExamItemPictureConvert, examitemPicture, operate));
                vocaPatientExamItemPictureConvertMapper.batchInsert(vocaPatientExamItemPictureConvertList);
            }
        }
    }

    /**
     * VocaPatientExamItemPictureConvert转换
     * @param vocaPatientExamItemPictureConvert
     * @param vocaPatientExamItemPicture
     * @param operate
     * @return
     */
    private VocaPatientExamItemPictureConvert form(VocaPatientExamItemPictureConvert vocaPatientExamItemPictureConvert, VocaPatientExamItemPicture vocaPatientExamItemPicture,Operate operate) {
        vocaPatientExamItemPictureConvert.setIdDepart(vocaPatientExamItemPicture.getIdDepart());
        vocaPatientExamItemPictureConvert.setIdPatient(vocaPatientExamItemPicture.getIdPatient());
        vocaPatientExamItemPictureConvert.setIdPatientExamItem(vocaPatientExamItemPicture.getIdPatientExamItem());
        vocaPatientExamItemPictureConvert.setIdOperate(operate.getIdOperate());
        vocaPatientExamItemPictureConvert.setOperateName(operate.getOperateName());
        vocaPatientExamItemPictureConvert.setOperateTime(DateUtil8.getNowTime_EN());
        vocaPatientExamItemPictureConvert.setIsState(1);
        vocaPatientExamItemPictureConvert.setFileFrom(2);
        vocaPatientExamItemPicture.setFileType(vocaPatientExamItemPicture.getFileType());
        vocaPatientExamItemPictureConvert.setIdExamItemPicture(vocaPatientExamItemPicture.getIdExamItemPicture());
        return vocaPatientExamItemPictureConvert;
    }


    /**
     * 重置结论信息
     * @param patientCode
     */
    private void resetPatientConclusionInfo(String patientCode) {
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientCode",patientCode)
                .andLessThanOrEqualTo("isState", "5");
        int count = vocapatientMapper.selectCountByExample(example);
        if (count == 1) {
            log.error("体检人信息已存在: {}", patientCode);
            Example example0 = new Example(VocaPatient.class);
            example0.createCriteria().andEqualTo("patientCode", patientCode);
            VocaPatient vocapatient = vocapatientMapper.selectOneByExample(example0);
            // 删除
            Example example1 = new Example(VocaPatientDepart.class);
            example1.createCriteria().andEqualTo("idPatient",vocapatient.getIdPatient());
            vocaPatientDepartMapper.deleteByExample(example1);

            Example example2 = new Example(VocaPatientExamItem.class);
            example2.createCriteria().andEqualTo("idPatient",vocapatient.getIdPatient());
            vocaPatientExamItemMapper.deleteByExample(example2);

            Example example3 = new Example(VocaPatientFeeItem.class);
            example3.createCriteria().andEqualTo("idPatient",vocapatient.getIdPatient());
            vocaPatientFeeItemMapper.deleteByExample(example3);

            Example example4 = new Example(Vocapatientconclusion.class);
            example4.createCriteria().andEqualTo("idPatient",vocapatient.getIdPatient());
            vocapatientconclusionMapper.deleteByExample(example4);

            Example example5 = new Example(VocaPatientExamItemSign.class);
            example5.createCriteria().andEqualTo("idPatient",vocapatient.getIdPatient());
            vocaPatientExamItemSignMapper.deleteByExample(example5);

            vocapatientMapper.deleteByPrimaryKey(vocapatient.getIdPatient());
        } else if (count > 1){
            log.error("体检人编号:{},数量：{}",patientCode,count);
            throw new MyBusinessException(-1, "体检号重复: " + patientCode);
        }
    }

    /**
     * 设置体检人信息
     * @param patientInfoRequest
     * @param examinationFormImportBO
     */
    public void setPatientInfo(PatientInfoRequest patientInfoRequest, ExaminationFormImportBO examinationFormImportBO) {
        // 体检人信息
        if (StrUtil.isBlank(patientInfoRequest.getPatientName())) {
            throw new MyBusinessException(-1,"体检人姓名不能空");
        }
        if (StrUtil.isBlank(patientInfoRequest.getPatientCode())) {
            throw new MyBusinessException(-1,"体检人编号不能空");
        }
        if (StrUtil.isBlank(patientInfoRequest.getAge())) {
            throw new MyBusinessException(-1,"体检人年龄不能空");
        }
        if (!NumberUtil.isNumber(patientInfoRequest.getAge())) {
            throw new MyBusinessException(-1,"体检人年龄不能为非数字");
        }
        if (StrUtil.isBlank(patientInfoRequest.getGender())) {
            throw new MyBusinessException(-1,"体检人性别不能为空");
        }
        if (CollUtil.isEmpty(patientInfoRequest.getDeptInfos())){
            throw new MyBusinessException(-1,"科室数据不能为空");
        }
        // List<DictUser> dictUsers = dictDataService.userListByCache();
        List<DictUser> dictUsers = Lists.newArrayList();
        Map<String, DictUser> userMap = dictUsers.stream().filter(t->StrUtil.isNotBlank(t.getThirdIdUser()))
                .collect(Collectors.toMap(DictUser::getThirdIdUser, Function.identity(), (v1, v2) -> v1));
        Map<String, DictUser> userNameMap = dictUsers.stream().filter(t->StrUtil.isNotBlank(t.getUsername()))
                .collect(Collectors.toMap(DictUser::getUsername, Function.identity(), (v1, v2) -> v1));

        Example example = new Example(SysCodeType.class);
        example.createCriteria().andEqualTo("parentTypeCode", "physical:types");
        List<SysCodeType> physicalList = sysCodeTypeMapper.selectByExample(example);
        Map<String, String> physicalNameMap = physicalList.stream().collect(Collectors.toMap(SysCodeType::getTypeName, SysCodeType::getTypeCode, (v1, v2) -> v1));

        examinationFormImportBO.setStatus(patientInfoRequest.getStatus());
        if (physicalNameMap.containsKey(patientInfoRequest.getPhysicalTypeName())){
            examinationFormImportBO.setPhysicalTypes(physicalNameMap.get(patientInfoRequest.getPhysicalTypeName()));
            examinationFormImportBO.setPhysicalTypesName(patientInfoRequest.getPhysicalTypeName());
        }else if (StrUtil.isBlank(patientInfoRequest.getPhysicalTypeName())){
            examinationFormImportBO.setPhysicalTypes("physical:types:A");
            examinationFormImportBO.setPhysicalTypesName("健康体检");
        } else {
            String py = Py.codeOf(patientInfoRequest.getPhysicalTypeName());
            String type = "physical:types:weining:" + patientInfoRequest.getPhysicalTypes();
            // 新体检类型写入字典
            physicalNameMap.put(patientInfoRequest.getPhysicalTypeName(), type);
            SysCodeType sysCodeType = new SysCodeType();
            sysCodeType.setTypeCode(type);
            sysCodeType.setTypeName(patientInfoRequest.getPhysicalTypeName());
            sysCodeType.setDisplayOrder("99");
            sysCodeType.setBriefCode(py);
            sysCodeType.setIsState("1");
            sysCodeType.setIdOperate(1);
            sysCodeType.setOperateName("管理员");
            sysCodeType.setOperateTime(cn.hutool.core.date.DateUtil.format(new Date(), "yyyy-MM-dd HH:mm:ss"));
            sysCodeType.setTypeLevel(2);
            sysCodeType.setParentTypeCode("physical:types");
            sysCodeTypeMapper.insertSelective(sysCodeType);

            examinationFormImportBO.setPhysicalTypes(type);
            examinationFormImportBO.setPhysicalTypesName(patientInfoRequest.getPhysicalTypeName());
        }

        examinationFormImportBO.setPatientLevel(resolvePeopleTypeCode(patientInfoRequest));
        examinationFormImportBO.setHospitalCode(patientInfoRequest.getHospitalCode());
        examinationFormImportBO.setPatientName(patientInfoRequest.getPatientName());
        examinationFormImportBO.setPatientCode(patientInfoRequest.getPatientCode());
        examinationFormImportBO.setPatientIdCard(StrUtil.isBlank(patientInfoRequest.getIdCard()) ? patientInfoRequest.getPatientCode() : patientInfoRequest.getIdCard());
        if(StrUtil.equals("1", patientInfoRequest.getGender())){
            examinationFormImportBO.setPatientGender("1");
        }else if (StrUtil.equals("2", patientInfoRequest.getGender())){
            examinationFormImportBO.setPatientGender("2");
        }else {
            examinationFormImportBO.setPatientGender("0");
        }

        examinationFormImportBO.setPatientPhone(patientInfoRequest.getPhone());
        if (StrUtil.equals("1", patientInfoRequest.getMarried())){
            examinationFormImportBO.setMarriage("2");
        } else if (StrUtil.equals("0", patientInfoRequest.getMarried())) {
            examinationFormImportBO.setMarriage("1");
        }else {
            examinationFormImportBO.setMarriage("0");
        }

        examinationFormImportBO.setUrgentStatus(patientInfoRequest.getUrgentStatus());
        examinationFormImportBO.setInitialReviewStatus(patientInfoRequest.getInitialReviewStatus());

        Integer firstExamCode = userMap.getOrDefault(patientInfoRequest.getFirstInspectionDoctorId(), new DictUser()).getIdUser();
        examinationFormImportBO.setFirstExamCode(firstExamCode == null ? "" : firstExamCode.toString());
        examinationFormImportBO.setFirstExamTime(formatDateTime(patientInfoRequest.getFirstInspectionTime()));
        examinationFormImportBO.setFirstExamName(patientInfoRequest.getFirstInspectionDoctorName());
        Integer finalExamCode = userMap.getOrDefault(patientInfoRequest.getFinalInspectionDoctorId(), new DictUser()).getIdUser();
        examinationFormImportBO.setFinalExamCode(finalExamCode == null ? "" : finalExamCode.toString());
        examinationFormImportBO.setFinalExamTime(formatDateTime(patientInfoRequest.getFinalInspectionTime()));
        examinationFormImportBO.setFinalExamName(patientInfoRequest.getFinalInspectionDoctorName());
        examinationFormImportBO.setRegisterName(patientInfoRequest.getRegisterName());
        examinationFormImportBO.setPatientPic(saveImage(patientInfoRequest.getPatientCode(), patientInfoRequest.getRegisterTime(),"jpg",patientInfoRequest.getPatientPic()));
        if (patientInfoRequest.getPatientPic() != null){
            examinationFormImportBO.setPic(Base64.getDecoder().decode(patientInfoRequest.getPatientPic().replaceAll("\\s+","")));
        }
        examinationFormImportBO.setFirstInspectionDoctorNamePic(userMap.getOrDefault(patientInfoRequest.getFirstInspectionDoctorId(), new DictUser()).getSignPicUrl());
        examinationFormImportBO.setFinalInspectionDoctorNamePic(userMap.getOrDefault(patientInfoRequest.getFinalInspectionDoctorId(), new DictUser()).getSignPicUrl());
        examinationFormImportBO.setDepartment(patientInfoRequest.getPatientDept());
        if (StrUtil.isNotBlank(patientInfoRequest.getIdCard())){
            try {
                String birthDate = IdcardUtil.getBirthDate(patientInfoRequest.getIdCard()).toString("yyyy-MM-dd");
                examinationFormImportBO.setPatientBirthDate(birthDate);
            }catch (Exception e){
                log.info("解析出身日期失败：{}", e.getMessage());
            }
        }
        examinationFormImportBO.setMedicalHistory(patientInfoRequest.getMedicalHistory());
        String registerTime = patientInfoRequest.getRegisterTime();
        String startExamTime = patientInfoRequest.getStartExamTime();
        String checkFinishTime = patientInfoRequest.getCheckFinishTime();
        if (StrUtil.isNotBlank(registerTime)) {
            registerTime = formatDateTime(registerTime);
        }
        if (StrUtil.isNotBlank(startExamTime)) {
            startExamTime = formatDateTime(startExamTime);
        }
        if (StrUtil.isNotBlank(checkFinishTime)) {
            checkFinishTime = formatDateTime(checkFinishTime);
        }
        //科室信息
        List<DeptInfoRequest> deptInfos = patientInfoRequest.getDeptInfos();
        examinationFormImportBO.setAge(patientInfoRequest.getAge());
        examinationFormImportBO.setRegisterTime(registerTime);
        examinationFormImportBO.setStartExamTime(startExamTime);
        examinationFormImportBO.setCheckFinishTime(StrUtil.isBlank(checkFinishTime) ? DateUtil.now() : checkFinishTime);
        examinationFormImportBO.setThirdUniquePatientNumber(patientInfoRequest.getUniquePatientNumber());
        examinationFormImportBO.setOrderCode(patientInfoRequest.getOrderCode());
        if (patientInfoRequest.getOrgInfo() != null) {
            examinationFormImportBO.setOrgId(patientInfoRequest.getOrgInfo().getOrgId());
            examinationFormImportBO.setOrgName(patientInfoRequest.getOrgInfo().getOrgName());
        }
        examinationFormImportBO.setIdGroup(patientInfoRequest.getGroupCode());


        List<ExaminationFormDepartImportBO> hospitalDepartmentList = new ArrayList<>();

        for (DeptInfoRequest deptInfo : deptInfos) {
            if (StrUtil.isBlank(deptInfo.getDeptId())) {
                throw new MyBusinessException(-1,"科室id不能为空");
            }
            if (StrUtil.isBlank(deptInfo.getDeptName())) {
                throw new MyBusinessException(-1,"科室名称不能为空");
            }
            ExaminationFormDepartImportBO examinationFormDepartImportBO = new ExaminationFormDepartImportBO();
            String departmentCode = StrUtil.isBlank(deptInfo.getDeptId()) ? deptInfo.getDeptCode() : deptInfo.getDeptId();
            examinationFormDepartImportBO.setDepartmentCode(StrUtil.trim(departmentCode));
            examinationFormDepartImportBO.setDepartmentName(deptInfo.getDeptName());
            examinationFormDepartImportBO.setDoctorCode(deptInfo.getDoctorCode());
            examinationFormDepartImportBO.setIsCheck(deptInfo.getIsCheck());
            if ("PACS".equalsIgnoreCase(deptInfo.getDepartType())) {
                examinationFormDepartImportBO.setDepartmentType("PACS");
            } else if ("LIS".equalsIgnoreCase(deptInfo.getDepartType())) {
                examinationFormDepartImportBO.setDepartmentType("LIS");
            } else {
                log.error("科室类型不匹配: {}",deptInfo.getDepartType());
                examinationFormDepartImportBO.setDepartmentType("OTHER");
            }
            examinationFormDepartImportBO.setDepartmentSummary(deptInfo.getSummary());
            examinationFormDepartImportBO.setDepartmentSummaryTime(formatDateTime(deptInfo.getSummaryTime()));
            examinationFormDepartImportBO.setDisplayOrder(deptInfo.getSortNo());
            // 收费项
            setFeeItems(userNameMap, patientInfoRequest.getPatientCode(), deptInfo, examinationFormDepartImportBO);
            mergePacsSingleExamFeeItems(patientInfoRequest.getPatientCode(), examinationFormDepartImportBO);
            hospitalDepartmentList.add(examinationFormDepartImportBO);
        }
        examinationFormImportBO.setHospitalDepartmentList(hospitalDepartmentList);
        examinationFormImportBO.setConclusionAndSuggest(patientInfoRequest.getConclusionAndSuggest());
        examinationFormImportBO.setHealthGuidance(patientInfoRequest.getHealthGuidance());
        examinationFormImportBO.setThirdReportMd5(patientInfoRequest.getThirdReportMd5());
    }

    private Integer resolvePeopleTypeCode(PatientInfoRequest patientInfoRequest) {
        String physicalTypeName = normalizePeopleTypeName(patientInfoRequest.getPhysicalTypeName());
        if (StrUtil.isBlank(physicalTypeName)) {
            return null;
        }

        Example example = new Example(SysCodeType.class);
        example.createCriteria()
                .andEqualTo("parentTypeCode", "peopleType")
                .andEqualTo("typeName", physicalTypeName);
        SysCodeType peopleType = sysCodeTypeMapper.selectOneByExample(example);
        if (peopleType != null) {
            return parsePeopleTypeCode(peopleType.getTypeCode(), physicalTypeName);
        }

        synchronized (PEOPLE_TYPE_LOCK) {
            Example peopleTypeExample = new Example(SysCodeType.class);
            peopleTypeExample.createCriteria().andEqualTo("parentTypeCode", "peopleType");
            List<SysCodeType> peopleTypes = sysCodeTypeMapper.selectByExample(peopleTypeExample);
            int nextTypeCode = calculateNextPeopleTypeCode(peopleTypes);

            Example checkExample = new Example(SysCodeType.class);
            checkExample.createCriteria()
                    .andEqualTo("parentTypeCode", "peopleType")
                    .andEqualTo("typeName", physicalTypeName);
            SysCodeType existingPeopleType = sysCodeTypeMapper.selectOneByExample(checkExample);
            if (existingPeopleType != null) {
                return parsePeopleTypeCode(existingPeopleType.getTypeCode(), physicalTypeName);
            }

            SysCodeType sysCodeType = new SysCodeType();
            sysCodeType.setTypeCode(String.valueOf(nextTypeCode));
            sysCodeType.setTypeName(physicalTypeName);
            sysCodeType.setDisplayOrder("99");
            sysCodeType.setBriefCode(Py.codeOf(physicalTypeName));
            sysCodeType.setIsState("1");
            sysCodeType.setIdOperate(1);
            sysCodeType.setOperateName("管理员");
            sysCodeType.setOperateTime(cn.hutool.core.date.DateUtil.format(new Date(), "yyyy-MM-dd HH:mm:ss"));
            sysCodeType.setTypeLevel(2);
            sysCodeType.setParentTypeCode("peopleType");
            sysCodeTypeMapper.insertSelective(sysCodeType);
            return nextTypeCode;
        }
    }

    private String normalizePeopleTypeName(String physicalTypeName) {
        String normalizedName = StrUtil.trim(physicalTypeName);
        return StrUtil.isBlank(normalizedName) ? null : normalizedName;
    }

    private Integer calculateNextPeopleTypeCode(List<SysCodeType> peopleTypes) {
        return peopleTypes.stream()
                .map(SysCodeType::getTypeCode)
                .filter(StrUtil::isNumeric)
                .mapToInt(Integer::parseInt)
                .max()
                .orElse(0) + 1;
    }

    private Integer parsePeopleTypeCode(String typeCode, String physicalTypeName) {
        if (!StrUtil.isNumeric(typeCode)) {
            throw new MyBusinessException(-1, "peopleType编码不是纯数字: " + physicalTypeName);
        }
        return Integer.parseInt(typeCode);
    }

    /**
     * 保存文件返回url
     * @param fileName
     * @param fileType
     * @param base64
     * @return
     */
    private String saveImage(String fileName, String date, String fileType, String base64) {
        if (StrUtil.isBlank(base64)){
            return "";
        }
        if (StrUtil.isBlank(date)){
            date = "20000101";
        }else {
            date = DateUtil.parse(date).toString("yyyyMMdd");
        }

        String filePath = StrUtil.format("{}/{}/{}.{}", localDir, date, fileName, fileType);
        if (!Files.exists(Paths.get(filePath))) {
            byte[] decodedBytes = Base64.getDecoder().decode(base64.replaceAll("\\s+",""));
            FileUtil.writeBytes(decodedBytes, filePath);
        }

        return StrUtil.format("{}/staticfiles/{}/{}.{}", weiningApiProperties.getFileHost(), date, fileName, fileType);
    }

    private String formatDateTime(String dateTime) {
        if (StrUtil.isBlank(dateTime)){
            return "";
        }
        // 定义输入和输出的日期时间格式
        try {
            return DateUtil.parse(dateTime, "yyyyMMddHH:mm:ss", "yyyy/MM/dd HH:mm:ss", "yyyy-MM-dd HH:mm")
                    .toString("yyyy-MM-dd HH:mm:ss");
        } catch (Exception e) {

        }
        try {
            return DateUtil.parse(dateTime).toString("yyyy-MM-dd HH:mm:ss");
        } catch (Exception e) {
            log.error("解析时间异常：{}, {}" ,dateTime , e.getMessage());
            return "";
        }
    }


    /**
     * 设置收费项
     * @param deptInfo
     * @param examinationFormDepartImportBO
     */
    private void setFeeItems(Map<String, DictUser> userNameMap, String patientCode, DeptInfoRequest deptInfo, ExaminationFormDepartImportBO examinationFormDepartImportBO) {
        List<FeeItemInfoRequest> feeItemInfos = deptInfo.getFeeItemInfos();
        if (CollUtil.isEmpty(feeItemInfos)) {
            return;
        }
        List<ExaminationFormFeeItemImportBO> examinationFormFeeItemImportBOS = new ArrayList<>();
        for (FeeItemInfoRequest feeItemInfo : feeItemInfos) {

            ExaminationFormFeeItemImportBO examinationFormFeeItemImportBO = new ExaminationFormFeeItemImportBO();

            if (StrUtil.isBlank(feeItemInfo.getFeeItemId())) {
                throw new MyBusinessException(-1,"收费项id不能为空");
            }
            if (StrUtil.isBlank(feeItemInfo.getFeeItemName())) {
                throw new MyBusinessException(-1,"收费项名称不能为空");
            }
            examinationFormFeeItemImportBO.setFeeItemCode(StrUtil.isNotBlank(feeItemInfo.getFeeItemCode())
                    ? StrUtil.trim(feeItemInfo.getFeeItemCode())
                    : feeItemInfo.getFeeItemId());
            examinationFormFeeItemImportBO.setFeeItemName(feeItemInfo.getFeeItemName());
            examinationFormFeeItemImportBO.setIsState(feeItemInfo.getIsState());
            // 收费项小结优先用 fee 自身；为空时回退科室小结（卫宁通常只给科室小结，且科室下通常仅一个收费项）。
            examinationFormFeeItemImportBO.setSummary(
                    StrUtil.isNotBlank(feeItemInfo.getSummary())
                            ? feeItemInfo.getSummary()
                            : examinationFormDepartImportBO.getDepartmentSummary());
            examinationFormFeeItemImportBO.setCheckDate(formatDateTime(feeItemInfo.getCheckDate()));
            String checkDoctorNamePic = StrUtil.format("{}_{}_CheckDoctorNamePic", patientCode, feeItemInfo.getFeeItemId());
            examinationFormFeeItemImportBO.setCheckDoctorNamePic(userNameMap.getOrDefault(feeItemInfo.getReviewDoctorName(), new DictUser()).getSignPicUrl());
            examinationFormFeeItemImportBO.setCheckDoctorName(feeItemInfo.getCheckDoctorName());
            examinationFormFeeItemImportBO.setReviewDoctorName(feeItemInfo.getReviewDoctorName());
            String reviewDoctorNamePic = StrUtil.format("{}_{}_ReviewDoctorNamePic", patientCode, feeItemInfo.getFeeItemId());
            examinationFormFeeItemImportBO.setReviewDoctorNamePic(userNameMap.getOrDefault(feeItemInfo.getReviewDoctorName(), new DictUser()).getSignPicUrl());
            examinationFormFeeItemImportBO.setDisplayOrder(feeItemInfo.getSortNo());
            examinationFormFeeItemImportBO.setIsCheck(examinationFormDepartImportBO.getIsCheck());
            examinationFormFeeItemImportBO.setDeclined(feeItemInfo.getDeclined());
            examinationFormFeeItemImportBO.setForceEnd(feeItemInfo.getForceEnd());
            // 设置检查项
            setExamItems(userNameMap, patientCode, feeItemInfo, examinationFormFeeItemImportBO, examinationFormDepartImportBO);
            examinationFormFeeItemImportBOS.add(examinationFormFeeItemImportBO);
        }
        examinationFormDepartImportBO.setExaminationFormFeeItemImportBOList(examinationFormFeeItemImportBOS);
    }

    /**
     * 设置检查项
     * @param feeItemInfoRequest
     * @param examinationFormFeeItemImportBO
     */
    private void setExamItems(Map<String, DictUser> userNameMap, String patientCode, FeeItemInfoRequest feeItemInfoRequest, ExaminationFormFeeItemImportBO examinationFormFeeItemImportBO, ExaminationFormDepartImportBO examinationFormDepartImportBO) {

        List<ExaminationFormItemImportBO> examinationFormItemImportBOS = new ArrayList<>();

        List<ExamItemInfoRequest> examItemInfos = feeItemInfoRequest.getExamItemInfos();
        if (CollUtil.isEmpty(examItemInfos)) {
            return;
        }

        for (ExamItemInfoRequest examItemInfo : examItemInfos) {
            ExaminationFormItemImportBO examinationFormItemImportBO = new ExaminationFormItemImportBO();
            if (StrUtil.isBlank(examItemInfo.getExamItemId())) {
                throw new MyBusinessException(-1,"检查项id不能为空");
            }
            if (StrUtil.isBlank(examItemInfo.getExamItemName())) {
                throw new MyBusinessException(-1,"检查项名称不能为空");
            }
            examinationFormItemImportBO.setItemCode(examItemInfo.getExamItemId());
            examinationFormItemImportBO.setItemName(examItemInfo.getExamItemName());
            examinationFormItemImportBO.setItemCheckResult(StrUtil.isBlank(examItemInfo.getExamItemValue()) ? examItemInfo.getExamItemSummary() : examItemInfo.getExamItemValue());
            examinationFormItemImportBO.setExamItemValue(examItemInfo.getExamItemValue());
            examinationFormItemImportBO.setExamItemSummary(examItemInfo.getExamItemSummary());
            log.info("【setExamItems】科室类型={}，收费项={}，检查项={}，examItemValue={}，examItemSummary={}",
                    examinationFormDepartImportBO.getDepartmentType(),
                    examinationFormFeeItemImportBO.getFeeItemName(),
                    examItemInfo.getExamItemName(),
                    StrUtil.sub(examItemInfo.getExamItemValue(), 0, 50),
                    examItemInfo.getExamItemSummary());
            examinationFormItemImportBO.setRangeValue(examItemInfo.getRangeValue());
            if (StrUtil.equals(examinationFormDepartImportBO.getDepartmentType(), "PACS")){
                examinationFormItemImportBO.setItemImageDesc(examItemInfo.getExamItemView());// 影像描述
            }
            examinationFormItemImportBO.setCheckDate(formatDateTime(examItemInfo.getCheckDate()));
            String checkDoctorNamePic = StrUtil.format("{}_{}_CheckDoctorNamePic", patientCode, examItemInfo.getExamItemId());
            examinationFormItemImportBO.setCheckDoctorNamePic(userNameMap.getOrDefault(examItemInfo.getCheckDoctorName(), new DictUser()).getSignPicUrl());
            examinationFormItemImportBO.setCheckDoctorName(examItemInfo.getCheckDoctorName());
            examinationFormItemImportBO.setReviewDoctorName(examItemInfo.getReviewDoctorName());
            String reviewDoctorNamePic = StrUtil.format("{}_{}_ReviewDoctorNamePic", patientCode, examItemInfo.getExamItemId());
            examinationFormItemImportBO.setReviewDoctorNamePic(userNameMap.getOrDefault(examItemInfo.getReviewDoctorName(), new DictUser()).getSignPicUrl());
            examinationFormItemImportBO.setImageNumber(examItemInfo.getImageNumber());
            examinationFormItemImportBO.setCheckGroupName(examItemInfo.getCheckGroupName());
            examinationFormItemImportBO.setCheckNumber(examItemInfo.getCheckNumber());
            examinationFormItemImportBO.setExamItemNote(examItemInfo.getExamItemNote());
            examinationFormItemImportBO.setItemAbnormalFlag(examItemInfo.getExamItemLisTag());
            examinationFormItemImportBO.setAbnormalFlag(examItemInfo.getAbnormalFlag());
            examinationFormItemImportBO.setRangeMinValue(examItemInfo.getRangeMinValue());
            examinationFormItemImportBO.setRangeMaxValue(examItemInfo.getRangeMaxValue());
            examinationFormItemImportBO.setDisplayOrder(examItemInfo.getSortNo());
            //查找字典维护的单位，如果维护了取维护的
            Example example = new Example(DictExamItem.class);
            example.createCriteria().andEqualTo("examItemName", examItemInfo.getExamItemName());
            List<DictExamItem> dictExamItemList = dictExamItemMapper.selectByExample(example);
            if (CollUtil.isNotEmpty(dictExamItemList)) {
                DictExamItem dictExamItem = dictExamItemList.get(0);
                if (StrUtil.isNotBlank(dictExamItem.getUnit())) {
                    examinationFormItemImportBO.setUnit(dictExamItem.getUnit());
                } else {
                    examinationFormItemImportBO.setUnit(examItemInfo.getUnit());
                }
            } else {
                examinationFormItemImportBO.setUnit(examItemInfo.getUnit());
            }
            Integer danger = 2;
            if (StrUtil.equals("1", examItemInfo.getDanger())) {
                danger = 1;
            }
            examinationFormItemImportBO.setDanger(danger);
            examinationFormItemImportBO.setExamItemOperateName(examItemInfo.getExamItemOperateName());
            examinationFormItemImportBO.setExamItemOperateTime(formatDateTime(examItemInfo.getExamItemOperateTime()));

            if (CollUtil.isNotEmpty(examItemInfo.getExamItemCheckUrls())){
                for (ExamItemCheckUrl examItemCheckUrl : examItemInfo.getExamItemCheckUrls()) {
                    examItemCheckUrl.setExamCheckFileType(getFileTypeByUrl(examItemCheckUrl.getExamCheckFileUrl()));
                }
            }
            examinationFormItemImportBO.setExamItemCheckUrls(examItemInfo.getExamItemCheckUrls());
            examinationFormItemImportBOS.add(examinationFormItemImportBO);
        }
        examinationFormFeeItemImportBO.setExaminationItemList(examinationFormItemImportBOS);
    }

    /**
     * 卫宁 PACS 存在多个收费项承载同一合项结果的情况，入库前合并为一个收费项，避免影响现有录入逻辑。
     * 合并依据：同一检查项名 + 同一所见/结果（不比较收费项名，因体软常把合项结果复制到多个不同名收费项下）。
     */
    private void mergePacsSingleExamFeeItems(String patientCode, ExaminationFormDepartImportBO departImportBO) {
        if (departImportBO == null || !"PACS".equalsIgnoreCase(departImportBO.getDepartmentType())) {
            return;
        }
        List<ExaminationFormFeeItemImportBO> feeItemList = departImportBO.getExaminationFormFeeItemImportBOList();
        if (CollUtil.isEmpty(feeItemList) || feeItemList.size() < 2) {
            return;
        }

        Map<String, List<ExaminationFormFeeItemImportBO>> mergeGroupMap = new LinkedHashMap<>();
        for (ExaminationFormFeeItemImportBO feeItem : feeItemList) {
            String mergeKey = buildPacsFeeItemMergeKey(feeItem);
            if (StrUtil.isBlank(mergeKey)) {
                continue;
            }
            mergeGroupMap.computeIfAbsent(mergeKey, key -> new ArrayList<>()).add(feeItem);
        }

        if (mergeGroupMap.values().stream().noneMatch(group -> group.size() > 1)) {
            return;
        }

        List<ExaminationFormFeeItemImportBO> mergedFeeItemList = new ArrayList<>();
        Set<String> handledMergeKeys = new HashSet<>();
        for (ExaminationFormFeeItemImportBO feeItem : feeItemList) {
            String mergeKey = buildPacsFeeItemMergeKey(feeItem);
            if (StrUtil.isBlank(mergeKey)) {
                mergedFeeItemList.add(feeItem);
                continue;
            }
            List<ExaminationFormFeeItemImportBO> sameGroupFeeItems = mergeGroupMap.get(mergeKey);
            if (sameGroupFeeItems == null || sameGroupFeeItems.size() <= 1) {
                mergedFeeItemList.add(feeItem);
                continue;
            }
            if (!handledMergeKeys.add(mergeKey)) {
                continue;
            }
            ExaminationFormFeeItemImportBO mergedFeeItem = buildMergedPacsFeeItem(patientCode, departImportBO, sameGroupFeeItems);
            mergedFeeItemList.add(mergedFeeItem);
        }
        departImportBO.setExaminationFormFeeItemImportBOList(mergedFeeItemList);
    }

    private String buildPacsFeeItemMergeKey(ExaminationFormFeeItemImportBO feeItem) {
        ExaminationFormItemImportBO examItem = getOnlyExamItem(feeItem);
        String pacsResult = getPacsMergeResult(examItem);
        if (examItem == null || StrUtil.isBlank(examItem.getItemName()) || StrUtil.isBlank(pacsResult)) {
            return null;
        }
        // 不以收费项名区分：卫宁合项场景下收费项名不同但检查项名+结果相同，应合并
        return StrUtil.trim(examItem.getItemName()) + "\u0001" + StrUtil.trim(pacsResult);
    }

    private String getPacsMergeResult(ExaminationFormItemImportBO examItem) {
        if (examItem == null) {
            return null;
        }
        return StrUtil.isNotBlank(examItem.getItemImageDesc()) ? examItem.getItemImageDesc() : examItem.getExamItemValue();
    }

    private ExaminationFormItemImportBO getOnlyExamItem(ExaminationFormFeeItemImportBO feeItem) {
        if (feeItem == null || feeItem.getExaminationItemList() == null || feeItem.getExaminationItemList().size() != 1) {
            return null;
        }
        return feeItem.getExaminationItemList().get(0);
    }

    private ExaminationFormFeeItemImportBO buildMergedPacsFeeItem(String patientCode,
                                                                  ExaminationFormDepartImportBO departImportBO,
                                                                  List<ExaminationFormFeeItemImportBO> sameGroupFeeItems) {
        ExaminationFormFeeItemImportBO mergedFeeItem = sameGroupFeeItems.get(0);
        ExaminationFormItemImportBO mergedExamItem = getOnlyExamItem(mergedFeeItem);
        // 合并后收费项名必须用检查项名（合项名），不能沿用组内某一原收费项名
        String newFeeItemName = mergedExamItem == null ? "" : StrUtil.trim(mergedExamItem.getItemName());
        if (StrUtil.isBlank(newFeeItemName)) {
            newFeeItemName = StrUtil.trim(mergedFeeItem.getFeeItemName());
        }
        String newFeeItemCode = buildMergedPacsFeeItemCode(patientCode, departImportBO, newFeeItemName);
        List<ExamItemCheckUrl> mergedCheckUrls = mergeExamItemCheckUrls(sameGroupFeeItems);
        String mergedFeeGroups = sameGroupFeeItems.stream()
                .map(ExaminationFormFeeItemImportBO::getFeeItemCode)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.joining(","));
        String originalFeeItemLog = buildMergedOriginalFeeItemLog(sameGroupFeeItems);

        mergedFeeItem.setFeeItemName(newFeeItemName);
        mergedFeeItem.setFeeItemCode(newFeeItemCode);
        mergedFeeItem.setFeeGroups(mergedFeeGroups);
        if (mergedExamItem != null) {
            mergedExamItem.setExamItemCheckUrls(mergedCheckUrls);
            mergedFeeItem.setExaminationItemList(Collections.singletonList(mergedExamItem));
        }

        log.info("【PACS收费项合并】体检号={}，科室={}，检查项={}，原收费项={}，新收费项={}，新编码={}，图片数={}",
                patientCode,
                departImportBO.getDepartmentName(),
                newFeeItemName,
                originalFeeItemLog,
                newFeeItemName,
                newFeeItemCode,
                mergedCheckUrls.size());
        return mergedFeeItem;
    }

    private String buildMergedPacsFeeItemCode(String patientCode, ExaminationFormDepartImportBO departImportBO, String newFeeItemName) {
        String rawCode = Py.codeOf(newFeeItemName);
        String englishCode = rawCode == null ? "" : rawCode.replaceAll("[^A-Za-z]", "").toUpperCase();
        if (StrUtil.isBlank(englishCode)) {
            throw new MyBusinessException(-1, StrUtil.format("体检号{}，科室{}，PACS合并收费项{}生成英文编码为空",
                    patientCode, departImportBO == null ? "" : departImportBO.getDepartmentName(), newFeeItemName));
        }
        return englishCode.length() > 10 ? englishCode.substring(0, 10) : englishCode;
    }

    /**
     * 合项检查项名很长时，全量拼音首字母会撑爆 BriefCode 字段；截断避免字典插入失败。
     */
    private String briefCodeOf(String name) {
        String code = Py.codeOf(name);
        if (StrUtil.isBlank(code)) {
            return code;
        }
        return code.length() > 50 ? code.substring(0, 50) : code;
    }

    private List<ExamItemCheckUrl> mergeExamItemCheckUrls(List<ExaminationFormFeeItemImportBO> sameGroupFeeItems) {
        List<ExamItemCheckUrl> mergedCheckUrls = new ArrayList<>();
        Set<String> mergedUrlSet = new HashSet<>();
        for (ExaminationFormFeeItemImportBO feeItem : sameGroupFeeItems) {
            ExaminationFormItemImportBO examItem = getOnlyExamItem(feeItem);
            if (examItem == null || CollUtil.isEmpty(examItem.getExamItemCheckUrls())) {
                continue;
            }
            for (ExamItemCheckUrl checkUrl : examItem.getExamItemCheckUrls()) {
                if (checkUrl == null || StrUtil.isBlank(checkUrl.getExamCheckFileUrl())) {
                    continue;
                }
                if (mergedUrlSet.add(checkUrl.getExamCheckFileUrl())) {
                    mergedCheckUrls.add(checkUrl);
                }
            }
        }
        return mergedCheckUrls;
    }

    private String buildMergedOriginalFeeItemLog(List<ExaminationFormFeeItemImportBO> sameGroupFeeItems) {
        return sameGroupFeeItems.stream()
                .map(feeItem -> StrUtil.format("{}:{}", feeItem.getFeeItemCode(), feeItem.getFeeItemName()))
                .collect(Collectors.joining(","));
    }

    private String saveSmb(String examCheckFileUrl) {
        if (StrUtil.isBlank(examCheckFileUrl)) {
            return null;
        }

        // 已经是HTTP URL（OCR增强阶段已转换过），直接返回，避免重复处理
        if (StrUtil.startWithIgnoreCase(examCheckFileUrl, "http://")
                || StrUtil.startWithIgnoreCase(examCheckFileUrl, "https://")) {
            return examCheckFileUrl;
        }

        // 0. 先查缓存，避免重复处理相同的URL
        if (SMB_URL_CACHE.containsKey(examCheckFileUrl)) {
            String cachedUrl = SMB_URL_CACHE.get(examCheckFileUrl);
            log.debug("[saveSmb] 命中缓存，跳过处理: {}", examCheckFileUrl);
            return StrUtil.blankToDefault(cachedUrl, null);
        }

        // 1. UNC 路径转 SMB URL：反斜杠 → 正斜杠 → 折叠连续斜杠 → 补 smb: 前缀
        // \\\\isilon.eastrj.com\\TJ_REPORT\\xxx.jpg
        // → smb://isilon.eastrj.com/TJ_REPORT/xxx.jpg
        String normalized = examCheckFileUrl.replace("\\", "/").replaceAll("/{2,}", "/");
        String smbUrl = "smb:/".concat(normalized);

        // 2. 提取域名之后的完整相对路径（跳过 smb://host/ 部分）
        // smb://isilon.eastrj.com/TJ_REPORT/体检图片/2025/8/7/xxx.jpg
        // → TJ_REPORT/体检图片/2025/8/7/xxx.jpg
        int pathStart = smbUrl.indexOf("/", "smb://".length());
        if (pathStart < 0) {
            log.warn("[saveSmb] SMB URL格式异常，无法提取路径: {}", smbUrl);
            SMB_URL_CACHE.put(examCheckFileUrl, ""); // 缓存失败结果，避免重试
            return null;
        }
        String relativePath = smbUrl.substring(pathStart + 1); // 去掉开头的 /

        // 3. 构建本地路径，先检查本地缓存（提前到网络请求之前，避免不必要的 SMB 连接）
        String filePath = StrUtil.format("{}/{}/{}", localDir, "wj", relativePath);
        File localFile = new File(filePath);

        if (localFile.exists() && localFile.isFile() && localFile.length() > 0) {
            String httpUrl = weiningApiProperties.getFileHost() + "/staticfiles/wj/" + relativePath;
            SMB_URL_CACHE.put(examCheckFileUrl, httpUrl); // 缓存结果
            log.info("[saveSmb] 本地文件已存在，跳过SMB下载: {}", httpUrl);
            return httpUrl;
        }

        log.info("[saveSmb] 开始下载SMB文件: {}", smbUrl);

        // 4. 连接 SMB 下载文件
        try {

            CIFSContext baseContext = SingletonContext.getInstance();
            CIFSContext authContext = baseContext.withCredentials(
                    new NtlmPasswordAuthenticator(
                            weiningApiProperties.getSmbDomain(),
                            weiningApiProperties.getSmbUserName(),
                            weiningApiProperties.getSmbPassWord()));
            SmbFile smbFile = new SmbFile(smbUrl, authContext);

            if (!smbFile.exists() || !smbFile.isFile()) {
                log.warn("[saveSmb] SMB文件不存在: {}", smbUrl);
                SMB_URL_CACHE.put(examCheckFileUrl, ""); // 缓存失败结果
                return null;
            }

            InputStream inputStream = new BufferedInputStream(new SmbFileInputStream(smbFile));
            FileUtil.writeFromStream(inputStream, localFile);
            log.info("[saveSmb] 文件下载完成: {}", filePath);

            // 5. 返回 HTTP URL
            String httpUrl = weiningApiProperties.getFileHost() + "/staticfiles/wj/" + relativePath;
            SMB_URL_CACHE.put(examCheckFileUrl, httpUrl); // 缓存成功结果
            log.info("[saveSmb] 返回HTTP URL: {}", httpUrl);
            return httpUrl;

        } catch (Exception e) {
            log.error("[saveSmb] SMB文件下载失败, smbUrl={}", smbUrl, e);
            SMB_URL_CACHE.put(examCheckFileUrl, ""); // 缓存失败结果
            return null;
        }
    }


    private String getFileTypeByUrl(String url) {
        if (StrUtil.isBlank(url)) {
            return "0";
        }

        String lowerUrl = url.toLowerCase();

        // 判断是否为图片格式
        if (lowerUrl.endsWith(".jpg") || lowerUrl.endsWith(".jpeg") ||
                lowerUrl.endsWith(".png") || lowerUrl.endsWith(".gif") ||
                lowerUrl.endsWith(".bmp") || lowerUrl.endsWith(".webp") ||
                lowerUrl.contains("image/")) {
            return "1";
        }

        // 判断是否为PDF格式
        if (lowerUrl.endsWith(".pdf") || lowerUrl.contains("application/pdf")) {
            return "2";
        }

        // 默认为未知类型
        return "0";
    }
    /**
     * 报告数据更新到redis
     * @param patientInfoRequest
     */
    private void exportInitDataToRedis(PatientInfoRequest patientInfoRequest) {
        threadPoolTaskExecutor.execute(() -> {
            try {
                // 保存到redis中，方便后续导出问题报告
                JSONObject patientInfoJson = new JSONObject(patientInfoRequest);
                redisUtil.hset(VERIFY_ITEM,patientInfoRequest.getPatientCode(), patientInfoJson.toString(), EXPIRE_TIME);

            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    @Override
    public void importPatientExamData(PatientInfoRequest patientInfoRequest, Boolean syncConclusion, Boolean syncStatus) {

    }

    @Override
    public List<PatientCodeResponse> queryReportNo(QueryPatientCodeRequest queryPatientCodeRequest) {
        QueryReportNoRequestParam requestParam = new QueryReportNoRequestParam();
        requestParam.setStartDate(queryPatientCodeRequest.getStartTime());
        requestParam.setEndDate(queryPatientCodeRequest.getEndTime());
        requestParam.setState(queryPatientCodeRequest.getState());
        try {
            String url = weiningApiProperties.getApiHost() + ThirdConstant.API_PATIENT_EXAM_BY_ID;
            ThirdApiResponse<List<PatientCodeResponse>> response = httpRequestUtil.sendPost(url, requestParam, new TypeReference<ThirdApiResponse<List<PatientCodeResponse>>>(){}, "查询体检编号", weiningApiProperties.isIgnoreSslVerify());
            if (response.getCode() == 200){
                return response.getRsp();
            }else {
                log.info("查询体检编号失败");
            }
        }catch (Exception e){
            log.info("查询体检编号异常");
        }
        return Lists.newArrayList();
    }

    public List<PatientStatusDTO> getPatientStatusRequestList(List<String> patientCodes) {
        if (CollUtil.isEmpty(patientCodes)){
            return Lists.newArrayList();
        }

        try {
            String url = weiningApiProperties.getApiHost() + ThirdConstant.API_PATIENT_STATUS;
            ThirdApiResponse<List<PatientStatusDTO>> response = httpRequestUtil.sendPostNotPrintResponseBody(url, patientCodes, new TypeReference<ThirdApiResponse<List<PatientStatusDTO>>>(){}, "查询体检人状态", weiningApiProperties.isIgnoreSslVerify());
            if (response.getCode() == 200){
                return response.getRsp();
            }else {
                log.info("查询体检人状态失败");
            }
        }catch (Exception e){
            log.error("查询体检人状态异常",e);
        }
        return Lists.newArrayList();
    }
    @Override
    public PatientInfoDataResponse getPatientInfoRequestList(QueryPatientCodeRequest queryPatientCodeRequest) {
        PatientExamResultRequestParam patientExamResultRequestParam = new PatientExamResultRequestParam();
        patientExamResultRequestParam.setPageSize(queryPatientCodeRequest.getPageSize());
        patientExamResultRequestParam.setPageNum(queryPatientCodeRequest.getPageNum());
        patientExamResultRequestParam.setStartDate(queryPatientCodeRequest.getStartTime());
        patientExamResultRequestParam.setEndDate(queryPatientCodeRequest.getEndTime());
        patientExamResultRequestParam.setState(queryPatientCodeRequest.getState() != null ? String.valueOf(queryPatientCodeRequest.getState()) : "");
        patientExamResultRequestParam.setPatientCodes(queryPatientCodeRequest.getPatientCodes());
        try {
            String url = weiningApiProperties.getApiHost() + ThirdConstant.API_PATIENT_EXAM_RESULT_QUERY;
            ThirdApiResponse<PatientInfoDataResponse> response = httpRequestUtil.sendPostNotPrintResponseBody(url, patientExamResultRequestParam, new TypeReference<ThirdApiResponse<PatientInfoDataResponse>>(){}, "查询体检人列表", weiningApiProperties.isIgnoreSslVerify());
            if (response.getCode() == 200){
                return response.getRsp();
            }else {
                log.info("查询体检人列表失败");
            }
        }catch (Exception e){
            log.info("查询体检人列表异常");
        }
        return null;
    }

    @Override
    public void pullReportByCondition(QueryPatientCodeRequest queryPatientCodeRequest) {

    }

    @Override
    public Boolean checkExamItemConsistency(ExaminationFormImportBO examinationFormImportBO, List<VocaPatientExamItem> vocaPatientExamItemList) {
        return null;
    }

    /**
     * 初检推送
     * @return
     */
    public ApiResponse pushInitialReport(ReportPushDTO dto) {
        return pushReport(dto, "2");
    }

    /**
     * 终检推送
     * @param
     * @return
     */
    public ApiResponse pushFinalReport(ReportPushDTO dto) {
        return pushReport(dto, "3");
    }

    public ApiResponse pushReport(ReportPushDTO dto, String status) {
        ThreadLocalUtil.setMsg(dto.getPatientCode());
        if (dto.getIdPatient() == null) {
            return ApiResponse.fail("idPatient为空");
        }
        /*VocaPatient vocaPatient = vocapatientMapper.selectByPrimaryKey(idPatient);
        if (vocaPatient == null) {
            return ApiResponse.fail("未找到体检人信息");
        }*/
        List<ConclusionAndSuggestParam> conclusionAndSuggestList = Lists.newArrayList();
        List<DiseaseInfoParam> diseaseInfoList = Lists.newArrayList();
        ReportPushParam reportPushParam = new ReportPushParam();
        reportPushParam.setConclusionAndSuggest(conclusionAndSuggestList);
        reportPushParam.setDiseaseInfo(diseaseInfoList);
        reportPushParam.setPatientCode(dto.getPatientCode());
        reportPushParam.setStatus(status);

        if (StrUtil.equals(status, "1")){
            // 待初检全部传空
            log.info("设置体软主检状态为待初检");
        }else if (StrUtil.equals(status, "2")){
            // 待终检
            log.info("设置体软主检状态为待终检");
            setInitialReportParam(reportPushParam, dto);
        }else if (StrUtil.equals(status, "3")){
            // 终检完成
            log.info("设置体软主检状态为终检完成");
            setFinalReportParam(reportPushParam, dto);
        }else {
            throw new MyBusinessException(-1, "status值不正确");
        }

        try {
            String url = weiningApiProperties.getApiHost() + ThirdConstant.API_SYNC_GENERAL_CONCLUSIONS;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, reportPushParam, new TypeReference<ThirdApiResponse<String>>(){}, "主检推送", weiningApiProperties.isIgnoreSslVerify());
            if (response.getCode() == 200){
                return ApiResponse.ok("主检推送成功");
            }else {
                return ApiResponse.fail("主检推送失败: " + response.getMessage());
            }
        }catch (Exception e){
            return ApiResponse.fail("主检推送异常");
        }finally {
            ThreadLocalUtil.removeMsg();
        }
    }

    @Override
    public ApiResponse<ThirdApiResponse<ReportDataDTO>> queryReportConclusionsData(String patientCode) {

        try {
            String url = weiningApiProperties.getApiHost() + ThirdConstant.API_REPORT_QUERY;
            Map<String, String> map = Maps.newHashMap();
            map.put("patientCode", patientCode);
            ThirdApiResponse<ReportDataDTO> response = httpRequestUtil.sendPostNotPrintResponseBody(url, map, new TypeReference<ThirdApiResponse<ReportDataDTO>>(){}, "查询主检结论信息", weiningApiProperties.isIgnoreSslVerify());
            if (response.getCode() == 200){
                return ApiResponse.ok("查询主检结论信息成功", response);
            }else {
                return ApiResponse.fail("查询主检结论信息失败: " + response.getMessage());
            }
        }catch (Exception e){
            return ApiResponse.fail("查询主检结论信息异常");
        }
    }

    private void setFinalReportParam(ReportPushParam reportPushParam,ReportPushDTO dto) {
        Integer firstInspectionDoctorId = dto.getIdFinalExam();
        if (firstInspectionDoctorId == null) {
            throw new MyBusinessException(-1, "初检人员ID为空");
        }
        DictUser dictUser = dictUserMapper.selectByPrimaryKey(firstInspectionDoctorId);
        if (dictUser == null) {
            throw new MyBusinessException(-1, "未查询到初检人员信息");
        }
        Integer idFinalJudgment = dto.getIdFinalJudgment();
        if (idFinalJudgment == null) {
            throw new MyBusinessException(-1, "终检人员id为空");
        }
        DictUser finalInspectionDoctor = dictUserMapper.selectByPrimaryKey(idFinalJudgment);
        if (finalInspectionDoctor == null) {
            throw new MyBusinessException(-1, "未查询到终审人员信息");
        }
        reportPushParam.setFinalInspectionTime(dto.getFinalJudgmentTime());
        reportPushParam.setFinalInspectionDoctorId(finalInspectionDoctor.getThirdIdUser());
        reportPushParam.setFinalInspectionDoctorName(finalInspectionDoctor.getUsername());
        reportPushParam.setFirstInspectionDoctorId(dictUser.getThirdIdUser());
        reportPushParam.setFirstInspectionTime(dto.getFinalExamTime());
        reportPushParam.setFirstInspectionDoctorName(dictUser.getUsername());
        setConclusion(reportPushParam, dto);
    }

    private void setInitialReportParam(ReportPushParam reportPushParam,ReportPushDTO dto) {

        Integer firstInspectionDoctorId = dto.getIdFinalExam();
        if (firstInspectionDoctorId == null) {
            throw new MyBusinessException(-1, "初检人员ID为空");
        }
        DictUser dictUser = dictUserMapper.selectByPrimaryKey(firstInspectionDoctorId);
        if (dictUser == null) {
            throw new MyBusinessException(-1, "未查询到初检人员信息");
        }
        reportPushParam.setFirstInspectionDoctorId(dictUser.getThirdIdUser());
        reportPushParam.setFirstInspectionTime(dto.getFinalExamTime());
        reportPushParam.setFirstInspectionDoctorName(dictUser.getUsername());
        setConclusion(reportPushParam, dto);
    }

    private void setConclusion(ReportPushParam reportPushParam, ReportPushDTO dto) {
        Map<Integer, DictDepart> departMap = dictdepartMapper.selectAll().stream().collect(Collectors.toMap(DictDepart::getIdDepart, Function.identity()));

        Example example = new Example(Vocapatientconclusion.class);
        example.createCriteria().andEqualTo("idPatient", dto.getIdPatient())
                .andEqualTo("isState","1")
                //.andIn("isMerge", Lists.newArrayList(0, 1))// 被合并结论不推送
                .andEqualTo("deleted",0);
        List<Vocapatientconclusion> vocapatientconclusionList = vocapatientconclusionMapper.selectByExample(example);
        List<ConclusionAndSuggestParam> conclusionAndSuggestList = Lists.newArrayList();
        List<DiseaseInfoParam> diseaseInfoList = Lists.newArrayList();
        dto.setHealthSuggestTitleMark("1");// 写死，老师说不传
        StringBuilder healthSuggest = StrUtil.equals(dto.getHealthSuggestTitleMark(), "1") ? new StringBuilder() : new StringBuilder("* 重要异常结果建议：\n\n");
        StringBuilder healthResult1 = new StringBuilder("主要健康问题\n");// 主要健康问题
        StringBuilder healthResult2 = new StringBuilder("次要健康问题\n");// 次要健康问题
        StringBuilder healthResult3 = new StringBuilder("其他异常阳性结果\n");
        StringBuilder healthResult4 = new StringBuilder();// 无标题的结论
        boolean healthProblemType1 = false,healthProblemType2 = false,healthProblemType3 = false;
        List<Vocapatientconclusion> vocapatientconclusions = vocapatientconclusionList.stream()
                .filter(t -> Objects.equals(t.getIsMerge(), 1) || Objects.equals(t.getIsMerge(), 0))
                .collect(Collectors.toList());
        vocapatientconclusions.sort(Comparator.comparing(
                t -> {
                    String displayOrder = t.getDisplayOrder();
                    if (displayOrder == null) {
                        return Integer.MAX_VALUE; // null值放到最后
                    }
                    try {
                        return Integer.parseInt(displayOrder);
                    } catch (NumberFormatException e) {
                        return Integer.MAX_VALUE; // 无法解析为数字的放到最后
                    }
                }
        ));
        // 拼接文本
        for (Vocapatientconclusion vocapatientconclusion : vocapatientconclusions) {

            //log.info("结论信息：" + JSON.toJSONString(vocapatientconclusion));
            healthSuggest.append(vocapatientconclusion.getConclusionName()).append(":")
                    .append("\n")
/*                    .append(vocapatientconclusion.getAnalysis())
                    .append("\n")*/
                    .append(vocapatientconclusion.getSuggest())
                    .append("\n\n");

            if (Objects.equals(vocapatientconclusion.getHealthProblemType(), 1)){
                healthResult1.append(vocapatientconclusion.getConclusionMergeBasis()).append("\n");
                healthProblemType1 = true;
            }else if (Objects.equals(vocapatientconclusion.getHealthProblemType(), 2)){
                healthResult2.append(vocapatientconclusion.getConclusionMergeBasis()).append("\n");
                healthProblemType2 = true;
            }else if(Objects.equals(vocapatientconclusion.getHealthProblemType(), 3)){
                healthResult3.append(vocapatientconclusion.getConclusionMergeBasis()).append("\n");
                healthProblemType3 = true;
            }else {
                healthResult4.append(vocapatientconclusion.getConclusionMergeBasis()).append("\n");
            }

        }
        StringBuilder healthResult = new StringBuilder();
        int i = 1;
        if (healthProblemType1){
            healthResult.append(numStrMap.get(i++)).append(healthResult1).append("\n");
        }
        if (healthProblemType2){
            healthResult.append(numStrMap.get(i++)).append(healthResult2).append("\n");
        }
        if (healthProblemType3){
            healthResult.append(numStrMap.get(i)).append(healthResult3).append("\n");
        }

        // 传结论
        for (Vocapatientconclusion vocapatientconclusion : vocapatientconclusionList) {
            Example example1 = new Example(DictConclusion.class);
            example1.createCriteria().andEqualTo("conclusionName", vocapatientconclusion.getConclusionName());
            // List<DictConclusion> dictConclusions = dictConclusionMapper.selectByExample(example1);

            ConclusionAndSuggestParam conclusionAndSuggest = new ConclusionAndSuggestParam();
            conclusionAndSuggest.setConclusionName(vocapatientconclusion.getConclusionName());
            conclusionAndSuggest.setSuggest(vocapatientconclusion.getSuggest());
            conclusionAndSuggest.setConclusionOrder(vocapatientconclusion.getDisplayOrder());
            conclusionAndSuggest.setPatientConclusionId(String.valueOf(vocapatientconclusion.getIdPatientconclusion()));
            if (vocapatientconclusion.getIsMerge() != null){
                conclusionAndSuggest.setIsMerge(vocapatientconclusion.getIsMerge());
            }
            if(vocapatientconclusion.getIDPatientConclusionMerge() != null){
                conclusionAndSuggest.setPPatientConclusionId(vocapatientconclusion.getIDPatientConclusionMerge());
            }


            DictDepart dictDepart = departMap.getOrDefault(vocapatientconclusion.getIdDepart(), new DictDepart());
            conclusionAndSuggest.setDeptCode(dictDepart.getThirdIdDepart());
            conclusionAndSuggestList.add(conclusionAndSuggest);

            DiseaseInfoParam diseaseInfo = new DiseaseInfoParam();
            diseaseInfo.setDiseaseName(vocapatientconclusion.getConclusionName());
            diseaseInfo.setDiseaseExplain(vocapatientconclusion.getAnalysis());
            diseaseInfo.setDiseaseOrder(StrUtil.isBlank(vocapatientconclusion.getDisplayOrder()) ? "9999" : vocapatientconclusion.getDisplayOrder());
            diseaseInfo.setPatientConclusionId(String.valueOf(vocapatientconclusion.getIdPatientconclusion()));
            if (vocapatientconclusion.getIsMerge() != null){
                diseaseInfo.setIsMerge(String.valueOf(vocapatientconclusion.getIsMerge()));
            }
            if(vocapatientconclusion.getIDPatientConclusionMerge() != null){
                diseaseInfo.setPPatientConclusionId(String.valueOf(vocapatientconclusion.getIDPatientConclusionMerge()));
            }

            diseaseInfoList.add(diseaseInfo);
        }
        reportPushParam.setHealthResult(healthResult + "\n" + healthResult4 );
        reportPushParam.setConclusionAndSuggest(conclusionAndSuggestList);
        reportPushParam.setDiseaseInfo(diseaseInfoList);
        reportPushParam.setHealthSuggest(healthSuggest.toString());

    }

/*    public static void main(String[] args) {
        ReportPushParam reportPushParam = new ReportPushParam();
        reportPushParam.setHealthResult("111");
        String body = JSON.toJSONString(reportPushParam, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty);
        System.out.println(body);
    }*/

    @Override
    public void syncAssignDoctorInfoTask(Integer days) {
        DateTime date = DateUtil.date();
        Example example = new Example(VocaPatient.class);
        example.createCriteria()
                .andEqualTo("deleted",0)
                .andEqualTo("isState", "5")
                .andGreaterThanOrEqualTo("checkFinishTime", date.offset(DateField.DAY_OF_YEAR, -days).toString("yyyy-MM-dd HH:mm:ss"))
                .andLessThanOrEqualTo("checkFinishTime", DateUtil.date().toString("yyyy-MM-dd HH:mm:ss"));
        List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(example);
        log.info("size = {}", vocaPatients.size());
        if (CollUtil.isEmpty(vocaPatients)) {
            return;
        }

        Map<String, DictUser> userMap = dictUserMapper.selectAll().stream().filter(t->StrUtil.isNotBlank(t.getThirdIdUser()))
                .collect(Collectors.toMap(DictUser::getThirdIdUser, Function.identity(), (v1, v2) -> v1));
        for (List<VocaPatient> patients : ListUtil.split(vocaPatients, 200)){
            List<String> patientCodes = patients.stream().map(VocaPatient::getPatientCode).collect(Collectors.toList());
            List<PatientStatusDTO> patientStatusRequestList = getPatientStatusRequestList(patientCodes);
            if (CollUtil.isEmpty(patientStatusRequestList)){
                continue;
            }
            Map<String, PatientStatusDTO> map = patientStatusRequestList.stream().collect(Collectors.toMap(PatientStatusDTO::getPatientCode, Function.identity(), (v1, v2) -> v1));
            for (VocaPatient vocaPatient : patients) {
                PatientStatusDTO reportStatusInfoVO = map.get(vocaPatient.getPatientCode());
                if (reportStatusInfoVO == null) {
                    log.error("体检编号：{}，没有报告状态信息", vocaPatient.getPatientCode());
                    continue;
                }

                DictUser dictUser = userMap.get(reportStatusInfoVO.getFirstInspectionDoctorId());
                if (dictUser == null || Objects.equals(dictUser.getIdUser(), vocaPatient.getIdFinalExam())){
                    continue;
                }
                vocaPatient.setIdFinalExam(dictUser.getIdUser());
                // vocaPatient.setFinalExamName(dictUser.getUsername());
                vocaPatient.setNote("定时任务更新初检分配医生");
                log.info("{}: 更新初检分配医生-{}", vocaPatient.getPatientCode(), dictUser.getIdUser());
                vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
            }
        }
    }

    @Override
    public void pullHistoryReport() {
        Example example = new Example(CalendarDataSyncRecord.class);
        example.createCriteria().andEqualTo("success", 0);
        List<CalendarDataSyncRecord> calendarDataSyncRecordList = calendarDataSyncRecordMapper.selectByExample(example);

        for (CalendarDataSyncRecord calendarDataSyncRecord : calendarDataSyncRecordList) {
/*            if (!inTimeScope()){
                break;
            }*/
            try {
                log.info("开始同步历年报告：{}", calendarDataSyncRecord.getFinalExamDate());
                executeCalendarData(0, calendarDataSyncRecord, 0);
            }catch (Exception e){
                calendarDataSyncRecord.setMessage(ExceptionUtil.stacktraceToString(e));
                calendarDataSyncRecord.setSuccess(2);
            }
            calendarDataSyncRecordMapper.updateByPrimaryKey(calendarDataSyncRecord);
        }

        log.info("同步历年数据结束");

    }

    public void executeCalendarData(Integer state, CalendarDataSyncRecord calendarDataSyncRecord, Integer offsetDays) {
        // 默认起始时间为 前天0点0分0秒
        // 默认结束时间为 当天23点59分59秒
        calendarDataSyncRecord.setSuccess(1);
        DateTime startTime = DateUtil.parse(calendarDataSyncRecord.getFinalExamDate(), "yyyyMMdd");
        String startDate = DateUtil.beginOfDay(DateUtil.offsetDay(startTime,-offsetDays)).toString();
        String endDate = DateUtil.endOfDay(startTime).toString();
        log.info("state:{},拉取体检报告时间范围：{} - {}",state,startDate,endDate);

        // 默认页码为1,默认每页10条
        Integer pageNum = 1;
        Integer pageSize = 10;

        QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
        queryPatientCodeRequest.setPageNum(pageNum);
        queryPatientCodeRequest.setPageSize(pageSize);
        queryPatientCodeRequest.setStartTime(startDate);
        queryPatientCodeRequest.setEndTime(endDate);
        queryPatientCodeRequest.setState(state);// 状态：1=分科完成、2=总检完成，3-总审完成
        queryPatientCodeRequest.setPatientCodes(Lists.newArrayList());

        List<String> failPatientCode = Lists.newArrayList();
        List<String> failMessage = Lists.newArrayList();
        int num = 0;
        int total = 0;
        do {
            PatientInfoDataResponse patientInfoDataResponse = getPatientInfoRequestList(queryPatientCodeRequest);
            if (patientInfoDataResponse == null || CollUtil.isEmpty(patientInfoDataResponse.getRows())) {
                break;
            }
            total += patientInfoDataResponse.getRows().size();
            // 保存检查结果
            for (PatientInfoRequest patientInfoRequest : patientInfoDataResponse.getRows()) {
                try {
                    importPatientCalendarData(patientInfoRequest,failPatientCode,failMessage);
                    num++;
                } catch (Exception e) {
                    e.printStackTrace();
                    calendarDataSyncRecord.setSuccess(2);
                }
            }
            queryPatientCodeRequest.setPageNum(pageNum++);
        }while (true);

        calendarDataSyncRecord.setFailPatientCodes(JSON.toJSONString(failPatientCode));
        calendarDataSyncRecord.setMessage(JSON.toJSONString(failMessage));
        calendarDataSyncRecord.setSyncedReportNum(num);
        calendarDataSyncRecord.setOriginalReportNum(total);
    }

    public void importPatientCalendarData(PatientInfoRequest patientInfoRequest,List<String> failPatientCode, List<String> failMessage) {
        if (StrUtil.isBlank(patientInfoRequest.getPatientCode())) {
            log.info("体检编号为空，数据录入失败");
            return;
        }
        ExaminationFormImportBO examinationFormImportBO = new ExaminationFormImportBO();

        setPatientInfo(patientInfoRequest, examinationFormImportBO);

        //log.info("体检报告对象：" + JSON.toJSONString(examinationFormImportBO));
        VocaPatient vocapatient = null;
        try {
            vocapatient = importPatientCalendarDataResult(examinationFormImportBO);
            log.info("体检编号：{}，录入完成",vocapatient.getPatientCode());
        } catch (Exception e) {
            failPatientCode.add(patientInfoRequest.getPatientCode());
            failMessage.add(e.getMessage());
            log.error("体检编号：{}，录入异常",patientInfoRequest.getPatientCode());
        }
    }

    public VocaPatient importPatientCalendarDataResult(ExaminationFormImportBO examinationFormImportBO) throws InterruptedException {

        // 如果身份信息已存在且是分科完成的状态，直接返回，如果是分科中，将原数据清掉重新插入
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientCode", examinationFormImportBO.getPatientCode());
        VocaPatient oldVocaPatient = vocapatientMapper.selectOneByExample(example);
        if (oldVocaPatient != null) {
            return oldVocaPatient;
        }

        Operate operate = new Operate();
        operate.setIdOperate(operateId);
        operate.setOperateName(operateName);
        ThreadLocalUtil.setOperate(operate);
        // 身份信息入录
        long start = System.currentTimeMillis();

        VocaPatient vocapatient = savePatientInfo(examinationFormImportBO);
        vocapatient.setPic(null);
        log.info("身份信息录入成功：{}", vocapatient.getPatientCode());
        long end = System.currentTimeMillis();
        log.info("身份信息入录耗时：{}秒", (end - start) / 1000);
        // 科室、检查项入录
        if (examinationFormImportBO.getHospitalDepartmentList() != null) {
            for (ExaminationFormDepartImportBO examinationFormDepartImportBO : examinationFormImportBO.getHospitalDepartmentList()) {
                if (examinationFormDepartImportBO.getExaminationFormFeeItemImportBOList() != null) {
                    for (ExaminationFormFeeItemImportBO examinationFormFeeItemImportBO : examinationFormDepartImportBO.getExaminationFormFeeItemImportBOList()) {
                        if (examinationFormFeeItemImportBO.getExaminationItemList() != null) {
                            for (ExaminationFormItemImportBO examinationFormItemImportBO : examinationFormFeeItemImportBO.getExaminationItemList()) {
                                examinationFormItemImportBO.setIsCalendarData(1);
                            }
                        }
                    }
                }
            }
        }
        Set<Integer> departIds = saveDepart(vocapatient.getIdPatient(), examinationFormImportBO);
        log.info("成功录入科室ID集合：" + JSON.toJSONString(departIds));
        // 更新体检人报告状态
        VocaPatient newVocapatient = new VocaPatient();
        newVocapatient.setIdPatient(vocapatient.getIdPatient());
        newVocapatient.setCanPushReport(PushReportStatusEnum.ENTERED.getStatus());
        newVocapatient.setPatientCode(vocapatient.getPatientThirdCode());
        newVocapatient.setIsState("8");
        newVocapatient.setIsCalendarData(1);
        // 插入结论信息
//        if (CollUtil.isEmpty(examinationFormImportBO.getConclusionAndSuggest())){
//            ApiResponse<ThirdApiResponse<ReportDataDTO>> response = queryReportConclusionsData(examinationFormImportBO.getPatientCode());
//            fillConclusionAndSuggest(response, examinationFormImportBO);
//        }
        if (CollUtil.isNotEmpty(examinationFormImportBO.getConclusionAndSuggest())) {
            insertConclusions(vocapatient.getIdPatient(), examinationFormImportBO);
        }
        // 插入初检、终检老师信息
        // fillFinalExamInfo(examinationFormImportBO);
        setFinalExam(examinationFormImportBO,newVocapatient);
        vocapatientMapper.updateByPrimaryKeySelective(newVocapatient);
        return vocapatient;
    }

    private void fillFinalExamInfo(ExaminationFormImportBO examinationFormImportBO) {
        if (StrUtil.isNotEmpty(examinationFormImportBO.getFinalExamCode()) && StrUtil.isNotEmpty(examinationFormImportBO.getFirstExamCode())){
            return;
        }
        List<PatientStatusDTO> patientStatusRequestList = getPatientStatusRequestList(Lists.newArrayList(examinationFormImportBO.getPatientCode()));
        if (CollUtil.isEmpty(patientStatusRequestList)){
            return;
        }
        PatientStatusDTO patientStatusDTO = patientStatusRequestList.get(0);
        examinationFormImportBO.setFirstExamCode(patientStatusDTO.getFirstInspectionDoctorId());
        examinationFormImportBO.setFinalExamCode(patientStatusDTO.getFinalInspectionDoctorId());
        examinationFormImportBO.setFirstExamTime(formatDateTime(patientStatusDTO.getFirstInspectionTime()));
        examinationFormImportBO.setFinalExamTime(formatDateTime(patientStatusDTO.getFinalInspectionTime()));
    }

    private void fillConclusionAndSuggest(ApiResponse<ThirdApiResponse<ReportDataDTO>> response, ExaminationFormImportBO examinationFormImportBO) {
        if (response == null || response.getData() == null || response.getData().getRsp() == null || response.getData().getRsp().getConclusions() == null){
            return;
        }
        examinationFormImportBO.setConclusionAndSuggest(response.getData().getRsp().getConclusions());
    }

    private String readLatestFinalExamTimeFromRecord() {

        // 读取同步记录文件，获取上次同步的最新总审日期
        String latestFinalExamTime = "";
        if (FileUtil.exist(SYNC_CAL_DATA_FILENAME)) {
            String syncCalData = FileUtil.readUtf8String(SYNC_CAL_DATA_FILENAME);
            if (StrUtil.isNotBlank(syncCalData)) {
                JSONArray syncCalDataArray = new JSONArray(syncCalData);
                Object o = syncCalDataArray.get(0);
                log.info("o:{}",o);
                CalendarDataSyncRecordDTO calendarDataSyncRecordDTO = JSONUtil.toBean(o.toString(), CalendarDataSyncRecordDTO.class);
                String finalExamDate = calendarDataSyncRecordDTO.getFinalExamDate();
                // 20200102 往前推一天的日期
                if (StrUtil.isNotBlank(finalExamDate) && finalExamDate.length() == 8) {
                    DateTime recordDate = cn.hutool.core.date.DateUtil.parse(finalExamDate, "yyyyMMdd");
                    latestFinalExamTime = cn.hutool.core.date.DateUtil.format(cn.hutool.core.date.DateUtil.offsetDay(recordDate, -1), "yyyyMMdd");
                }
            }
        }
        return latestFinalExamTime;
    }

    private boolean inTimeScope() {
        // 19点到凌晨6点拉取历史报告
        Date date = new Date();
        int hour = cn.hutool.core.date.DateUtil.hour(date, true);
        if (19 <= hour || (0<=hour && hour <= 6)){
            return true;
        }
        return false;
    }

    @Override
    public void insertCalendarDataSyncRecord(String start, String end) {
        DateTime currTime = cn.hutool.core.date.DateUtil.parse(end, "yyyyMMdd");
        DateTime startTime = cn.hutool.core.date.DateUtil.parse(start, "yyyyMMdd");
        while (currTime.compareTo(startTime) >= 0 ){
            CalendarDataSyncRecord calendarDataSyncRecord = new CalendarDataSyncRecord();
            calendarDataSyncRecord.setFinalExamDate(currTime.toString("yyyyMMdd"));
            calendarDataSyncRecord.setSuccess(0);

            calendarDataSyncRecordMapper.insertSelective(calendarDataSyncRecord);
            currTime = cn.hutool.core.date.DateUtil.offsetDay(currTime, -1);
        }
    }

    public void syncPrintTemplateConfig() {
        Integer pageNum = 1;
        Integer pageSize = 20;
        Map<String, PrintTemplateConfig> map = printTemplateConfigMapper.selectAll().stream().collect(Collectors.toMap(PrintTemplateConfig::getItemId, Function.identity(), (v1, v2) -> v1));

        while (true) {
            SyncUserDictRequestParam requestParam = new SyncUserDictRequestParam();
            requestParam.setPageNum(pageNum);
            requestParam.setPageSize(pageSize);
            String url = weiningApiProperties.getApiHost() + ThirdConstant.API_DICT_REPORT_ITEM;
            ThirdApiResponse<PrintTemplateConfigDTO> response = httpRequestUtil.sendPost(url, requestParam, new TypeReference<ThirdApiResponse<PrintTemplateConfigDTO>>(){}, "查询体软打印模板配置", weiningApiProperties.isIgnoreSslVerify());
            if (response.getCode() != 200) {
                throw new RuntimeException("查询体软打印模板配置HTTP请求异常：" + response.getMessage());
            }
            PrintTemplateConfigDTO rsp = response.getRsp();
            if (rsp == null || CollUtil.isEmpty(rsp.getRows())) {
                break;
            }
            List<PrintTemplateConfigItemDTO> row = rsp.getRows();
            if (CollUtil.isNotEmpty(rsp.getRows())) {
                pageNum++;
            } else {
                break;
            }
            for (PrintTemplateConfigItemDTO item : row) {
                PrintTemplateConfig printTemplateConfig = BeanUtil.copyProperties(item, PrintTemplateConfig.class);
                if (map.containsKey(item.getItemId())) {
                    printTemplateConfig.setId(map.get(item.getItemId()).getId());
                    printTemplateConfigMapper.updateByPrimaryKeySelective(printTemplateConfig);
                }else {
                    printTemplateConfigMapper.insert(printTemplateConfig);
                }

            }
        }
    }

    @Override
    public void syncRejectStatus(int days) {
        DateTime date = DateUtil.date();
        Example example = new Example(VocaPatient.class);
        example.createCriteria()
                .andEqualTo("isCalendarData", 0)
                .andGreaterThanOrEqualTo("checkFinishTime", date.offset(DateField.DAY_OF_YEAR, -days).toString("yyyy-MM-dd HH:mm:ss"))
                .andLessThanOrEqualTo("checkFinishTime", DateUtil.date().toString("yyyy-MM-dd HH:mm:ss"))
                .andGreaterThanOrEqualTo("isState", "5");

        List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(example);
        for (List<VocaPatient> patients : ListUtil.split(vocaPatients, 200)) {

            for (VocaPatient vocaPatient : patients) {

                ApiResponse<ThirdApiResponse<ReportDataDTO>> thirdApiResponseApiResponse = queryReportConclusionsData(vocaPatient.getPatientCode());
                Optional<ApiResponse<ThirdApiResponse<ReportDataDTO>>> opt = Optional.ofNullable(thirdApiResponseApiResponse);
                if (!opt.map(ApiResponse::getData).map(ThirdApiResponse::getRsp).isPresent()){
                    log.error("体检编号：{}，没有报告状态信息", vocaPatient.getPatientCode());
                    continue;
                }
                ReportDataDTO reportDataDTO = opt.map(ApiResponse::getData).map(ThirdApiResponse::getRsp).get();

                dealRejectStatus(vocaPatient, reportDataDTO);

            }
        }

    }

    private void dealRejectStatus(VocaPatient vocaPatient, ReportDataDTO reportDataDTO) {
        boolean flag = false;

        if (!NumberUtil.isNumber(reportDataDTO.getState())){
            return;
        }
        Integer status = Integer.valueOf(reportDataDTO.getState());
        if (StrUtil.equals(vocaPatient.getIsState(), "8") && status < 3){
            // 取消到待终审
            log.info("{}: 退回待终审", vocaPatient.getPatientCode());
            vocaPatient.setFinalJudgmentTime("");
            vocaPatient.setFinalJudgmentName("");
            vocaPatient.setFinalInspectionDoctorNamePic("");
            vocaPatient.setIsState("6");//
            flag = true;
        }
        if (StrUtil.equals(vocaPatient.getIsState(), "6") && status < 2){
            // 取消到初检
            log.info("{}: 退回待初检", vocaPatient.getPatientCode());
            vocaPatient.setFinalJudgmentTime("");
            vocaPatient.setFinalJudgmentName("");
            vocaPatient.setFinalInspectionDoctorNamePic("");
            vocaPatient.setFinalExamTime("");
            vocaPatient.setFinalExamName("");
            vocaPatient.setFirstInspectionDoctorNamePic("");
            vocaPatient.setIsState("5");// 待初检
            flag = true;
        }

        if (StrUtil.equals(vocaPatient.getIsState(), "5") && status < 1){
            // 取消到分科
            log.info("{}: 退回未初审", vocaPatient.getPatientCode());
            vocaPatient.setFinalJudgmentTime("");
            vocaPatient.setFinalJudgmentName("");
            vocaPatient.setFinalInspectionDoctorNamePic("");
            vocaPatient.setFinalExamTime("");
            vocaPatient.setFinalExamName("");
            vocaPatient.setFirstInspectionDoctorNamePic("");
            // vocaPatient.setIsState("4");// 分科未完成
            vocaPatient.setInitialReviewStatus("1");
            flag = true;
        }
        if (flag){
            vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
        }
    }

    @Override
    public void updateVocaPatientStatus(int days) {
        DateTime date = DateUtil.date();
        Example example = new Example(VocaPatient.class);
        example.createCriteria()
                .andEqualTo("deleted",0)
                .andIn("isState", Lists.newArrayList("5","6","7"))
                .andGreaterThanOrEqualTo("checkFinishTime", date.offset(DateField.DAY_OF_YEAR, -days).toString("yyyy-MM-dd HH:mm:ss"))
                .andLessThanOrEqualTo("checkFinishTime", DateUtil.date().toString("yyyy-MM-dd HH:mm:ss"));
        List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(example);
        log.info("size = {}", vocaPatients.size());
        if (CollUtil.isEmpty(vocaPatients)) {
            return;
        }

        for (List<VocaPatient> patients : ListUtil.split(vocaPatients, 10)){
            for (VocaPatient vocaPatient : patients) {
                ApiResponse<ThirdApiResponse<ReportDataDTO>> thirdApiResponseApiResponse = queryReportConclusionsData(vocaPatient.getPatientCode());
                Optional<ApiResponse<ThirdApiResponse<ReportDataDTO>>> opt = Optional.ofNullable(thirdApiResponseApiResponse);
                if (!opt.map(ApiResponse::getData).map(ThirdApiResponse::getRsp).isPresent()){
                    log.error("体检编号：{}，没有报告状态信息", vocaPatient.getPatientCode());
                    continue;
                }
                ReportDataDTO reportDataDTO = opt.map(ApiResponse::getData).map(ThirdApiResponse::getRsp).get();

                if (StrUtil.equals(reportDataDTO.getState(), "3")){
                    // 同步报告终审状态
                    setFinalCheckStatus(reportDataDTO, vocaPatient);
                    continue;
                }
                if (StrUtil.equals(vocaPatient.getIsState(), "5")
                        && StrUtil.equals(reportDataDTO.getState(), "2")){
                    // 同步报告初审状态
                    setFirstCheckStatus(reportDataDTO, vocaPatient);
                }
            }
        }
    }

    private void setFirstCheckStatus(ReportDataDTO reportStatusInfoVO, VocaPatient vocaPatient) {
        DictUser dictUser = dictUserMapper.queryDictUserByThirdIdUser(reportStatusInfoVO.getFirstInspectionDoctorId());
        if (dictUser == null){
            return;
        }
        Optional<DictUser> optional = Optional.ofNullable(dictUser);
        vocaPatient.setIdFinalExam(optional.map(DictUser::getIdUser).orElse(1));
        vocaPatient.setFinalExamName(optional.map(DictUser::getUsername).orElse("管理员"));
        vocaPatient.setFinalExamTime(formatDateTime(reportStatusInfoVO.getFirstInspectionTime()));
        vocaPatient.setFirstInspectionDoctorNamePic(optional.map(DictUser::getSignPicUrl).orElse(""));
        vocaPatient.setIsState("6");
        vocaPatient.setNote("定时任务更新总检状态");
        vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
        log.info("定时任务更新初检状态: {}", vocaPatient.getPatientCode());
    }

    private void setFinalCheckStatus(ReportDataDTO reportStatusInfoVO, VocaPatient vocaPatient) {
        DictUser firstDoctor = dictUserMapper.queryDictUserByThirdIdUser(reportStatusInfoVO.getFirstInspectionDoctorId());
        DictUser dictUser = dictUserMapper.queryDictUserByThirdIdUser(reportStatusInfoVO.getFinalInspectionDoctorId());
        if (firstDoctor == null || dictUser == null){
            return;
        }
        Optional<DictUser> firstDoctorOptional = Optional.ofNullable(firstDoctor);
        vocaPatient.setIdFinalExam(firstDoctorOptional.map(DictUser::getIdUser).orElse(1));
        vocaPatient.setFinalExamName(firstDoctorOptional.map(DictUser::getUsername).orElse("管理员"));
        vocaPatient.setFinalExamTime(formatDateTime(reportStatusInfoVO.getFirstInspectionTime()));
        vocaPatient.setFirstInspectionDoctorNamePic(firstDoctorOptional.map(DictUser::getSignPicUrl).orElse(""));


        Optional<DictUser> optional = Optional.ofNullable(dictUser);
        vocaPatient.setIdFinalJudgment(optional.map(DictUser::getIdUser).orElse(1));
        vocaPatient.setFinalJudgmentName(optional.map(DictUser::getUsername).orElse("管理员"));
        vocaPatient.setFinalJudgmentTime(formatDateTime(reportStatusInfoVO.getFinalInspectionTime()));
        vocaPatient.setFinalInspectionDoctorNamePic(optional.map(DictUser::getSignPicUrl).orElse(""));
        vocaPatient.setIsState("8");
        vocaPatient.setNote("定时任务更新总检状态");
        vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
        log.info("定时任务更新终审状态: {}", vocaPatient.getPatientCode());
    }

    @Override
    public void syncReport(String patientCode) {
        QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
        queryPatientCodeRequest.setPageNum(1);
        queryPatientCodeRequest.setPageSize(10);
        queryPatientCodeRequest.setStartTime("");
        queryPatientCodeRequest.setEndTime("");
        queryPatientCodeRequest.setState(null);
        queryPatientCodeRequest.setPatientCodes(Arrays.asList(patientCode));
        PatientInfoDataResponse patientInfoDataResponse = getPatientInfoRequestList(queryPatientCodeRequest);
        if (CollUtil.isEmpty(patientInfoDataResponse.getRows())) {
            return;
        }
        // 保存检查结果
        for (PatientInfoRequest patientInfoRequest : patientInfoDataResponse.getRows()) {
            try {
                ExaminationFormImportBO examinationFormImportBO = new ExaminationFormImportBO();

                setPatientInfo(patientInfoRequest, examinationFormImportBO);

                String jsonString = JSON.toJSONString(examinationFormImportBO);

                String directoryPath = "/data/helianHome/staticfiles/";

                File file = new File(directoryPath);
                if (!file.exists()) {
                    file.mkdirs();
                }
                String fileName = patientCode + ".json";

                Path filePath = Paths.get(directoryPath, fileName);

                if (Files.exists(filePath)) {
                    try {
                        Files.delete(filePath);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }

                try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
                    writer.write(jsonString);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public void syncReportList(List<String> patientCodeList) {
        for (String patientCode : patientCodeList) {
            syncReport(patientCode);
        }
    }

    @Override
    public void exportData(ExaminationFormImportBO examinationFormImportBO) throws InterruptedException {
        if (examinationFormImportBO == null || StrUtil.isBlank(examinationFormImportBO.getPatientCode())) {
            throw new MyBusinessException(-1, "体检编号不能为空");
        }
        String patientCode = examinationFormImportBO.getPatientCode();
        executeWithReportImportLock(patientCode, "导入", true,
                () -> importPatientResult(examinationFormImportBO));
    }

    @Override
    public void syncGeneralReport(String patientCode) throws Exception{
        if (StrUtil.isBlank(patientCode)) {
            log.info("体检编号为空，数据录入失败");
            return;
        }
        executeWithReportImportLock(patientCode, "同步", true,
                () -> doSyncGeneralReport(patientCode));
    }

    private void doSyncGeneralReport(String patientCode) throws Exception {
        // 根据体检编号 查询 体检人数据
        QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
        queryPatientCodeRequest.setPageNum(1);
        queryPatientCodeRequest.setPageSize(10);
        queryPatientCodeRequest.setStartTime("");
        queryPatientCodeRequest.setEndTime("");
        queryPatientCodeRequest.setState(null);
        queryPatientCodeRequest.setPatientCodes(Arrays.asList(patientCode));
        PatientInfoDataResponse patientInfoDataResponse = getPatientInfoRequestList(queryPatientCodeRequest);

        if(patientInfoDataResponse == null || patientInfoDataResponse.getRows() == null){
            log.info("体软体检号查询结果为空");
            return;
        }
        for (PatientInfoRequest row : patientInfoDataResponse.getRows()) {
            if (StrUtil.isBlank(row.getPatientCode())) {
                log.info("体检编号为空，数据录入失败");
                continue;
            }
            if (CollUtil.isEmpty(row.getDeptInfos())){
                log.info("体检编号:{}，科室数据为空录入失败", row.getPatientCode());
                continue;
            }
            ExaminationFormImportBO examinationFormImportBO = new ExaminationFormImportBO();
            setPatientInfo(row, examinationFormImportBO);
            // 查询体检人员是否已存在
            Example example = new Example(VocaPatient.class);
            example.createCriteria().andEqualTo("patientThirdCode", examinationFormImportBO.getPatientCode());
            VocaPatient vocaPatient = vocapatientMapper.selectOneByExample(example);

            // 报告正在重跑或已在重跑队列（canPushReport=1 / isRunning=1），跳过同步
            if (isRerunningOrQueued(vocaPatient)) {
                log.info("体检编号[{}]正在重跑或已在重跑队列，跳过同步", vocaPatient.getPatientCode());
                continue;
            }

            if (vocaPatient != null) {
                String md5 = MD5Util.getMD5(JSON.toJSONString(row.getDeptInfos()));
                if (StrUtil.equals(md5, vocaPatient.getThirdReportMd5())){
                    log.info("m5值相同分科数据无变化");
                    return;
                }
                updateDepart(vocaPatient.getIdPatient(), examinationFormImportBO);
                vocaPatient.setThirdReportMd5(md5);
                vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
            }
        }
    }


    private void updateDepart(Integer idPatient, ExaminationFormImportBO examinationFormImportBO) throws InterruptedException {

        List<ExaminationFormDepartImportBO> hospitalDepartmentList = examinationFormImportBO.getHospitalDepartmentList();
        // 对重复科室进行收费项合并
        hospitalDepartmentList = repeatDepartMerge(hospitalDepartmentList);
        for (ExaminationFormDepartImportBO departImportBO : hospitalDepartmentList) {
            mergePacsSingleExamFeeItems(examinationFormImportBO.getPatientCode(), departImportBO);
        }

        CountDownLatch countDownLatch = new CountDownLatch(hospitalDepartmentList.size());
        for (ExaminationFormDepartImportBO demonstrationHospitalDepartment : hospitalDepartmentList) {
            threadPoolTaskExecutor.submit(() -> {
                try{
                    String departmentName = demonstrationHospitalDepartment.getDepartmentName();
                    // 特殊科室：空科室小结/空收费项小结用检查项结果补全
                    applySpecialDeptSummary(demonstrationHospitalDepartment);
                    String departmentSummary = demonstrationHospitalDepartment.getDepartmentSummary();

                    Example example = new Example(VocaPatientDepart.class);
                    example.createCriteria().andEqualTo("idPatient", idPatient)
                            .andEqualTo("departName", departmentName);
                    VocaPatientDepart vocaPatientDepart = vocaPatientDepartMapper.selectOneByExample(example);

                    if (vocaPatientDepart != null) {
                        vocaPatientDepart.setSummary(departmentSummary);
                        vocaPatientDepartMapper.updateByPrimaryKey(vocaPatientDepart);
                        // 开始录入收费项
                        List<ExaminationFormFeeItemImportBO> demonstrationFeeItemList = demonstrationHospitalDepartment.getExaminationFormFeeItemImportBOList();
                        updateFeeItem(idPatient,vocaPatientDepart.getIdDepart(),demonstrationFeeItemList,demonstrationHospitalDepartment);
                    } else {
                        Set<Integer> passDepart = new HashSet<>();
                        saveSingleDepart(idPatient,passDepart,demonstrationHospitalDepartment);
                    }

                }catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    countDownLatch.countDown();
                }
            });

        }
        countDownLatch.await();
    }


    private List<ExaminationFormDepartImportBO> repeatDepartMerge(List<ExaminationFormDepartImportBO> hospitalDepartmentList) {

        Map<String, List<ExaminationFormDepartImportBO>> departMap = hospitalDepartmentList.stream().filter(t->StrUtil.isNotBlank(t.getDepartmentName())).collect(Collectors.groupingBy(ExaminationFormDepartImportBO::getDepartmentName));

        return  departMap.keySet().stream().map(departmentCode -> {
            List<ExaminationFormDepartImportBO> demonstrationHospitalDepartments = departMap.get(departmentCode);
            if (!CollUtil.isNotEmpty(demonstrationHospitalDepartments) && demonstrationHospitalDepartments.size() <= 1) {
                return demonstrationHospitalDepartments.get(0);
            }
            // 合并科室和收费项
            ExaminationFormDepartImportBO demonstrationHospitalDepartment = demonstrationHospitalDepartments.get(0);
            for (int i = 1; i < demonstrationHospitalDepartments.size(); i++) {
                ExaminationFormDepartImportBO demonstrationHospitalDepartmentRepeat = demonstrationHospitalDepartments.get(i);
                if (StrUtil.isNotBlank(demonstrationHospitalDepartmentRepeat.getDepartmentSummary())){
                    demonstrationHospitalDepartment.setDepartmentSummary(demonstrationHospitalDepartment.getDepartmentSummary()+"。"+demonstrationHospitalDepartmentRepeat.getDepartmentSummary());
                }
                demonstrationHospitalDepartment.getExaminationFormFeeItemImportBOList().addAll(demonstrationHospitalDepartmentRepeat.getExaminationFormFeeItemImportBOList());
            }
            return demonstrationHospitalDepartment;
        }).collect(Collectors.toList());

    }


    private void updateFeeItem(Integer idPatient, Integer departId, List<ExaminationFormFeeItemImportBO> demonstrationFeeItemList
            , ExaminationFormDepartImportBO demonstrationHospitalDepartment) throws InterruptedException {

        if (CollUtil.isEmpty(demonstrationFeeItemList)) {
            return;
        }

        // 查询所有收费项
        for (ExaminationFormFeeItemImportBO demonstrationFeeItem : demonstrationFeeItemList) {

            DictFeeItem dictFeeItem = null;
            Example ep = new Example(DictFeeItem.class);
            ep.createCriteria().andEqualTo("idDepart", departId)
                    .andEqualTo("feeItemName", demonstrationFeeItem.getFeeItemName());
            DictFeeItem dictFeeItemOld = dictFeeItemMapper.selectOneByExample(ep);
            if (dictFeeItemOld != null) {
                dictFeeItem = dictFeeItemOld;
            } else {
                dictFeeItem = new DictFeeItem();
                dictFeeItem.setIsState(demonstrationFeeItem.getIsState());
                dictFeeItem.setFeeItemName(demonstrationFeeItem.getFeeItemName());
                dictFeeItem.setBriefCode(briefCodeOf(demonstrationFeeItem.getFeeItemName()));
                dictFeeItem.setIdOperate(operateId);
                dictFeeItem.setOperateName(operateName);
                dictFeeItem.setIdDepart(departId);
                dictFeeItem.setOperateTime(DateUtil8.getNowTime_EN());
                dictFeeItem.setPrice(new BigDecimal(1.0));
                dictFeeItem.setLimitDiscount("0");
                dictFeeItem.setIsConsum("0");
                // dictFeeItem.setDataType(2);
                dictFeeItem.setInterfaceCode1(demonstrationFeeItem.getFeeItemCode());
                dictFeeItemMapper.insertSelective(dictFeeItem);
                // 查询字典收费项
                Example example1 = new Example(DictFeeItem.class);
                example1.createCriteria().andEqualTo("idDepart",departId)
                        .andEqualTo("feeItemName", demonstrationFeeItem.getFeeItemName());
                DictFeeItem dictFeeItemNew = dictFeeItemMapper.selectOneByExample(example1);
                dictFeeItem = dictFeeItemNew;
            }
            //查询收费项
            Example example = new Example(VocaPatientFeeItem.class);
            example.createCriteria().andEqualTo("idPatient",idPatient)
                    .andEqualTo("idDepart", departId)
                    .andEqualTo("feeItemName", demonstrationFeeItem.getFeeItemName());
            VocaPatientFeeItem vocaPatientFeeItem = vocaPatientFeeItemMapper.selectOneByExample(example);
            if (vocaPatientFeeItem != null) {
                //更新
                updateExamItem(idPatient,dictFeeItem,demonstrationFeeItem.getExaminationItemList(),demonstrationHospitalDepartment,vocaPatientFeeItem);
            } else {
                addFeeItem(idPatient, dictFeeItem,demonstrationHospitalDepartment,demonstrationFeeItem);
            }
        }
    }

    private void addFeeItem(Integer idPatient, DictFeeItem dictFeeItem
            , ExaminationFormDepartImportBO demonstrationHospitalDepartment
            , ExaminationFormFeeItemImportBO examinationFormFeeItemImportBO) {
        List<ExaminationFormItemImportBO> examinationItemList = examinationFormFeeItemImportBO.getExaminationItemList();

        VocaPatientFeeItem vocaPatientFeeItem = new VocaPatientFeeItem();
        vocaPatientFeeItem.setIdPatient(idPatient);
        vocaPatientFeeItem.setIdFeeItem(dictFeeItem.getIdFeeItem());
        vocaPatientFeeItem.setFeeItemName(dictFeeItem.getFeeItemName());
        vocaPatientFeeItem.setPrice(dictFeeItem.getPrice());
        vocaPatientFeeItem.setFactprice(dictFeeItem.getPrice());
        vocaPatientFeeItem.setIsSuitType("3");
        vocaPatientFeeItem.setIsFeeType("0");
        vocaPatientFeeItem.setIsDataFrom("0");
        vocaPatientFeeItem.setIsRegister("1");
        vocaPatientFeeItem.setIsFeeState("1");
        vocaPatientFeeItem.setOperateTime(DateUtil8.getNowTime_EN());
        vocaPatientFeeItem.setExamineName(examinationFormFeeItemImportBO.getCheckDoctorName());
        vocaPatientFeeItem.setExamineTime(examinationFormFeeItemImportBO.getCheckDate());
        vocaPatientFeeItem.setCheckDoctorNamePic(examinationFormFeeItemImportBO.getCheckDoctorNamePic());
        vocaPatientFeeItem.setReviewDoctorName(examinationFormFeeItemImportBO.getReviewDoctorName());
        vocaPatientFeeItem.setReviewDoctorNamePic(examinationFormFeeItemImportBO.getReviewDoctorNamePic());
        if ("0".equals(examinationFormFeeItemImportBO.getIsState())) {
            vocaPatientFeeItem.setIsExamine("2");
        } else {
            vocaPatientFeeItem.setIsExamine("1");
        }
        vocaPatientFeeItem.setIsConsum("0");
        if (CollUtil.isNotEmpty(examinationItemList)) {
            vocaPatientFeeItem.setExamineName(examinationItemList.get(0).getExamItemOperateName());
            vocaPatientFeeItem.setExamineTime(examinationItemList.get(0).getExamItemOperateTime());
        }
        vocaPatientFeeItem.setIdDepart(dictFeeItem.getIdDepart());
        vocaPatientFeeItem.setThirdFeeCode(examinationFormFeeItemImportBO.getFeeItemCode());
        vocaPatientFeeItem.setSummary(examinationFormFeeItemImportBO.getSummary());
        vocaPatientFeeItemMapper.insertSelective(vocaPatientFeeItem);
        //检查项
        updateExamItem(idPatient, dictFeeItem, examinationItemList
                ,demonstrationHospitalDepartment,vocaPatientFeeItem);
    }

    private void updateExamItem(Integer idPatient, DictFeeItem dictfeeitem, List<ExaminationFormItemImportBO> examinationItemList, ExaminationFormDepartImportBO demonstrationHospitalDepartment,VocaPatientFeeItem vocaPatientFeeItem) {

        if (CollUtil.isEmpty(examinationItemList)) {
            return;
        }

        // 查询业务收费项id
        Example example_vpfi = new Example(VocaPatientFeeItem.class);
        example_vpfi.createCriteria().andEqualTo("idPatient", idPatient)
                .andEqualTo("feeItemName", dictfeeitem.getFeeItemName());
        List<VocaPatientFeeItem> vocapatientfeeitems = vocaPatientFeeItemMapper.selectByExample(example_vpfi);
        for (ExaminationFormItemImportBO examinationItem : examinationItemList) {
            // 保存检查项
            List<DictExamItem> dictexamitems = dictExamItemMapper.selectByDeptAndFeeAndExam(
                    dictfeeitem.getIdDepart(), dictfeeitem.getIdFeeItem(), examinationItem.getItemName());
            if (dictexamitems.size() == 0) {
                log.info("检查项信息不存在: {}，尝试插入字典检查信息", examinationItem.getItemName());
                DictExamItem dictExamItem = new DictExamItem();
                dictExamItem.setExamItemName(examinationItem.getItemName());
                dictExamItem.setBriefCode(briefCodeOf(examinationItem.getItemName()));
                dictExamItem.setIsState("1");
                dictExamItem.setIdOperate(operateId);
                dictExamItem.setOperateName(operateName);
                dictExamItem.setOperateTime(DateUtil8.getNowTime_EN());
                dictExamItem.setIdDepart(dictfeeitem.getIdDepart());
                dictExamItem.setInterfaceCode1(examinationItem.getItemCode());
                // dictExamItem.setDataType(2);
                // 检查项类型判断 这里如果检查项的值为纯数字那么设置为计算型检查项，否则设置为录入型检查项
                // 1为录入型 2为计算型结果 3 为体征型结果
                if (NumberUtil.isNumber(examinationItem.getExamItemValue())) {
                    dictExamItem.setValuetype("2");
                } else {
                    dictExamItem.setValuetype("1");
                }
                int insertedExamItemCount = dictExamItemMapper.insertSelective(dictExamItem);
                if (insertedExamItemCount != 1 || dictExamItem.getIdExamItem() == null) {
                    throw new MyBusinessException(-1, "检查项字典新增失败或未返回主键：" + dictExamItem.getExamItemName());
                }
                // 使用本次插入返回的主键，避免同科室同名旧项抢占收费映射。
                dictexamitems = Collections.singletonList(dictExamItem);

                Example example2 = new Example(DictFeeExam.class);
                example2.createCriteria().andEqualTo("idFeeItem", dictfeeitem.getIdFeeItem())
                        .andEqualTo("idExamItem", dictexamitems.get(0).getIdExamItem());
                DictFeeExam dictfeeExam1 = dictFeeExamMapper.selectOneByExample(example2);
                if (dictfeeExam1 == null) {
                    // 插入检查项、收费项关联表
                    DictFeeExam dictfeeExam = new DictFeeExam();
                    dictfeeExam.setIdFeeItem(dictfeeitem.getIdFeeItem());
                    dictfeeExam.setIdExamItem(dictexamitems.get(0).getIdExamItem());
                    dictfeeExam.setOperateTime(DateUtil8.getNowTime_EN());
                    dictfeeExam.setIdOperate(operateId);
                    dictfeeExam.setOperateName(operateName);
                    dictFeeExamMapper.insertSelective(dictfeeExam);
                }
            }
            DictExamItem dictexamitem = dictexamitems.get(0);

            VocaPatientExamItem vocaPatientExamItem = null;
            try {
                Example example3 = new Example(VocaPatientExamItem.class);
                example3.createCriteria().andEqualTo("idPatient", idPatient)
                        .andEqualTo("idExamItem", dictexamitem.getIdExamItem())
                        .andEqualTo("idPatientFeeItem",vocaPatientFeeItem.getIdPatientFeeItem());
                List<VocaPatientExamItem> vocaPatientExamItems = vocaPatientExamItemMapper.selectByExample(example3);
                if (CollUtil.isNotEmpty(vocaPatientExamItems)) {
                    // 删除多余检查项
                    for (int i = 1; i < vocaPatientExamItems.size(); i++) {
                        VocaPatientExamItem item = vocaPatientExamItems.get(i);
                        int delete = vocaPatientExamItemMapper.deleteByPrimaryKey(item.getIdPatientExamItem());
                        log.info("删除多余检查项: {},删除结果: {}", item.getIdPatientExamItem(), delete);
                    }
                    vocaPatientExamItem = vocaPatientExamItems.get(0);
                }
            } catch (Exception e) {
                e.printStackTrace();
                log.error("idPatient:{},idExamItem:{},idPatientFeeItem:{}",idPatient,dictexamitem.getIdExamItem(),vocaPatientFeeItem.getIdPatientFeeItem());
                continue;
            }
            if (vocaPatientExamItem != null) {
                //更新
                vocaPatientExamItem.setExamItemName(examinationItem.getItemName());
                vocaPatientExamItem.setFeeItemName(dictfeeitem.getFeeItemName());
                vocaPatientExamItem.setRangeValue(examinationItem.getRangeValue());
                vocaPatientExamItem.setUnit(examinationItem.getUnit());
                vocaPatientExamItem.setExamItemValue(examinationItem.getExamItemValue());
                vocaPatientExamItem.setDiagnosticResult(examinationItem.getExamItemSummary());
                vocaPatientExamItem.setOperateTime(DateUtil8.getNowTime_EN());
                vocaPatientExamItem.setThirdItemCode(examinationItem.getRptItemCode());
                vocaPatientExamItem.setCheckDoctorNamePic(examinationItem.getCheckDoctorNamePic());
                vocaPatientExamItem.setCheckDoctorName(examinationItem.getCheckDoctorName());
                vocaPatientExamItem.setCheckDate(examinationItem.getCheckDate());
                vocaPatientExamItem.setReviewDoctorNamePic(examinationItem.getReviewDoctorNamePic());
                vocaPatientExamItem.setReviewDoctorName(examinationItem.getReviewDoctorName());
                vocaPatientExamItem.setCheckGroupName(examinationItem.getCheckGroupName());
                vocaPatientExamItem.setImageNumber(examinationItem.getImageNumber());
                vocaPatientExamItem.setCheckNumber(examinationItem.getCheckNumber());
                if (StrUtil.isNotBlank(examinationItem.getItemAbnormalFlag())) {
                    vocaPatientExamItem.setLisTag(examinationItem.getItemAbnormalFlag());
                    vocaPatientExamItem.setIdSevereLevel(3);
                }
                if (CollUtil.isNotEmpty(vocapatientfeeitems)) {
                    vocaPatientExamItem.setIdPatientFeeItem(vocapatientfeeitems.get(0).getIdPatientFeeItem());
                }
                int i = vocaPatientExamItemMapper.updateByPrimaryKey(vocaPatientExamItem);
                log.info("检查项信息更新成功: {},更新结果: {}", vocaPatientExamItem.getExamItemName(), i);
            } else {
                //新增
                vocaPatientExamItem = new VocaPatientExamItem();
                vocaPatientExamItem.setIdPatient(idPatient);
                vocaPatientExamItem.setIdExamItem(dictexamitem.getIdExamItem());
                vocaPatientExamItem.setIdDepart(dictexamitem.getIdDepart());
                vocaPatientExamItem.setOperateTime(DateUtil8.getNowTime_EN());
                vocaPatientExamItem.setExamItemName(examinationItem.getItemName());
                vocaPatientExamItem.setExamItemValue(examinationItem.getExamItemValue());
                vocaPatientExamItem.setDiagnosticResult(examinationItem.getExamItemSummary());
                vocaPatientExamItem.setNote(examinationItem.getExamItemNote());
                vocaPatientExamItem.setInterfaceCode1(examinationItem.getItemCode());
                vocaPatientExamItem.setFeeItemName(dictfeeitem.getFeeItemName());
                vocaPatientExamItem.setRangeValue(examinationItem.getRangeValue());
                vocaPatientExamItem.setUnit(examinationItem.getUnit());
                vocaPatientExamItem.setThirdItemCode(examinationItem.getRptItemCode());
                vocaPatientExamItem.setCheckDoctorNamePic(examinationItem.getCheckDoctorNamePic());
                vocaPatientExamItem.setCheckDoctorName(examinationItem.getCheckDoctorName());
                vocaPatientExamItem.setCheckDate(examinationItem.getCheckDate());
                vocaPatientExamItem.setReviewDoctorNamePic(examinationItem.getReviewDoctorNamePic());
                vocaPatientExamItem.setReviewDoctorName(examinationItem.getReviewDoctorName());
                vocaPatientExamItem.setCheckGroupName(examinationItem.getCheckGroupName());
                vocaPatientExamItem.setImageNumber(examinationItem.getImageNumber());
                vocaPatientExamItem.setCheckNumber(examinationItem.getCheckNumber());
                if (StrUtil.isNotBlank(examinationItem.getItemAbnormalFlag())) {
                    vocaPatientExamItem.setLisTag(examinationItem.getItemAbnormalFlag());
                    vocaPatientExamItem.setIdSevereLevel(3);
                }

                if (CollUtil.isNotEmpty(vocapatientfeeitems)) {
                    vocaPatientExamItem.setIdPatientFeeItem(vocapatientfeeitems.get(0).getIdPatientFeeItem());
                }
                int i = vocaPatientExamItemMapper.insertSelective(vocaPatientExamItem);
                log.info("检查项信息录入成功: {},录入结果: {}", vocaPatientExamItem.getExamItemName(), i);
            }

            // 如果属于pacs科室
            Example example1 = new Example(VocaPatientExamItemSign.class);
            example1.createCriteria().andEqualTo("idPatientExamItem",vocaPatientExamItem.getIdPatientExamItem());
            VocaPatientExamItemSign vocapatientexamitemsign = vocaPatientExamItemSignMapper.selectOneByExample(example1);
            if (vocapatientexamitemsign == null && "PACS".equalsIgnoreCase(demonstrationHospitalDepartment.getDepartmentType())) {
                vocapatientexamitemsign = new VocaPatientExamItemSign();
                vocapatientexamitemsign.setIdPatient(idPatient);
                vocapatientexamitemsign.setIdPatientExamItem(vocaPatientExamItem.getIdPatientExamItem());
                vocapatientexamitemsign.setExamItemSignName(examinationItem.getItemName());
                vocapatientexamitemsign.setSignValue(examinationItem.getItemImageDesc());
                vocapatientexamitemsign.setIdSevereLevel(0);
                vocapatientexamitemsign.setOperateTime(DateUtil8.getNowTime_EN());
                int i1 = vocaPatientExamItemSignMapper.insertSelective(vocapatientexamitemsign);
                log.info("pacs检查项签名信息录入成功: {}", i1);
            } else if (vocapatientexamitemsign != null && "PACS".equalsIgnoreCase(demonstrationHospitalDepartment.getDepartmentType())) {
                //更新
                vocapatientexamitemsign.setExamItemSignName(examinationItem.getItemName());
                vocapatientexamitemsign.setSignValue(examinationItem.getItemImageDesc());
                vocapatientexamitemsign.setOperateTime(DateUtil8.getNowTime_EN());
                int i1 = vocaPatientExamItemSignMapper.updateByPrimaryKeySelective(vocapatientexamitemsign);
                log.info("pacs检查项签名信息更新成功: {},更新结果: {}", vocapatientexamitemsign.getExamItemSignName(), i1);
            }
        }
    }


    /**
     * 录入单个科室数据
     * @param idPatient
     * @param passDepart
     * @param demonstrationHospitalDepartment
     * @return
     * @throws InterruptedException
     */
    private boolean saveSingleDepart(Integer idPatient, Set<Integer> passDepart, ExaminationFormDepartImportBO demonstrationHospitalDepartment) throws InterruptedException {
        String departmentName = demonstrationHospitalDepartment.getDepartmentName();
        // 特殊科室：空科室小结/空收费项小结用检查项结果补全（并回写 BO，供后续 saveFeeItem 使用）
        applySpecialDeptSummary(demonstrationHospitalDepartment);
        String departmentSummary = demonstrationHospitalDepartment.getDepartmentSummary();

        // 找到合适的科室
        Example example = new Example(DictDepart.class);
        example.createCriteria().andEqualTo("departName", departmentName);
        DictDepart dictDepartOld = dictdepartMapper.selectOneByExample(example);

        if (dictDepartOld == null) {
            log.error("科室关联信息不存在: {},开始新增", departmentName);
            // 新增科室
            DictDepart dictdepart = new DictDepart();
            dictdepart.setIsState("1");
            dictdepart.setDepartType(demonstrationHospitalDepartment.getDepartmentType());
            dictdepart.setDepartName(departmentName);
            dictdepart.setBriefCode(Py.codeOf(dictdepart.getDepartName()));
            dictdepart.setIdOperate(operateId);
            dictdepart.setOperateName(operateName);
            dictdepart.setOperateTime(DateUtil8.getNowTime_EN());
            dictdepart.setIsShow(1);
            // dictdepart.setDataType(2);
            dictdepart.setThirdIdDepart(demonstrationHospitalDepartment.getDepartmentCode());
            dictdepartMapper.insertSelective(dictdepart);
            log.info("科室新增成功: {}", departmentName);

        }

        // 系统科室信息
        Example example1 = new Example(DictDepart.class);
        example1.createCriteria().andEqualTo("departName", departmentName);
        DictDepart dictdepart = dictdepartMapper.selectOneByExample(example1);
        passDepart.add(dictdepart.getIdDepart());

        // 保存业务科室信息（使用特殊处理后的 departmentSummary，避免只改局部变量未落库）
        VocaPatientDepart vocapatientdepart = new VocaPatientDepart();
        vocapatientdepart.setIdPatient(idPatient);
        vocapatientdepart.setIdDepart(dictdepart.getIdDepart());
        vocapatientdepart.setIsState("1");
        vocapatientdepart.setDepartName(dictdepart.getDepartName());
        vocapatientdepart.setSummary(departmentSummary);
        vocapatientdepart.setSummaryTime(demonstrationHospitalDepartment.getDepartmentSummaryTime());
        vocapatientdepart.setOperateTime(DateUtil8.getNowTime_EN());
        vocapatientdepart.setIdOperate(operateId);
        vocapatientdepart.setOperateName(operateName);
        vocapatientdepart.setThirdIdDepart(demonstrationHospitalDepartment.getDepartmentCode());
        int departInsert = vocaPatientDepartMapper.insertSelective(vocapatientdepart);

        if (departInsert != 1) {
            log.error("科室信息录入失败: {}", departmentName);
            return true;
        }

        // 开始录入收费项
        List<ExaminationFormFeeItemImportBO> demonstrationFeeItemList = demonstrationHospitalDepartment.getExaminationFormFeeItemImportBOList();
        saveFeeItem(idPatient,dictdepart.getIdDepart(),demonstrationFeeItemList, demonstrationHospitalDepartment);
        return false;
    }


    @Override
    public ApiResponse patientConclusions(String patientCode) {
        Example vpExample = new Example(VocaPatient.class);
        vpExample.createCriteria().andEqualTo("patientCode", patientCode);
        VocaPatient vocaPatient = vocapatientMapper.selectOneByExample(vpExample);


        Example example = new Example(Vocapatientconclusion.class);
        example.createCriteria().andEqualTo("idPatient", vocaPatient.getIdPatient())
                .andEqualTo("isState","1")
                .andIn("isMerge", Lists.newArrayList(0, 1))// 被合并结论不推送
                .andEqualTo("deleted",0);
        List<Vocapatientconclusion> vocapatientconclusionList = vocapatientconclusionMapper.selectByExample(example);

        return ApiResponse.ok("成功",vocapatientconclusionList);
    }

    @Override
    public ApiResponse pullConclusionsParam(String patientCode) {
        ReportPushParam reportPushParam = new ReportPushParam();
        Example vpExample = new Example(VocaPatient.class);
        vpExample.createCriteria().andEqualTo("patientCode", patientCode);
        VocaPatient vocaPatient = vocapatientMapper.selectOneByExample(vpExample);
        Map<Integer, DictDepart> departMap = dictdepartMapper.selectAll().stream().collect(Collectors.toMap(DictDepart::getIdDepart, Function.identity()));

        Example example = new Example(Vocapatientconclusion.class);
        example.createCriteria().andEqualTo("idPatient", vocaPatient.getIdPatient())
                .andEqualTo("isState","1")
                .andIn("isMerge", Lists.newArrayList(0, 1))// 被合并结论不推送
                .andEqualTo("deleted",0);
        List<Vocapatientconclusion> vocapatientconclusionList = vocapatientconclusionMapper.selectByExample(example);
        List<ConclusionAndSuggestParam> conclusionAndSuggestList = Lists.newArrayList();
        List<DiseaseInfoParam> diseaseInfoList = Lists.newArrayList();
        vocapatientconclusionList.sort(Comparator.comparing(
                t -> {
                    String displayOrder = t.getDisplayOrder();
                    if (displayOrder == null) {
                        return Integer.MAX_VALUE; // null值放到最后
                    }
                    try {
                        return Integer.parseInt(displayOrder);
                    } catch (NumberFormatException e) {
                        return Integer.MAX_VALUE; // 无法解析为数字的放到最后
                    }
                }
        ));

        // 传结论
        for (Vocapatientconclusion vocapatientconclusion : vocapatientconclusionList) {
            Example example1 = new Example(DictConclusion.class);
            example1.createCriteria().andEqualTo("conclusionName", vocapatientconclusion.getConclusionName());
            // List<DictConclusion> dictConclusions = dictConclusionMapper.selectByExample(example1);

            ConclusionAndSuggestParam conclusionAndSuggest = new ConclusionAndSuggestParam();
            conclusionAndSuggest.setConclusionName(vocapatientconclusion.getConclusionName());
            conclusionAndSuggest.setSuggest(vocapatientconclusion.getSuggest());
            conclusionAndSuggest.setDiseaseExplain(vocapatientconclusion.getAnalysis());
            conclusionAndSuggest.setConclusionOrder(vocapatientconclusion.getDisplayOrder());
            conclusionAndSuggest.setPatientConclusionId(String.valueOf(vocapatientconclusion.getIdPatientconclusion()));
            if (vocapatientconclusion.getIsMerge() != null){
                conclusionAndSuggest.setIsMerge(vocapatientconclusion.getIsMerge());
            }
            if(vocapatientconclusion.getIDPatientConclusionMerge() != null){
                conclusionAndSuggest.setPPatientConclusionId(vocapatientconclusion.getIDPatientConclusionMerge());
            }


            DictDepart dictDepart = departMap.getOrDefault(vocapatientconclusion.getIdDepart(), new DictDepart());
            conclusionAndSuggest.setDeptCode(dictDepart.getThirdIdDepart());
            conclusionAndSuggestList.add(conclusionAndSuggest);

            DiseaseInfoParam diseaseInfo = new DiseaseInfoParam();
            diseaseInfo.setDiseaseName(vocapatientconclusion.getConclusionName());
            diseaseInfo.setDiseaseExplain(vocapatientconclusion.getAnalysis());
            diseaseInfo.setDiseaseOrder(StrUtil.isBlank(vocapatientconclusion.getDisplayOrder()) ? "9999" : vocapatientconclusion.getDisplayOrder());
            diseaseInfo.setPatientConclusionId(String.valueOf(vocapatientconclusion.getIdPatientconclusion()));
            if (vocapatientconclusion.getIsMerge() != null){
                diseaseInfo.setIsMerge(String.valueOf(vocapatientconclusion.getIsMerge()));
            }
            if(vocapatientconclusion.getIDPatientConclusionMerge() != null){
                diseaseInfo.setPPatientConclusionId(String.valueOf(vocapatientconclusion.getIDPatientConclusionMerge()));
            }

            diseaseInfoList.add(diseaseInfo);
        }
        // reportPushParam.setHealthResult(healthResult + "\n" + healthResult4 );
        reportPushParam.setConclusionAndSuggest(conclusionAndSuggestList);
        reportPushParam.setDiseaseInfo(diseaseInfoList);

        return ApiResponse.ok("成功",reportPushParam);
    }
}
