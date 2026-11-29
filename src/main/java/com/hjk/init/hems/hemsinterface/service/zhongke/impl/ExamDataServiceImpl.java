package com.hjk.init.hems.hemsinterface.service.zhongke.impl;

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
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.*;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.PatientExamResultRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.QueryReportNoRequestParam;
import com.hjk.init.hems.hemsinterface.domain.dto.CalendarDataSyncRecordDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.Operate;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;
import com.hjk.init.hems.hemsinterface.enums.PushReportStatusEnum;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import com.hjk.init.hems.hemsinterface.service.SysConfigService;
import com.hjk.init.hems.hemsinterface.service.SysInterfaceLogService;
import com.hjk.init.hems.hemsinterface.service.common.ocr.OcrExamResultEnhanceService;
import com.hjk.init.hems.hemsinterface.service.zhongke.DictDataService;
import com.hjk.init.hems.hemsinterface.service.zhongke.ExamDataService;
import com.hjk.init.hems.hemsinterface.util.*;
import tk.mybatis.mapper.common.Mapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPReply;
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
@Service("zhongkeExamDataService")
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
    private CalendarDepartUpdateTaskMapper calendarDepartUpdateTaskMapper;
    @Resource
    private PrintTemplateConfigMapper printTemplateConfigMapper;
    @Resource
    private DictDataService dictDataService;
    @Resource
    private HttpRequestUtil httpRequestUtil;
    @Resource
    private ZhongkeApiProperties zhongkeApiProperties;
    @Resource
    private SysConfigService sysConfigService;
    @Resource
    private OcrExamResultEnhanceService ocrExamResultEnhanceService;
    @Resource
    private SysInterfaceLogService sysInterfaceLogService;


    // 操作人信息
    Integer operateId = -2;
    @Value("${hospital.operateName:主检系统}")
    String operateName;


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
    private static final String localDir = "/usr/local/helianHome/staticfiles";
    public static final String DICT_VOCAPATIENT_STATE_INIT = "0";

    /**
     * saveSmb URL转换缓存，避免同一次请求中重复处理相同的UNC路径
     * key=原始UNC路径，value=转换后的HTTP URL
     */
    private static final Map<String, String> URL_CACHE = new ConcurrentHashMap<>();

    private static final Map<Integer, String> numStrMap = ImmutableMap.<Integer, String>builder()
            .put(1, "一、")
            .put(2, "二、")
            .put(3, "三、").build();


    @Override
    public void syncPatientByCodes(Integer state, List<String> patientCode) {
        if (CollUtil.isEmpty(patientCode)){
            return;
        }

        for (List<String> patientCodes : ListUtil.split(patientCode, 2)) {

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
            // 保存检查结果
            List<PatientInfoRequest> patientInfoRequests = patientInfoDataResponse.getRows();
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
            URL_CACHE.clear();
        }
    }


    @Override
    public void syncPatientData(Integer state, Boolean isFilterByPatientCode, Date startTime, Integer offsetDays) {
        if(!syncTimeScope()){
            return;
        }
        Date startTime1 = DateUtil.offsetDay(startTime,-offsetDays);
        String startDate = DateUtil.beginOfDay(startTime1).toString();
        String endDate = DateUtil.endOfDay(startTime).toString();
        QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
        queryPatientCodeRequest.setStartTime(startDate);
        queryPatientCodeRequest.setEndTime(endDate);
        queryPatientCodeRequest.setState(state);
        List<PatientCodeResponse> patientCodeResponses = queryReportNo(queryPatientCodeRequest);
        if (CollUtil.isEmpty(patientCodeResponses)){
            return;
        }

        DateTime date = DateUtil.date();
        Example example = new Example(VocaPatient.class);
        example.createCriteria()
                .andEqualTo("deleted",0)
                .andEqualTo("isCalendarData",0)
                // 增加状态5(待初检，本地已存在)的查询，用于区分未同步的体检号；状态6及以上(已总检/已主检)保持原逻辑直接过滤
                .andGreaterThanOrEqualTo("isState", "5")
                .andGreaterThanOrEqualTo("checkFinishTime", date.offset(DateField.DAY_OF_YEAR, -offsetDays).toString("yyyy-MM-dd HH:mm:ss"))
                .andLessThanOrEqualTo("checkFinishTime", DateUtil.date().toString("yyyy-MM-dd HH:mm:ss"));
        List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(example);
        Map<String, VocaPatient> localPatientMap = vocaPatients.stream()
                .collect(Collectors.toMap(VocaPatient::getPatientCode, Function.identity(), (v1, v2) -> v1));

        // 处理排序：本地数据库未同步的体检号排前面优先同步处理；本地已存在(状态5待初检)的排后面处理；状态6及以上已总检的直接过滤不处理
        List<PatientCodeResponse> unSyncList = patientCodeResponses.stream()
                .filter(t -> !localPatientMap.containsKey(t.getPatientCode()))
                .collect(Collectors.toList());
        List<PatientCodeResponse> existList = patientCodeResponses.stream()
                .filter(t -> {
                    VocaPatient localPatient = localPatientMap.get(t.getPatientCode());
                    return localPatient != null && StrUtil.equals(localPatient.getIsState(), "5");
                })
                .collect(Collectors.toList());
        List<PatientCodeResponse> collect = new ArrayList<>();
        collect.addAll(unSyncList);
        collect.addAll(existList);
        log.info("时间段内的体检号：{}，需要查询的体检号：{}，其中未同步(优先处理)：{}，本地已存在状态5(后面处理)：{}，已总检(过滤)：{}",
                patientCodeResponses.size(), collect.size(), unSyncList.size(), existList.size(),
                patientCodeResponses.size() - collect.size());

        for (PatientCodeResponse patientCodeResponse : collect) {
            Integer pageNum = 1;
            Integer pageSize = 20;
            QueryPatientCodeRequest queryData = new QueryPatientCodeRequest();
            queryData.setPageNum(pageNum);
            queryData.setPageSize(pageSize);
            queryData.setStartTime("");
            queryData.setEndTime("");
            queryData.setState(null);// 状态：1=分科完成、2=总检完成，3-总审完成
            queryData.setPatientCodes(Lists.newArrayList(patientCodeResponse.getPatientCode()));

            PatientInfoDataResponse patientInfoDataResponse = getPatientInfoRequestList(queryData);
            if (patientInfoDataResponse == null || CollUtil.isEmpty(patientInfoDataResponse.getRows())) {
                continue;
            }
            // 保存检查结果
            for (PatientInfoRequest patientInfoRequest : patientInfoDataResponse.getRows()) {
                try {
                    patientInfoRequest.setStatus(String.valueOf(state));// 状态：1=分科完成、2=总检完成，3-总审完成
                    importPatientExamData(patientInfoRequest);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
        URL_CACHE.clear();
    }

    private boolean syncTimeScope() {
        Date date = new Date();
        int hour = cn.hutool.core.date.DateUtil.hour(date, true);
        return 6 <= hour && hour <= 19;
    }
    @Override
    public void syncCalendarPatientData(Integer state, Boolean isFilterByPatientCode, Date startTime, Integer offsetDays) {
        for (Integer i = 0; i <= offsetDays; i++) {
            Date targetDate = DateUtil.offsetDay(startTime, -i);
            CalendarDataSyncRecord record = new CalendarDataSyncRecord();
            record.setFinalExamDate(DateUtil.format(targetDate, "yyyyMMdd"));
            executeCalendarData(state, record, 0);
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
        if (StrUtil.isBlank(patientInfoRequest.getPatientCode())) {
            log.info("体检编号为空，数据录入失败");
            return;
        }
        if (CollUtil.isEmpty(patientInfoRequest.getDeptInfos())){
            log.info("体检编号:{}，科室数据为空录入失败", patientInfoRequest.getPatientCode());
            return;
        }
        // 报告数据更新到redis，需要再开数据量比较大
        // exportInitDataToRedis(patientInfoRequest);

        // 如果身份信息已存在且是分科完成的状态，直接返回，如果是分科中，将原数据清掉重新插入
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientCode", patientInfoRequest.getPatientCode());
        VocaPatient oldVocaPatient = selectFirstByExample(vocapatientMapper, example);
        // 报告正在重跑或已在重跑队列（canPushReport=1 / isRunning=1），跳过同步
        if (isRerunningOrQueued(oldVocaPatient)) {
            log.info("体检编号[{}]正在重跑或已在重跑队列，跳过同步", oldVocaPatient.getPatientCode());
            return;
        }
        String md5 = MD5Util.getMD5(JSON.toJSONString(patientInfoRequest.getDeptInfos()));
        patientInfoRequest.setThirdReportMd5(md5);
        if (oldVocaPatient != null && !needReImport(oldVocaPatient, patientInfoRequest)){
            // 分科数据不需要修改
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
        } catch (Exception e) {
            log.error("", e);
            log.error("体检编号：{}，录入异常",patientInfoRequest.getPatientCode());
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
        dictUser.setUsername(userName);
        dictUser.setThirdIdUser(userCode);
        dictUser.setLoginName(userName);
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
        VocaPatient oldVocaPatient = selectFirstByExample(vocapatientMapper, example);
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
        vocapatient.setIdPatientLevel(1);
        vocapatient.setIsCalendarData(0);
        vocapatient.setGeneratePriority(6);
        vocapatient.setDepartment(examinationFormImportBO.getDepartment());
        vocapatient.setPic(examinationFormImportBO.getPic());
        vocapatient.setThirdReportMd5(examinationFormImportBO.getThirdReportMd5());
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
        log.info("合并前的科室数：{}", hospitalDepartmentList.size());
        hospitalDepartmentList = repeatDepartMerge(hospitalDepartmentList);
        log.info("合并后的科室数：{}", hospitalDepartmentList.size());

        CountDownLatch countDownLatch = new CountDownLatch(hospitalDepartmentList.size());
        for (ExaminationFormDepartImportBO examinationFormDepartImportBO : hospitalDepartmentList) {
            threadPoolTaskExecutor.submit(() -> {
                try{
                    String deptName = examinationFormDepartImportBO.getDepartmentName();
                    String deptSummary = dealItemSummary(examinationFormDepartImportBO);
                    // 找到合适的科室：名称或三方科室编码任一匹配即视为已存在（改名时不新增重复科室）
                    DictDepart dictDepartOld = selectDictDepartByNameOrCode(deptName, examinationFormDepartImportBO.getDepartmentCode());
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
                    //系统科室信息：命中的科室直接复用（三方改名时按名称重查会查不到）
                    DictDepart dictdepart = dictDepartOld != null ? dictDepartOld : selectDictDepartByName(deptName);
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

    /**
     * 字典检查项：已存在但外部编码（InterfaceCode1）为空时，用三方编码回填。
     * 回填后后续同步可按编码命中，避免因编码为空而重复新增。
     */
    private void fillDictExamItemCode(DictExamItem dictExamItem, String itemCode) {
        if (dictExamItem == null || StrUtil.isBlank(itemCode) || StrUtil.isNotBlank(dictExamItem.getInterfaceCode1())) {
            return;
        }
        DictExamItem updateDictExamItem = new DictExamItem();
        updateDictExamItem.setIdExamItem(dictExamItem.getIdExamItem());
        updateDictExamItem.setInterfaceCode1(itemCode);
        dictExamItemMapper.updateByPrimaryKeySelective(updateDictExamItem);
        dictExamItem.setInterfaceCode1(itemCode);
        log.info("字典检查项[{}]外部编码为空，已回填为三方编码[{}]", dictExamItem.getExamItemName(), itemCode);
    }

    /**
     * 查第一条：字典/业务表可能存在多行（历史重复数据，例如同一收费项挂在多个科室），
     * 这类查询不能用 selectOneByExample —— 命中多行会抛 TooManyResultsException。
     * 命中多条时记录告警并取第一条，调用方按 "复用已存在记录" 处理。
     */
    private <T> T selectFirstByExample(Mapper<T> mapper, Example example) {
        List<T> list = mapper.selectByExample(example);
        if (CollUtil.isEmpty(list)) {
            return null;
        }
        if (list.size() > 1) {
            StringBuilder condition = new StringBuilder();
            try {
                for (Example.Criteria criteria : example.getOredCriteria()) {
                    for (Example.Criterion criterion : criteria.getAllCriteria()) {
                        condition.append(criterion.getCondition()).append(' ').append(criterion.getValue()).append(' ');
                    }
                }
            } catch (Exception ignore) {
                condition.append("(条件解析失败)");
            }
            log.warn("查询命中{}条记录，取第一条（存在重复字典/重复业务数据，建议排查）：条件[{}]，排序[{}]",
                    list.size(), condition.toString().trim(), example.getOrderByClause());
        }
        return list.get(0);
    }

    /**
     * 字典科室：名称或三方科室编码任意一个匹配即视为已存在（三方改名时不新增重复科室）
     */
    private DictDepart selectDictDepartByNameOrCode(String departName, String thirdIdDepart) {
        DictDepart dictDepart = selectDictDepartByName(departName);
        if (dictDepart == null && StrUtil.isNotBlank(thirdIdDepart)) {
            Example codeExample = new Example(DictDepart.class);
            codeExample.createCriteria().andEqualTo("thirdIdDepart", thirdIdDepart);
            codeExample.setOrderByClause("IS_State DESC, ID_Depart ASC");   // 同编码多条时优先取启用的、ID 最小的
            dictDepart = selectFirstByExample(dictdepartMapper, codeExample);
            if (dictDepart != null) {
                log.info("科室名称[{}]与三方科室编码[{}]不一致，按三方编码命中已有科室[{}]，不新增",
                        departName, thirdIdDepart, dictDepart.getDepartName());
            }
        }
        return dictDepart;
    }

    private DictDepart selectDictDepartByName(String departName) {
        Example example = new Example(DictDepart.class);
        example.createCriteria().andEqualTo("departName", departName);
        example.setOrderByClause("IS_State DESC, ID_Depart ASC");   // 同名多条时优先取启用的、ID 最小的
        return selectFirstByExample(dictdepartMapper, example);
    }

    /**
     * 字典收费项：名称或三方收费项编码任意一个匹配即视为已存在（三方改名时不新增重复收费项）
     */
    private DictFeeItem selectDictFeeItemByNameOrCode(Integer departId, String feeItemName, String feeItemCode) {
        Example example = new Example(DictFeeItem.class);
        example.createCriteria().andEqualTo("idDepart", departId)
                .andEqualTo("feeItemName", feeItemName);
        example.setOrderByClause("IS_State DESC, ID_FeeItem ASC");   // 同名多条时优先取启用的、ID 最小的
        DictFeeItem dictFeeItem = selectFirstByExample(dictFeeItemMapper, example);
        if (dictFeeItem == null && StrUtil.isNotBlank(feeItemCode)) {
            Example codeExample = new Example(DictFeeItem.class);
            codeExample.createCriteria().andEqualTo("idDepart", departId)
                    .andEqualTo("interfaceCode1", feeItemCode);
            codeExample.setOrderByClause("IS_State DESC, ID_FeeItem ASC");   // 同编码多条时优先取启用的、ID 最小的
            dictFeeItem = selectFirstByExample(dictFeeItemMapper, codeExample);
            if (dictFeeItem != null) {
                log.info("字典收费项名称[{}]与三方收费项编码[{}]不一致，按三方编码命中已有收费项[{}]，不新增",
                        feeItemName, feeItemCode, dictFeeItem.getFeeItemName());
            }
        }
        // 收费项已存在但外部编码（InterfaceCode1）为空时，用三方编码回填（便于后续按编码匹配、避免再次重复）
        if (dictFeeItem != null && StrUtil.isBlank(dictFeeItem.getInterfaceCode1()) && StrUtil.isNotBlank(feeItemCode)) {
            DictFeeItem updateDictFeeItem = new DictFeeItem();
            updateDictFeeItem.setIdFeeItem(dictFeeItem.getIdFeeItem());
            updateDictFeeItem.setInterfaceCode1(feeItemCode);
            dictFeeItemMapper.updateByPrimaryKeySelective(updateDictFeeItem);
            dictFeeItem.setInterfaceCode1(feeItemCode);
            log.info("字典收费项[{}]外部编码为空，已回填为三方编码[{}]", dictFeeItem.getFeeItemName(), feeItemCode);
        }
        return dictFeeItem;
    }

    /**
     * 患者科室：名称或三方科室编码任意一个匹配即视为已存在（三方改名时不新增重复科室）
     */
    private VocaPatientDepart selectVocaPatientDepartByNameOrCode(Integer idPatient, String departName, String thirdIdDepart) {
        Example example = new Example(VocaPatientDepart.class);
        example.createCriteria().andEqualTo("idPatient", idPatient)
                .andEqualTo("departName", departName);
        VocaPatientDepart vocaPatientDepart = selectFirstByExample(vocaPatientDepartMapper, example);
        if (vocaPatientDepart == null && StrUtil.isNotBlank(thirdIdDepart)) {
            Example codeExample = new Example(VocaPatientDepart.class);
            codeExample.createCriteria().andEqualTo("idPatient", idPatient)
                    .andEqualTo("thirdIdDepart", thirdIdDepart);
            vocaPatientDepart = selectFirstByExample(vocaPatientDepartMapper, codeExample);
            if (vocaPatientDepart != null) {
                log.info("体检人[{}]的科室名称[{}]与三方科室编码[{}]不一致，按三方编码命中已有科室[{}]，不新增",
                        idPatient, departName, thirdIdDepart, vocaPatientDepart.getDepartName());
            }
        }
        return vocaPatientDepart;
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
     * 科室小结处理，默认直接返回
     * @param examinationFormDepartImportBO
     * @return
     */
    private String dealItemSummary(ExaminationFormDepartImportBO examinationFormDepartImportBO) {
        return examinationFormDepartImportBO.getDepartmentSummary();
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
            // 查询字典收费项：名称或三方收费项编码任一匹配即视为已存在（改名时不新增重复收费项）
            DictFeeItem dictFeeItemOld = selectDictFeeItemByNameOrCode(departId, examinationFormFeeItemImportBO.getFeeItemName(), examinationFormFeeItemImportBO.getFeeItemCode());
            if (dictFeeItemOld != null) {
                passDictFeeItem.add(dictFeeItemOld);
                dictFeeItem = dictFeeItemOld;
            } else {
                // 新增字典收费项
                dictFeeItem = new DictFeeItem();
                dictFeeItem.setIsState(examinationFormFeeItemImportBO.getIsState());
                dictFeeItem.setFeeItemName(examinationFormFeeItemImportBO.getFeeItemName());
                dictFeeItem.setBriefCode(Py.codeOf(examinationFormFeeItemImportBO.getFeeItemName()));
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
                DictFeeItem dictFeeItemNew = selectFirstByExample(dictFeeItemMapper, example1);
                passDictFeeItem.add(dictFeeItemNew);
                dictFeeItem = dictFeeItemNew;
            }
            Example example1 = new Example(VocaPatientFeeItem.class);
            example1.createCriteria().andEqualTo("idPatient", idPatient)
                    .andEqualTo("idFeeItem", dictFeeItem.getIdFeeItem());
            List<VocaPatientFeeItem> vocaPatientFeeItemList = vocaPatientFeeItemMapper.selectByExample(example1);
            if (vocaPatientFeeItemList.size() > 0) {
                continue;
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
                dictExamItem.setBriefCode(Py.codeOf(examinationItem.getItemName()));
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
                DictFeeExam dictFeeExam1 = selectFirstByExample(dictFeeExamMapper, example2);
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
                DictFeeExam dictFeeExam1 = selectFirstByExample(dictFeeExamMapper, example1);
                if (dictFeeExam1 == null) {
                    int i1 = dictFeeExamMapper.insertSelective(dictFeeExam);
                    if (i1 != 1) {
                        log.error("检查项、收费项关联信息录入失败: {}", examinationItem.getItemName());
                    }
                }
            }
            fillDictExamItemCode(dictExamItemList.get(0), examinationItem.getItemCode());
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
                    url = dealPictureUrl(checkUrlItem.getExamCheckFileUrl());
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
     * 图片连接处理
     * @param examCheckFileUrl，如果是smb、ftp等需要处理成http形式后返回连接
     * @return
     */
    public String dealPictureUrl(String examCheckFileUrl) {
        if (StrUtil.isBlank(examCheckFileUrl)) {
            return null;
        }

        // 已经是HTTP URL，直接返回，避免重复处理
        if (StrUtil.startWithIgnoreCase(examCheckFileUrl, "http://")
                || StrUtil.startWithIgnoreCase(examCheckFileUrl, "https://")) {
            return examCheckFileUrl;
        }

        // 先查缓存，避免重复处理相同的URL
        if (URL_CACHE.containsKey(examCheckFileUrl)) {
            String cachedUrl = URL_CACHE.get(examCheckFileUrl);
            log.debug("[dealPictureUrl] 命中缓存: {}", examCheckFileUrl);
            return StrUtil.blankToDefault(cachedUrl, null);
        }

        try {
            // 解析FTP URL: ftp://[user:password@]host:port/path/file.jpg
            java.net.URL ftpUrl = new java.net.URL(examCheckFileUrl);
            if (!"ftp".equalsIgnoreCase(ftpUrl.getProtocol())) {
                log.warn("[dealPictureUrl] 不支持的协议: {}", examCheckFileUrl);
                URL_CACHE.put(examCheckFileUrl, "");
                return null;
            }

            String host = ftpUrl.getHost();
            int port = ftpUrl.getPort() == -1 ? 21 : ftpUrl.getPort();

            // 提取相对路径，去掉开头的 /
            String path = ftpUrl.getPath();
            if (path.startsWith("/")) {
                path = path.substring(1);
            }

            // 从配置文件读取FTP账号密码
            String username = zhongkeApiProperties.getFtpUsername();
            String password = zhongkeApiProperties.getFtpPassword();

            // 构建本地路径，先检查本地缓存（提前到网络请求之前，避免不必要的FTP连接）
            String filePath = StrUtil.format("{}/{}/{}", localDir, "wj", path);
            File localFile = new File(filePath);

            if (localFile.exists() && localFile.isFile() && localFile.length() > 0) {
                String httpUrl = zhongkeApiProperties.getFileHost() + "/staticfiles/wj/" + path;
                URL_CACHE.put(examCheckFileUrl, httpUrl);
                log.info("[dealPictureUrl] 本地文件已存在，跳过FTP下载: {}", filePath);
                return httpUrl;
            }

            log.info("[dealPictureUrl] 开始FTP下载: {}", examCheckFileUrl);

            // 连接FTP并下载文件
            FTPClient ftpClient = new FTPClient();
            ftpClient.setDefaultTimeout(2000);
            try {
                ftpClient.connect(host, port);
                int reply = ftpClient.getReplyCode();
                if (!FTPReply.isPositiveCompletion(reply)) {
                    log.warn("[dealPictureUrl] FTP连接失败, host={}:{}", host, port);
                    URL_CACHE.put(examCheckFileUrl, "");
                    return null;
                }

                if (!ftpClient.login(username, password)) {
                    log.warn("[dealPictureUrl] FTP登录失败, user={} host={}:{}", username, host, port);
                    URL_CACHE.put(examCheckFileUrl, "");
                    return null;
                }

                ftpClient.setFileType(FTP.BINARY_FILE_TYPE);
                ftpClient.enterLocalPassiveMode();

                // 设置控制连接保活，防止文件传输期间控制连接超时被服务端/防火墙断开
                // 防火墙/Docker conntrack 超时通常 60~120s，keepalive 必须比它短
                ftpClient.setControlKeepAliveTimeout(60);
                ftpClient.setControlKeepAliveReplyTimeout(1000);

                // 确保本地目录存在
                File parentDir = localFile.getParentFile();
                if (!parentDir.exists()) {
                    parentDir.mkdirs();
                }

                boolean fileDownloaded = false;
                long downloadStart = System.currentTimeMillis();

                try (OutputStream outputStream = new BufferedOutputStream(new FileOutputStream(localFile))) {
                    fileDownloaded = ftpClient.retrieveFile(ftpUrl.getPath(), outputStream);
                    if (fileDownloaded) {
                        log.info("[dealPictureUrl] retrieveFile完成, 耗时: {}ms", System.currentTimeMillis() - downloadStart);
                    }
                }

                if (!fileDownloaded) {
                    // 清理不完整文件，防止下次误判为"已下载"
                    if (localFile.exists()) {
                        localFile.delete();
                    }
                    log.warn("[dealPictureUrl] FTP文件下载失败: {}", ftpUrl.getPath());
                    URL_CACHE.put(examCheckFileUrl, "");
                    return null;
                }

                // completePendingCommand 可能因控制连接超时被服务端断开而失败，
                // 此时若文件已成功写入本地，容错继续
                boolean connectionDead = false;
                try {
                    ftpClient.completePendingCommand();
                } catch (IOException e) {
                    if (fileDownloaded && localFile.exists() && localFile.length() > 0) {
                        log.warn("[dealPictureUrl] completePendingCommand失败但文件已下载，容错继续: {}", filePath);
                        connectionDead = true;
                    } else {
                        log.info("[dealPictureUrl] 文件下载失败：{}", filePath);
                        connectionDead = true;
                    }
                }

                // logout 在连接已断开时会抛 Broken pipe，同样容错
                if (!connectionDead) {
                    try {
                        ftpClient.logout();
                    } catch (IOException e) {
                        log.warn("[dealPictureUrl] FTP logout失败（连接已断开），文件已下载，忽略: {}", filePath);
                    }
                }
                log.info("[dealPictureUrl] FTP文件下载完成: {}, 总耗时: {}ms", filePath, System.currentTimeMillis() - downloadStart);

                // 返回HTTP URL
                String httpUrl = zhongkeApiProperties.getFileHost() + "/staticfiles/wj/" + path;
                URL_CACHE.put(examCheckFileUrl, httpUrl);
                log.info("[dealPictureUrl] 返回HTTP URL: {}", httpUrl);
                return httpUrl;

            } finally {
                if (ftpClient.isConnected()) {
                    try {
                        ftpClient.disconnect();
                    } catch (IOException e) {
                        log.error("[dealPictureUrl] FTP断开连接异常", e);
                    }
                }
            }
        } catch (Exception e) {
            log.error("[dealPictureUrl] 处理失败, url={}", examCheckFileUrl, e);
            URL_CACHE.put(examCheckFileUrl, "");
            return null;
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
            String type = "physical:types:zhongke:" + patientInfoRequest.getPhysicalTypes();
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
        examinationFormImportBO.setIsCalendarData(patientInfoRequest.getIsCalendarData());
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
            if (StrUtil.isBlank(deptInfo.getDepartId()) && StrUtil.isBlank(deptInfo.getDeptId())) {
                throw new MyBusinessException(-1,"科室id不能为空");
            }
            if (StrUtil.isBlank(deptInfo.getDepartName()) && StrUtil.isBlank(deptInfo.getDeptName())) {
                throw new MyBusinessException(-1,"科室名称不能为空");
            }
            String departmentCode = StrUtil.isBlank(deptInfo.getDeptCode()) ? deptInfo.getDepartCode() : deptInfo.getDeptCode();
            String departmentId = StrUtil.isBlank(deptInfo.getDepartId()) ? deptInfo.getDeptId() : deptInfo.getDepartId();
            String departmentName = StrUtil.isBlank(deptInfo.getDepartName()) ? deptInfo.getDeptName() : deptInfo.getDepartName();
            deptInfo.setDeptId(departmentId);
            deptInfo.setDeptCode(departmentCode);
            deptInfo.setDeptName(departmentName);
            deptInfo.setDepartId(departmentId);
            deptInfo.setDepartCode(departmentCode);
            deptInfo.setDepartName(departmentName);
            ExaminationFormDepartImportBO examinationFormDepartImportBO = new ExaminationFormDepartImportBO();

            examinationFormDepartImportBO.setDepartmentCode(StrUtil.trim(departmentCode));
            examinationFormDepartImportBO.setDepartmentName(deptInfo.getDepartName());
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
            hospitalDepartmentList.add(examinationFormDepartImportBO);
        }
        examinationFormImportBO.setHospitalDepartmentList(hospitalDepartmentList);
        examinationFormImportBO.setConclusionAndSuggest(patientInfoRequest.getConclusionAndSuggest());
        examinationFormImportBO.setHealthGuidance(patientInfoRequest.getHealthGuidance());
        examinationFormImportBO.setThirdReportMd5(patientInfoRequest.getThirdReportMd5());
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

        return StrUtil.format("{}/staticfiles/{}/{}.{}", zhongkeApiProperties.getFileHost(), date, fileName, fileType);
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
            examinationFormFeeItemImportBO.setFeeItemCode(feeItemInfo.getFeeItemId());
            examinationFormFeeItemImportBO.setFeeItemName(feeItemInfo.getFeeItemName());
            examinationFormFeeItemImportBO.setIsState(feeItemInfo.getIsState());
            examinationFormFeeItemImportBO.setSummary(feeItemInfo.getSummary());
            examinationFormFeeItemImportBO.setCheckDate(formatDateTime(feeItemInfo.getCheckDate()));
            String checkDoctorNamePic = StrUtil.format("{}_{}_CheckDoctorNamePic", patientCode, feeItemInfo.getFeeItemId());
            examinationFormFeeItemImportBO.setCheckDoctorNamePic(userNameMap.getOrDefault(feeItemInfo.getReviewDoctorName(), new DictUser()).getSignPicUrl());
            examinationFormFeeItemImportBO.setCheckDoctorName(feeItemInfo.getCheckDoctorName());
            examinationFormFeeItemImportBO.setReviewDoctorName(feeItemInfo.getReviewDoctorName());
            String reviewDoctorNamePic = StrUtil.format("{}_{}_ReviewDoctorNamePic", patientCode, feeItemInfo.getFeeItemId());
            examinationFormFeeItemImportBO.setReviewDoctorNamePic(userNameMap.getOrDefault(feeItemInfo.getReviewDoctorName(), new DictUser()).getSignPicUrl());
            examinationFormFeeItemImportBO.setDisplayOrder(feeItemInfo.getSortNo());
            examinationFormFeeItemImportBO.setIsCheck(examinationFormDepartImportBO.getIsCheck());
            // 设置检查项
            setExamItems(userNameMap, patientCode, feeItemInfo, examinationFormFeeItemImportBO, examinationFormDepartImportBO);
            examinationFormFeeItemImportBOS.add(examinationFormFeeItemImportBO);
        }
        examinationFormDepartImportBO.setExaminationFormFeeItemImportBOList(examinationFormFeeItemImportBOS);
    }

    /**
     * 三方返回的检查项结果（examItemValue）中换行可能被双重转义成字面量 "\n"（反斜杠+n 两个字符），
     * 入库前统一还原为真实换行，避免落库数据中残留 "\n" 字面量。
     * 入参为空或不含反斜杠时原样返回，已是真实换行的数据不受影响。
     */
    private static String unescapeExamItemValue(String examItemValue) {
        if (StrUtil.isBlank(examItemValue) || examItemValue.indexOf('\\') < 0) {
            return examItemValue;
        }
        return examItemValue.replace("\\r\\n", "\n")
                .replace("\\n", "\n")
                .replace("\\r", "\n");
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
        // 同一收费项下检查项图片url去重：三方返回数据中，同一收费项下多个检查项可能携带相同的图片url，仅保留首次出现的url
        Set<String> handledPictureUrls = new HashSet<>();

        for (ExamItemInfoRequest examItemInfo : examItemInfos) {
            ExaminationFormItemImportBO examinationFormItemImportBO = new ExaminationFormItemImportBO();
            if (StrUtil.isBlank(examItemInfo.getExamItemId())) {
                throw new MyBusinessException(-1,"检查项id不能为空");
            }
            if (StrUtil.isBlank(examItemInfo.getExamItemName())) {
                throw new MyBusinessException(-1,"检查项名称不能为空");
            }
            // 三方返回的检查项结果可能携带字面量换行（"\n"），统一还原为真实换行后再落库
            examItemInfo.setExamItemValue(unescapeExamItemValue(examItemInfo.getExamItemValue()));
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
                examinationFormItemImportBO.setItemImageDesc(examItemInfo.getExamItemValue());// 影像描述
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

            List<ExamItemCheckUrl> examItemCheckUrlList = examItemInfo.getExamItemCheckUrls();
            List<ExamItemCheckUrl> dedupedExamItemCheckUrls = new ArrayList<>();
            if (CollUtil.isNotEmpty(examItemCheckUrlList)) {
                for (ExamItemCheckUrl examItemCheckUrl : examItemCheckUrlList) {
                    String checkFileUrl = examItemCheckUrl.getExamCheckFileUrl();
                    // 同一收费项下已出现过的图片url不再重复组装，避免同一图片挂在多个检查项下重复展示
                    if (StrUtil.isBlank(checkFileUrl) || handledPictureUrls.add(checkFileUrl)) {
                        examItemCheckUrl.setExamCheckFileType(getFileTypeByUrl(checkFileUrl));
                        dedupedExamItemCheckUrls.add(examItemCheckUrl);
                    } else {
                        log.info("【setExamItems】收费项={}，检查项={}，重复图片url已过滤: {}",
                                examinationFormFeeItemImportBO.getFeeItemName(),
                                examItemInfo.getExamItemName(),
                                checkFileUrl);
                    }
                }
            }
            examinationFormItemImportBO.setExamItemCheckUrls(dedupedExamItemCheckUrls);
            examinationFormItemImportBOS.add(examinationFormItemImportBO);
        }
        examinationFormFeeItemImportBO.setExaminationItemList(examinationFormItemImportBOS);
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
            String url = zhongkeApiProperties.getApiHost() + ThirdConstant.API_PATIENT_EXAM_BY_ID;
            ThirdApiResponse<List<PatientCodeResponse>> response = httpRequestUtil.sendPost(url, requestParam, new TypeReference<ThirdApiResponse<List<PatientCodeResponse>>>(){}, "查询体检编号", zhongkeApiProperties.isIgnoreSslVerify());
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
        QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
        queryPatientCodeRequest.setPatientCodes(patientCodes);
        PatientInfoDataResponse patientInfoRequestList = getPatientInfoRequestList(queryPatientCodeRequest);
        if (patientInfoRequestList == null || CollUtil.isEmpty(patientInfoRequestList.getRows())){
            return Lists.newArrayList();
        }
        List<PatientStatusDTO> list = Lists.newArrayList();
        for (PatientInfoRequest row : patientInfoRequestList.getRows()) {
            PatientStatusDTO patientStatusDTO = new PatientStatusDTO();
            patientStatusDTO.setPatientCode(row.getPatientCode());
            if (StrUtil.equals(row.getStatus(), "3")){
                patientStatusDTO.setDepartmentStatus("1");
                patientStatusDTO.setFirstCheckStatus("1");
                patientStatusDTO.setFinalCheckStatus("1");
            }else if (StrUtil.equals(row.getStatus(), "2")){
                patientStatusDTO.setDepartmentStatus("1");
                patientStatusDTO.setFirstCheckStatus("1");
            }else if (StrUtil.equals(row.getStatus(), "1")){
                patientStatusDTO.setDepartmentStatus("1");
            }
            patientStatusDTO.setFirstInspectionTime(row.getFirstExamTime());
            patientStatusDTO.setFinalInspectionTime(row.getFianlExamTime());
            patientStatusDTO.setFirstInspectionDoctorId(row.getFirstExamCode());
            patientStatusDTO.setFinalInspectionDoctorId(row.getFinalExamCode());


            list.add(patientStatusDTO);
        }
        return list;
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
            String url = zhongkeApiProperties.getApiHost() + ThirdConstant.API_PATIENT_EXAM_RESULT_QUERY;
            ThirdApiResponse<PatientInfoDataResponse> response = httpRequestUtil.sendPostNotPrintResponseBody(url, patientExamResultRequestParam, new TypeReference<ThirdApiResponse<PatientInfoDataResponse>>(){}, "查询体检人列表", zhongkeApiProperties.isIgnoreSslVerify());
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
            String url = zhongkeApiProperties.getApiHost() + ThirdConstant.API_SYNC_GENERAL_CONCLUSIONS;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, reportPushParam, new TypeReference<ThirdApiResponse<String>>(){}, "主检推送", zhongkeApiProperties.isIgnoreSslVerify());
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
            String url = zhongkeApiProperties.getApiHost() + ThirdConstant.API_REPORT_QUERY;
            Map<String, String> map = Maps.newHashMap();
            map.put("patientCode", patientCode);
            ThirdApiResponse<ReportDataDTO> response = httpRequestUtil.sendPostNotPrintResponseBody(url, map, new TypeReference<ThirdApiResponse<ReportDataDTO>>(){}, "查询主检结论信息", zhongkeApiProperties.isIgnoreSslVerify());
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
        for (List<VocaPatient> patients : ListUtil.split(vocaPatients, 1)){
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
            // 不在时间范围内则空转等待
            while (!inTimeScope()) {
                try {
                    Thread.sleep(60000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            try {
                log.info("开始同步历年报告：{}", calendarDataSyncRecord.getFinalExamDate());
                executeCalendarData(null, calendarDataSyncRecord, 0);
            }catch (Exception e){
                calendarDataSyncRecord.setMessage(ExceptionUtil.stacktraceToString(e));
                calendarDataSyncRecord.setSuccess(2);
            }
            calendarDataSyncRecordMapper.updateByPrimaryKey(calendarDataSyncRecord);
        }

        log.info("同步历年数据结束");

    }

    @Override
    public void compensateFailedCalendarData() {
        // 查询失败的同步记录
        Example example = new Example(CalendarDataSyncRecord.class);
        example.createCriteria().andEqualTo("success", 2);
        List<CalendarDataSyncRecord> failedRecords = calendarDataSyncRecordMapper.selectByExample(example);
        if (CollUtil.isEmpty(failedRecords)) {
            log.info("无失败的历年同步记录，无需补偿");
            return;
        }
        log.info("查询到{}条失败的历年同步记录，开始补偿", failedRecords.size());

        for (CalendarDataSyncRecord record : failedRecords) {
            // 如果FailPatientCodes有值，先清理脏数据
            if (StrUtil.isNotBlank(record.getFailPatientCodes())) {
                List<String> failPatientCodes;
                try {
                    failPatientCodes = JSON.parseArray(record.getFailPatientCodes(), String.class);
                } catch (Exception e) {
                    log.error("解析FailPatientCodes失败，recordId={}，值={}", record.getId(), record.getFailPatientCodes(), e);
                    continue;
                }
                if (CollUtil.isNotEmpty(failPatientCodes)) {
                    log.info("开始清理脏数据，recordId={}，脏数据体检号={}", record.getId(), failPatientCodes);
                    for (String patientCode : failPatientCodes) {
                        try {

                            cleanCalendarDirtyData(patientCode);
                        } catch (Exception e) {
                            log.error("清理脏数据失败，patientCode={}", patientCode, e);
                        }
                    }
                }
            }

            // 重置记录状态
            record.setSuccess(0);
            record.setMessage(null);
            record.setFailPatientCodes(null);
            record.setSyncedReportNum(null);
            record.setOriginalReportNum(null);
            calendarDataSyncRecordMapper.updateByPrimaryKey(record);

            // 不在时间范围内则空转等待
            while (!inTimeScope()) {
                try {
                    Thread.sleep(60000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }

            // 重新执行同步
            try {
                log.info("开始补偿同步历年报告，recordId={}，finalExamDate={}", record.getId(), record.getFinalExamDate());
                executeCalendarData(null, record, 0);
            } catch (Exception e) {
                log.error("补偿同步历年报告失败，recordId={}", record.getId(), e);
                record.setMessage(ExceptionUtil.stacktraceToString(e));
                record.setSuccess(2);
            }
            calendarDataSyncRecordMapper.updateByPrimaryKey(record);
        }

        log.info("历年同步数据补偿结束");
    }

    /**
     * 历年分科数据更新：任务表每批取多少个体检号（游标分页）
     */
    private static final int CALENDAR_UPDATE_BATCH_SIZE = 10;
    /**
     * 历年分科数据更新：一次三方 HTTP 请求批量查询几个体检号（与历年同步任务一致，一次查两个）
     */
    private static final int CALENDAR_UPDATE_QUERY_BATCH_SIZE = 2;
    /**
     * 更新历年分科数据：从 CalendarDepartUpdateTask 表分页（游标 Id 大于上一批最后一条）取 CALENDAR_UPDATE_BATCH_SIZE 个
     * 「未更新」的体检号，每 CALENDAR_UPDATE_QUERY_BATCH_SIZE 个一体检号发一次三方查询，再逐个按三方数据刷新分科数据
     * （内部调用 updateDepart，只更新不新增），循环取直到取空。
     * <p>每个体检号只执行一次：无论成功、失败还是跳过，都会把 IsUpdated 置 1 并记录 Message，
     * 不会被本轮后续批次或下一次任务重复执行。</p>
     * 与历年同步任务一致，仅在夜间（17:00 - 次日 06:00）执行：不在窗口内则挂起等待，窗口恢复后继续处理，不结束任务。
     * 结束条件：任务表无未更新记录 / 线程被中断。
     */
    @Override
    public void updateCalendarDepartData() {
        int remain = calendarDepartUpdateTaskMapper.countUnupdated();
        if (remain <= 0) {
            log.info("无待更新的体检号，更新历年分科数据结束");
            return;
        }
        log.info("开始更新历年分科数据，待更新体检号：{}，每批取{}个，每{}个一体检号发一次三方查询（每个体检号只执行一次）",
                remain, CALENDAR_UPDATE_BATCH_SIZE, CALENDAR_UPDATE_QUERY_BATCH_SIZE);

        int batchNum = 0;
        int lastId = 0;                 // 分页游标：上一批最后一条的 Id
        CalendarBatchStat total = new CalendarBatchStat();

        while (true) {
            // 不在夜间窗口就挂起等待（与历年同步任务一致），窗口恢复后继续处理，任务不退出
            if (!waitInTimeScope()) {
                log.warn("更新历年分科数据被中断，本轮结束，剩余待更新体检号：{}", calendarDepartUpdateTaskMapper.countUnupdated());
                break;
            }

            // 分页取 10 个未更新过的体检号：Id > 上一批最后一条（游标分页，不会反复取同一批）
            List<CalendarDepartUpdateTask> taskList = calendarDepartUpdateTaskMapper.selectUnupdatedList(lastId, CALENDAR_UPDATE_BATCH_SIZE);
            if (CollUtil.isEmpty(taskList)) {
                int unupdated = calendarDepartUpdateTaskMapper.countUnupdated();
                if (unupdated > 0) {
                    // 正常情况下不会出现：每个体检号处理完都会置为已处理，这里只做兜底提示
                    log.warn("本趟扫描完成，仍有{}条未更新（异常情况，请排查任务表状态），本轮结束", unupdated);
                } else {
                    log.info("已无待更新的体检号，任务结束");
                }
                break;
            }
            batchNum++;
            lastId = taskList.get(taskList.size() - 1).getId();

            CalendarBatchStat stat = new CalendarBatchStat();
            updateCalendarTaskBatch(taskList, stat);
            total.add(stat);
            log.info("第{}批完成（游标Id={}）：本批{}个，请求{}次，成功{}，跳过{}，失败{}",
                    batchNum, lastId, taskList.size(), stat.requestNum, stat.updated, stat.skip, stat.fail);
        }

        log.info("更新历年分科数据结束：批次数{}，请求{}次，成功{}，跳过{}，失败{}",
                batchNum, total.requestNum, total.updated, total.skip, total.fail);
    }

    /**
     * 不在执行窗口（17:00 - 次日 06:00）内时挂起等待，窗口恢复后返回 true 继续处理；线程被中断返回 false
     */
    private boolean waitInTimeScope() {
        while (!inTimeScope()) {
            if (!sleepQuietly(60000L)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 安静地睡眠，被中断则恢复中断标记并返回 false
     */
    private boolean sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * 处理一批任务：批内按 CALENDAR_UPDATE_QUERY_BATCH_SIZE 个一体检号分组，每组只发一次三方批量查询，
     * 再按体检号匹配响应数据逐个更新（与历年同步任务一致，一次查两个）。
     */
    private void updateCalendarTaskBatch(List<CalendarDepartUpdateTask> taskList, CalendarBatchStat stat) {
        for (List<CalendarDepartUpdateTask> taskGroup : ListUtil.split(taskList, CALENDAR_UPDATE_QUERY_BATCH_SIZE)) {
            // 先做本地校验：本地不存在/非历年的直接标记跳过，不占用三方查询
            Map<CalendarDepartUpdateTask, VocaPatient> queryTasks = new LinkedHashMap<>();
            for (CalendarDepartUpdateTask task : taskGroup) {
                VocaPatient vocaPatient = checkBeforeQuery(task);
                if (vocaPatient == null) {
                    stat.skip++;
                    continue;
                }
                queryTasks.put(task, vocaPatient);
            }
            if (queryTasks.isEmpty()) {
                continue;
            }

            // 本组体检号只发一次三方请求（一次批量查 CALENDAR_UPDATE_QUERY_BATCH_SIZE 个）
            stat.requestNum++;
            List<String> patientCodes = queryTasks.keySet().stream()
                    .map(CalendarDepartUpdateTask::getPatientCode).collect(Collectors.toList());
            Map<String, PatientInfoRequest> rowMap = queryCalendarPatientInfo(patientCodes);
            boolean queryFailed = rowMap == null;
            for (Map.Entry<CalendarDepartUpdateTask, VocaPatient> entry : queryTasks.entrySet()) {
                PatientInfoRequest patientInfoRequest = queryFailed ? null : rowMap.get(entry.getKey().getPatientCode());
                CalendarUpdateResult result = applyCalendarDepartData(entry.getKey(), entry.getValue(), patientInfoRequest, queryFailed);
                if (result == CalendarUpdateResult.UPDATED) {
                    stat.updated++;
                } else if (result == CalendarUpdateResult.SKIP_DONE) {
                    stat.skip++;
                } else {
                    stat.fail++;
                }
            }
        }
    }

    /**
     * 三方查询前的本地校验：空体检号、本地不存在、非历年数据直接标记跳过。
     *
     * @return 需要继续更新的本地体检数据；null 表示已跳过
     */
    private VocaPatient checkBeforeQuery(CalendarDepartUpdateTask calendarDepartUpdateTask) {
        String patientCode = calendarDepartUpdateTask.getPatientCode();
        if (StrUtil.isBlank(patientCode)) {
            markCalendarTaskSkip(calendarDepartUpdateTask, "跳过：体检号为空");
            return null;
        }
        // 本地必须已存在（历年数据的体检号与三方体检号一致，先按 patientCode 查，兼容按 patientThirdCode 建档的数据）
        VocaPatient vocaPatient = selectVocaPatientByPatientCode(patientCode);
        if (vocaPatient == null) {
            markCalendarTaskSkip(calendarDepartUpdateTask, "跳过：本地不存在该体检号");
            return null;
        }
        // 只更新历年体检数据：非历年不处理，直接认为已处理
        if (!Objects.equals(vocaPatient.getIsCalendarData(), 1)) {
            markCalendarTaskSkip(calendarDepartUpdateTask, "跳过：非历年数据(isCalendarData=" + vocaPatient.getIsCalendarData() + ")");
            return null;
        }
        return vocaPatient;
    }

    /**
     * 一次三方请求批量查询一组体检号。
     *
     * @return 体检号 -> 三方数据；null 表示本次请求失败（整组不可用）
     */
    private Map<String, PatientInfoRequest> queryCalendarPatientInfo(List<String> patientCodes) {
        PatientInfoDataResponse patientInfoDataResponse = getPatientInfoRequestList(buildPatientCodeQueryRequest(patientCodes));
        if (patientInfoDataResponse == null) {
            return null;
        }
        Map<String, PatientInfoRequest> rowMap = new HashMap<>();
        if (CollUtil.isNotEmpty(patientInfoDataResponse.getRows())) {
            for (PatientInfoRequest row : patientInfoDataResponse.getRows()) {
                if (StrUtil.isNotBlank(row.getPatientCode())) {
                    // 同一体检号只取第一行，避免重复数据覆盖
                    rowMap.putIfAbsent(row.getPatientCode(), row);
                }
            }
        }
        return rowMap;
    }

    /**
     * 应用单个体检号的三方数据（只更新本地已存在的数据，不新增）
     *
     * @param patientInfoRequest 该体检号的三方数据；null 表示本组请求未返回该体检号
     * @param queryFailed        本组三方请求是否整体失败
     */
    private CalendarUpdateResult applyCalendarDepartData(CalendarDepartUpdateTask calendarDepartUpdateTask,
                                                         VocaPatient vocaPatient,
                                                         PatientInfoRequest patientInfoRequest,
                                                         boolean queryFailed) {
        if (queryFailed) {
            return markCalendarTaskFail(calendarDepartUpdateTask, "查询三方体检数据失败");
        }
//        if (isRerunningOrQueued(vocaPatient)) {
//            // 只执行一次：正在重跑/排队中的也直接标记为已处理，不再重复执行
//            markCalendarTaskSkip(calendarDepartUpdateTask, "跳过：正在重跑或已在重跑队列");
//            return CalendarUpdateResult.SKIP_DONE;
//        }
        if (patientInfoRequest == null) {
            markCalendarTaskSkip(calendarDepartUpdateTask, "跳过：三方未返回该体检号");
            return CalendarUpdateResult.SKIP_DONE;
        }
        if (CollUtil.isEmpty(patientInfoRequest.getDeptInfos())) {
            markCalendarTaskSkip(calendarDepartUpdateTask, "跳过：三方科室数据为空");
            return CalendarUpdateResult.SKIP_DONE;
        }
        try {
            return doUpdateCalendarDepartData(calendarDepartUpdateTask, vocaPatient, patientInfoRequest);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return markCalendarTaskFail(calendarDepartUpdateTask, "更新被中断");
        } catch (Exception e) {
            log.error("体检号：{}，历年分科数据更新异常", calendarDepartUpdateTask.getPatientCode(), e);
            return markCalendarTaskFail(calendarDepartUpdateTask, e.getMessage());
        }
    }

    /**
     * 执行更新：按三方数据刷新分科数据，成功后才回写 md5 与任务状态
     */
    private CalendarUpdateResult doUpdateCalendarDepartData(CalendarDepartUpdateTask calendarDepartUpdateTask,
                                                            VocaPatient vocaPatient,
                                                            PatientInfoRequest patientInfoRequest) throws InterruptedException {
        String patientCode = calendarDepartUpdateTask.getPatientCode();
        // 历年标记沿用 vp 表里该体检人的值，不写死
        patientInfoRequest.setIsCalendarData(vocaPatient.getIsCalendarData());
        ExaminationFormImportBO examinationFormImportBO = new ExaminationFormImportBO();
        setPatientInfo(patientInfoRequest, examinationFormImportBO);
        // 历年数据不拉图片：saveExamItem 读的是检查项级标记，这里与新增历年数据的处理保持一致
        if (Objects.equals(vocaPatient.getIsCalendarData(), 1)) {
            markCalendarDataForItems(examinationFormImportBO);
        }
        // 按三方最新数据强制刷新，不比对 md5
        if (!updateDepart(vocaPatient.getIdPatient(), examinationFormImportBO)) {
            return markCalendarTaskFail(calendarDepartUpdateTask, "分科数据更新失败（详见日志）");
        }

        // 更新成功才回写 md5 与任务状态，避免"数据没更新、状态却已完成"
        VocaPatient updateVocaPatient = new VocaPatient();
        updateVocaPatient.setIdPatient(vocaPatient.getIdPatient());
        updateVocaPatient.setThirdReportMd5(MD5Util.getMD5(JSON.toJSONString(patientInfoRequest.getDeptInfos())));
        vocapatientMapper.updateByPrimaryKeySelective(updateVocaPatient);

        calendarDepartUpdateTaskMapper.updateSuccess(calendarDepartUpdateTask.getId(), "更新成功");
        log.info("体检号：{}，历年分科数据更新完成", patientCode);
        return CalendarUpdateResult.UPDATED;
    }

    /**
     * 单批/累计处理结果统计
     */
    private static class CalendarBatchStat {
        private int requestNum;
        private int updated;
        private int skip;
        private int fail;

        private void add(CalendarBatchStat other) {
            this.requestNum += other.requestNum;
            this.updated += other.updated;
            this.skip += other.skip;
            this.fail += other.fail;
        }
    }

    private QueryPatientCodeRequest buildPatientCodeQueryRequest(List<String> patientCodes) {
        QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
        queryPatientCodeRequest.setPageNum(1);
        queryPatientCodeRequest.setPageSize(20);
        queryPatientCodeRequest.setStartTime("");
        queryPatientCodeRequest.setEndTime("");
        queryPatientCodeRequest.setState(null);
        queryPatientCodeRequest.setPatientCodes(patientCodes);
        return queryPatientCodeRequest;
    }

    private VocaPatient selectVocaPatientByPatientCode(String patientCode) {
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientCode", patientCode);
        VocaPatient vocaPatient = selectFirstByExample(vocapatientMapper, example);
        if (vocaPatient == null) {
            Example thirdCodeExample = new Example(VocaPatient.class);
            thirdCodeExample.createCriteria().andEqualTo("patientThirdCode", patientCode);
            vocaPatient = selectFirstByExample(vocapatientMapper, thirdCodeExample);
        }
        return vocaPatient;
    }

    /**
     * 历年数据不拉图片：把历年标记同步到检查项。
     * saveExamItem 读的是检查项级的 isCalendarData（非历年才 dealPictureUrl），
     * setExamItems 不会从上层传递，这里与 importPatientCalendarDataResult 的处理保持一致。
     */
    private void markCalendarDataForItems(ExaminationFormImportBO examinationFormImportBO) {
        if (CollUtil.isEmpty(examinationFormImportBO.getHospitalDepartmentList())) {
            return;
        }
        for (ExaminationFormDepartImportBO examinationFormDepartImportBO : examinationFormImportBO.getHospitalDepartmentList()) {
            if (CollUtil.isEmpty(examinationFormDepartImportBO.getExaminationFormFeeItemImportBOList())) {
                continue;
            }
            for (ExaminationFormFeeItemImportBO examinationFormFeeItemImportBO : examinationFormDepartImportBO.getExaminationFormFeeItemImportBOList()) {
                if (CollUtil.isEmpty(examinationFormFeeItemImportBO.getExaminationItemList())) {
                    continue;
                }
                for (ExaminationFormItemImportBO examinationFormItemImportBO : examinationFormFeeItemImportBO.getExaminationItemList()) {
                    examinationFormItemImportBO.setIsCalendarData(1);
                }
            }
        }
    }

    /**
     * 失败：FailCount+1 并直接标记为已处理（IsUpdated=1）—— 每个体检号只执行一遍、不重试，原因记在 Message 里
     */
    private CalendarUpdateResult markCalendarTaskFail(CalendarDepartUpdateTask calendarDepartUpdateTask, String message) {
        String msg = StrUtil.sub(StrUtil.nullToEmpty(message), 0, 1000);
        calendarDepartUpdateTaskMapper.updateFail(calendarDepartUpdateTask.getId(), msg);
        log.error("体检号：{}，历年分科数据更新失败（不再重试）：{}", calendarDepartUpdateTask.getPatientCode(), msg);
        return CalendarUpdateResult.FAILED;
    }

    /**
     * 跳过（本地不存在、三方无数据等）：直接标记为已处理，避免每轮重复取
     */
    private void markCalendarTaskSkip(CalendarDepartUpdateTask calendarDepartUpdateTask, String message) {
        calendarDepartUpdateTaskMapper.updateSkip(calendarDepartUpdateTask.getId(), StrUtil.sub(message, 0, 1000));
        log.info("体检号：{}，{}", calendarDepartUpdateTask.getPatientCode(), message);
    }

    /**
     * 单个体检号的更新结果
     */
    private enum CalendarUpdateResult {
        /**
         * 已更新
         */
        UPDATED,
        /**
         * 跳过并标记为已处理
         */
        SKIP_DONE,
        /**
         * 失败（已标记为已处理，不再重试）
         */
        FAILED
    }

    /**
     * 清理历年同步产生的脏数据
     */
    private void cleanCalendarDirtyData(String patientCode) {
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientCode", patientCode);
        VocaPatient vocapatient = selectFirstByExample(vocapatientMapper, example);
        if (vocapatient == null) {
            log.info("体检号{}不存在，无需清理", patientCode);
            return;
        }
        Integer idPatient = vocapatient.getIdPatient();
        log.info("开始清理体检号{}的脏数据，idPatient={}", patientCode, idPatient);

        Example departExample = new Example(VocaPatientDepart.class);
        departExample.createCriteria().andEqualTo("idPatient", idPatient);
        vocaPatientDepartMapper.deleteByExample(departExample);

        Example examItemExample = new Example(VocaPatientExamItem.class);
        examItemExample.createCriteria().andEqualTo("idPatient", idPatient);
        vocaPatientExamItemMapper.deleteByExample(examItemExample);

        Example feeItemExample = new Example(VocaPatientFeeItem.class);
        feeItemExample.createCriteria().andEqualTo("idPatient", idPatient);
        vocaPatientFeeItemMapper.deleteByExample(feeItemExample);

        Example conclusionExample = new Example(Vocapatientconclusion.class);
        conclusionExample.createCriteria().andEqualTo("idPatient", idPatient);
        vocapatientconclusionMapper.deleteByExample(conclusionExample);

        Example signExample = new Example(VocaPatientExamItemSign.class);
        signExample.createCriteria().andEqualTo("idPatient", idPatient);
        vocaPatientExamItemSignMapper.deleteByExample(signExample);

        vocapatientMapper.deleteByPrimaryKey(idPatient);
        log.info("体检号{}脏数据清理完成", patientCode);
    }

    public void executeCalendarData(Integer state, CalendarDataSyncRecord calendarDataSyncRecord, Integer offsetDays) {
        // 默认起始时间为 前天0点0分0秒
        // 默认结束时间为 当天23点59分59秒
        calendarDataSyncRecord.setSuccess(1);
        DateTime startTime = DateUtil.parse(calendarDataSyncRecord.getFinalExamDate(), "yyyyMMdd");
        String startDate = DateUtil.beginOfDay(DateUtil.offsetDay(startTime,-offsetDays)).toString();
        String endDate = DateUtil.endOfDay(startTime).toString();
        log.info("state:{},拉取体检报告时间范围：{} - {}",state,startDate,endDate);

        QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
        queryPatientCodeRequest.setStartTime(startDate);
        queryPatientCodeRequest.setEndTime(endDate);
        queryPatientCodeRequest.setState(state);
        List<PatientCodeResponse> patientCodeResponses = queryReportNo(queryPatientCodeRequest);
        if (CollUtil.isEmpty(patientCodeResponses)){
            return;
        }

        List<String> failPatientCode = Lists.newArrayList();
        List<String> failMessage = Lists.newArrayList();
        int num = 0;
        int total = 0;
        for (List<PatientCodeResponse> patientCodes : ListUtil.split(patientCodeResponses, 2)) {
            Integer pageNum = 1;
            Integer pageSize = 20;
            QueryPatientCodeRequest queryData = new QueryPatientCodeRequest();
            queryData.setPageNum(pageNum);
            queryData.setPageSize(pageSize);
            queryData.setStartTime("");
            queryData.setEndTime("");
            queryData.setState(null);// 状态：1=分科完成、2=总检完成，3-总审完成
            List<String> codes = patientCodes.stream().map(PatientCodeResponse::getPatientCode).collect(Collectors.toList());
            queryData.setPatientCodes(codes);
            total += patientCodes.size();
            PatientInfoDataResponse patientInfoDataResponse = getPatientInfoRequestList(queryData);
            if (patientInfoDataResponse == null || CollUtil.isEmpty(patientInfoDataResponse.getRows())) {
                continue;
            }

            // 保存检查结果
            for (PatientInfoRequest patientInfoRequest : patientInfoDataResponse.getRows()) {
                try {
                    patientInfoRequest.setIsCalendarData(1);
                    importPatientCalendarData(patientInfoRequest, failPatientCode, failMessage);
                    num++;
                } catch (Exception e) {
                    log.error("", e);
                    calendarDataSyncRecord.setSuccess(2);
                }
            }
        }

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
        VocaPatient oldVocaPatient = selectFirstByExample(vocapatientMapper, example);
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
        // 17点到次日6点拉取历史报告
        Date date = new Date();
        int hour = cn.hutool.core.date.DateUtil.hour(date, true);
        // 17:00 - 次日 06:00：6 点整即停止
        if (17 <= hour || hour < 6) {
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
            String url = zhongkeApiProperties.getApiHost() + ThirdConstant.API_DICT_REPORT_ITEM;
            ThirdApiResponse<PrintTemplateConfigDTO> response = httpRequestUtil.sendPost(url, requestParam, new TypeReference<ThirdApiResponse<PrintTemplateConfigDTO>>(){}, "查询体软打印模板配置", zhongkeApiProperties.isIgnoreSslVerify());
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
        for (List<VocaPatient> patients : ListUtil.split(vocaPatients, 1)) {

            List<String> patientCodes = patients.stream().map(VocaPatient::getPatientCode).collect(Collectors.toList());
            List<PatientStatusDTO> patientStatusRequestList = getPatientStatusRequestList(patientCodes);
            if (CollUtil.isEmpty(patientStatusRequestList)){
                continue;
            }
            Map<String, PatientStatusDTO> map = patientStatusRequestList.stream().collect(Collectors.toMap(PatientStatusDTO::getPatientCode, Function.identity(), (v1, v2) -> v1));
            for (VocaPatient vocaPatient : patients) {
                PatientStatusDTO reportStatusInfoVO = map.get(vocaPatient.getPatientCode());
                if (reportStatusInfoVO == null) {
                    log.error("体检编号：{}，没有报告状态信息",vocaPatient.getPatientCode());
                    continue;
                }
                // 批量查询到此处比较之间，本地状态可能已被现场改动，重新查库取最新状态参与比较
                VocaPatient currentPatient = vocapatientMapper.selectByPrimaryKey(vocaPatient.getIdPatient());
                if (currentPatient == null) {
                    log.error("体检编号：{}，重新查询体检人信息为空，跳过本次同步", vocaPatient.getPatientCode());
                    continue;
                }
                if (!StrUtil.equals(reportStatusInfoVO.getDepartmentStatus(), "1")){
                    // 取消到分科
                    log.info("{}: 退回分科未完成", currentPatient.getPatientCode());
                    // 更新前快照，用于写接口日志记录本次更新内容
                    Map<String, Object> beforeValues = rejectStatusFields(currentPatient);
                    String oldIsState = currentPatient.getIsState();
                    currentPatient.setFinalJudgmentTime("");
                    currentPatient.setFinalJudgmentName("");
                    currentPatient.setFinalInspectionDoctorNamePic("");
                    currentPatient.setFinalExamTime("");
                    currentPatient.setFinalExamName("");
                    currentPatient.setFirstInspectionDoctorNamePic("");
                    currentPatient.setIsState("4");// 分科未完成
                    vocapatientMapper.updateByPrimaryKeySelective(currentPatient);
                    // 触发了更新动作，往 sys_interface_log 写一条记录，写清楚本次更新了哪些字段
                    insertStatusSyncUpdateLog(currentPatient,
                            "同步体软状态：体软分科未完成(departmentStatus≠1)，本地状态" + oldIsState + "→4(分科未完成)",
                            beforeValues, rejectStatusFields(currentPatient));
                    continue;
                }
                if (StrUtil.equals(currentPatient.getIsState(), "6") &&
                        !StrUtil.equals(reportStatusInfoVO.getFirstCheckStatus(), "1")){
                    // 取消到初检
                    log.info("{}: 退回待初检", currentPatient.getPatientCode());
                    // 更新前快照，用于写接口日志记录本次更新内容
                    Map<String, Object> beforeValues = rejectStatusFields(currentPatient);
                    String oldIsState = currentPatient.getIsState();
                    currentPatient.setFinalJudgmentTime("");
                    currentPatient.setFinalJudgmentName("");
                    currentPatient.setFinalInspectionDoctorNamePic("");
                    currentPatient.setFinalExamTime("");
                    currentPatient.setFinalExamName("");
                    currentPatient.setFirstInspectionDoctorNamePic("");
                    currentPatient.setIsState("5");// 待初检
                    vocapatientMapper.updateByPrimaryKeySelective(currentPatient);
                    // 触发了更新动作，往 sys_interface_log 写一条记录，写清楚本次更新了哪些字段
                    insertStatusSyncUpdateLog(currentPatient,
                            "同步体软状态：体软初检未完成(firstCheckStatus≠1)，本地状态" + oldIsState + "→5(待初检)",
                            beforeValues, rejectStatusFields(currentPatient));
                    continue;
                }
                if (StrUtil.equals(currentPatient.getIsState(), "8") &&
                        !StrUtil.equals(reportStatusInfoVO.getFinalCheckStatus(), "1")){
                    // 取消到待终审
                    log.info("{}: 退回待终审", currentPatient.getPatientCode());
                    // 更新前快照，用于写接口日志记录本次更新内容
                    Map<String, Object> beforeValues = rejectStatusFields(currentPatient);
                    String oldIsState = currentPatient.getIsState();
                    currentPatient.setFinalJudgmentTime("");
                    currentPatient.setFinalJudgmentName("");
                    currentPatient.setFinalInspectionDoctorNamePic("");
                    currentPatient.setIsState("6");// 待终审
                    vocapatientMapper.updateByPrimaryKeySelective(currentPatient);
                    // 触发了更新动作，往 sys_interface_log 写一条记录，写清楚本次更新了哪些字段
                    insertStatusSyncUpdateLog(currentPatient,
                            "同步体软状态：体软终审未完成(finalCheckStatus≠1)，本地状态" + oldIsState + "→6(待终审)",
                            beforeValues, rejectStatusFields(currentPatient));
                }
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
            log.info("{}: 退回分科未完成", vocaPatient.getPatientCode());
            vocaPatient.setFinalJudgmentTime("");
            vocaPatient.setFinalJudgmentName("");
            vocaPatient.setFinalInspectionDoctorNamePic("");
            vocaPatient.setFinalExamTime("");
            vocaPatient.setFinalExamName("");
            vocaPatient.setFirstInspectionDoctorNamePic("");
            vocaPatient.setIsState("4");// 分科未完成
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
                .andEqualTo("isCalendarData", "0")
                .andGreaterThanOrEqualTo("checkFinishTime", date.offset(DateField.DAY_OF_YEAR, -days).toString("yyyy-MM-dd HH:mm:ss"))
                .andLessThanOrEqualTo("checkFinishTime", DateUtil.date().toString("yyyy-MM-dd HH:mm:ss"));
        List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(example);
        log.info("size = {}", vocaPatients.size());
        if (CollUtil.isEmpty(vocaPatients)) {
            return;
        }

        for (List<VocaPatient> patients : ListUtil.split(vocaPatients, 1)){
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
                // 批量查询到此处比较之间，本地状态可能已被现场改动，重新查库取最新状态参与比较
                VocaPatient currentPatient = vocapatientMapper.selectByPrimaryKey(vocaPatient.getIdPatient());
                if (currentPatient == null) {
                    log.error("体检编号：{}，重新查询体检人信息为空，跳过本次同步", vocaPatient.getPatientCode());
                    continue;
                }
                if (StrUtil.equals(currentPatient.getIsState(), "8")){
                    log.error("体检编号：{}，本地状态已为终审完成，跳过本次同步", vocaPatient.getPatientCode());
                    continue;
                }

                if (StrUtil.equals(reportStatusInfoVO.getFinalCheckStatus(), "1")){
                    // 同步报告终审状态
                    setFinalCheckStatus(reportStatusInfoVO, currentPatient);
                    continue;
                }
                if (StrUtil.equals(currentPatient.getIsState(), "5")
                        && StrUtil.equals(reportStatusInfoVO.getFirstCheckStatus(), "1")){
                    // 同步报告初审状态
                    setFirstCheckStatus(reportStatusInfoVO, currentPatient);
                }
            }
        }
    }

    private void setFirstCheckStatus(PatientStatusDTO reportStatusInfoVO, VocaPatient vocaPatient) {
        // 更新前快照，用于写接口日志记录本次更新内容
        Map<String, Object> beforeValues = firstCheckStatusFields(vocaPatient);
        String oldIsState = vocaPatient.getIsState();
        DictUser dictUser = dictUserMapper.queryDictUserByThirdIdUser(reportStatusInfoVO.getFirstInspectionDoctorId());
        Optional<DictUser> optional = Optional.ofNullable(dictUser);
        vocaPatient.setIdFinalExam(optional.map(DictUser::getIdUser).orElse(1));
        vocaPatient.setFinalExamName(optional.map(DictUser::getUsername).orElse("管理员"));
        vocaPatient.setFinalExamTime(formatDateTime(reportStatusInfoVO.getFirstInspectionTime()));
        vocaPatient.setFirstInspectionDoctorNamePic(optional.map(DictUser::getSignPicUrl).orElse(""));
        vocaPatient.setIsState("6");
        vocaPatient.setNote("定时任务更新总检状态");
        vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
        log.info("定时任务更新初检状态: {}", vocaPatient.getPatientCode());
        // 触发了更新动作，往 sys_interface_log 写一条记录，写清楚本次更新了哪些字段
        insertStatusSyncUpdateLog(vocaPatient,
                "同步体软状态：体软返回初检完成(firstCheckStatus=1)，本地状态" + oldIsState + "→6(待终审)",
                beforeValues, firstCheckStatusFields(vocaPatient));
    }

    private void setFinalCheckStatus(PatientStatusDTO reportStatusInfoVO, VocaPatient vocaPatient) {
        // 更新前快照，用于写接口日志记录本次更新内容
        Map<String, Object> beforeValues = finalCheckStatusFields(vocaPatient);
        String oldIsState = vocaPatient.getIsState();
        DictUser firstDoctor = dictUserMapper.queryDictUserByThirdIdUser(reportStatusInfoVO.getFirstInspectionDoctorId());
        Optional<DictUser> firstDoctorOptional = Optional.ofNullable(firstDoctor);
        vocaPatient.setIdFinalExam(firstDoctorOptional.map(DictUser::getIdUser).orElse(1));
        vocaPatient.setFinalExamName(firstDoctorOptional.map(DictUser::getUsername).orElse("管理员"));
        vocaPatient.setFinalExamTime(formatDateTime(reportStatusInfoVO.getFirstInspectionTime()));
        vocaPatient.setFirstInspectionDoctorNamePic(firstDoctorOptional.map(DictUser::getSignPicUrl).orElse(""));

        DictUser dictUser = dictUserMapper.queryDictUserByThirdIdUser(reportStatusInfoVO.getFinalInspectionDoctorId());
        Optional<DictUser> optional = Optional.ofNullable(dictUser);
        vocaPatient.setIdFinalJudgment(optional.map(DictUser::getIdUser).orElse(1));
        vocaPatient.setFinalJudgmentName(optional.map(DictUser::getUsername).orElse("管理员"));
        vocaPatient.setFinalJudgmentTime(formatDateTime(reportStatusInfoVO.getFinalInspectionTime()));
        vocaPatient.setFinalInspectionDoctorNamePic(optional.map(DictUser::getSignPicUrl).orElse(""));
        vocaPatient.setIsState("8");
        vocaPatient.setNote("定时任务更新总检状态");
        vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
        log.info("定时任务更新终审状态: {}", vocaPatient.getPatientCode());
        // 触发了更新动作，往 sys_interface_log 写一条记录，写清楚本次更新了哪些字段
        insertStatusSyncUpdateLog(vocaPatient,
                "同步体软状态：体软返回终审完成(finalCheckStatus=1)，本地状态" + oldIsState + "→8(终审完成)",
                beforeValues, finalCheckStatusFields(vocaPatient));
    }

    /**
     * 初检状态更新涉及的字段快照（字段名 -> 当前值），顺序即接口日志中的展示顺序
     */
    private Map<String, Object> firstCheckStatusFields(VocaPatient vocaPatient) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("主检医生ID(idFinalExam)", vocaPatient.getIdFinalExam());
        fields.put("主检医生姓名(finalExamName)", vocaPatient.getFinalExamName());
        fields.put("主检时间(finalExamTime)", vocaPatient.getFinalExamTime());
        fields.put("初检医生签名(firstInspectionDoctorNamePic)", vocaPatient.getFirstInspectionDoctorNamePic());
        fields.put("体检状态(isState)", vocaPatient.getIsState());
        fields.put("备注(note)", vocaPatient.getNote());
        return fields;
    }

    /**
     * 终审状态更新涉及的字段快照（字段名 -> 当前值），顺序即接口日志中的展示顺序
     */
    private Map<String, Object> finalCheckStatusFields(VocaPatient vocaPatient) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("主检医生ID(idFinalExam)", vocaPatient.getIdFinalExam());
        fields.put("主检医生姓名(finalExamName)", vocaPatient.getFinalExamName());
        fields.put("主检时间(finalExamTime)", vocaPatient.getFinalExamTime());
        fields.put("初检医生签名(firstInspectionDoctorNamePic)", vocaPatient.getFirstInspectionDoctorNamePic());
        fields.put("终审医生ID(idFinalJudgment)", vocaPatient.getIdFinalJudgment());
        fields.put("终审医生姓名(finalJudgmentName)", vocaPatient.getFinalJudgmentName());
        fields.put("终审时间(finalJudgmentTime)", vocaPatient.getFinalJudgmentTime());
        fields.put("终审医生签名(finalInspectionDoctorNamePic)", vocaPatient.getFinalInspectionDoctorNamePic());
        fields.put("体检状态(isState)", vocaPatient.getIsState());
        fields.put("备注(note)", vocaPatient.getNote());
        return fields;
    }

    /**
     * 打回/退回状态更新涉及的字段快照（字段名 -> 当前值），顺序即接口日志中的展示顺序
     * <p>覆盖 syncRejectStatus 的三条回退分支用到的字段；"退回待终审"分支不会清空主检、初检相关字段，
     * 这些字段在日志中会标记为「是否变化=false」，便于确认本次更新没有清掉它们。</p>
     */
    private Map<String, Object> rejectStatusFields(VocaPatient vocaPatient) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("终审时间(finalJudgmentTime)", vocaPatient.getFinalJudgmentTime());
        fields.put("终审医生姓名(finalJudgmentName)", vocaPatient.getFinalJudgmentName());
        fields.put("终审医生签名(finalInspectionDoctorNamePic)", vocaPatient.getFinalInspectionDoctorNamePic());
        fields.put("主检时间(finalExamTime)", vocaPatient.getFinalExamTime());
        fields.put("主检医生姓名(finalExamName)", vocaPatient.getFinalExamName());
        fields.put("初检医生签名(firstInspectionDoctorNamePic)", vocaPatient.getFirstInspectionDoctorNamePic());
        fields.put("体检状态(isState)", vocaPatient.getIsState());
        return fields;
    }

    /**
     * 定时任务同步体软状态触发了本地更新动作时，往 sys_interface_log 写一条记录，写清楚本次更新了什么
     * <p>send_param：每个被更新字段的「旧值 / 新值 / 是否变化」对比；
     * req_param：触发原因 + 变更字段清单 + 更新后的字段快照；
     * note：触发原因（保持简短，避免超出列长度）；interface_desc：定时任务同步体软状态-更新体检人信息；
     * third_url：体软体检状态来源接口。</p>
     *
     * @param vocaPatient   体检人（已完成赋值并已更新数据库）
     * @param triggerReason 触发更新的原因
     * @param beforeValues  更新前字段快照
     * @param afterValues   更新后字段快照
     */
    private void insertStatusSyncUpdateLog(VocaPatient vocaPatient, String triggerReason,
                                          Map<String, Object> beforeValues, Map<String, Object> afterValues) {
        try {
            Map<String, Map<String, Object>> compare = new LinkedHashMap<>();
            List<String> changedFields = new ArrayList<>();
            for (Map.Entry<String, Object> entry : beforeValues.entrySet()) {
                String fieldName = entry.getKey();
                Object oldValue = entry.getValue();
                Object newValue = afterValues.get(fieldName);
                boolean fieldChanged = !Objects.equals(oldValue, newValue);
                if (fieldChanged) {
                    changedFields.add(fieldName);
                }
                Map<String, Object> diff = new LinkedHashMap<>();
                diff.put("旧值", oldValue == null ? "" : String.valueOf(oldValue));
                diff.put("新值", newValue == null ? "" : String.valueOf(newValue));
                diff.put("是否变化", fieldChanged);
                compare.put(fieldName, diff);
            }
            Map<String, Object> updateDetail = new LinkedHashMap<>();
            updateDetail.put("触发原因", triggerReason);
            updateDetail.put("变更字段", changedFields.isEmpty() ? "无（与库中值一致）" : changedFields);
            // 记录本次状态更新发生（变更）当时的 canPushReport 值：canPushReport=1 表示报告在重跑队列、不允许再推送
            updateDetail.put("当时canPushReport值", vocaPatient.getCanPushReport());
            updateDetail.put("更新后字段", afterValues);

            SysInterfaceLog interfaceLog = new SysInterfaceLog();
            interfaceLog.setPatientCode(vocaPatient.getPatientCode());
            interfaceLog.setIdPatient(vocaPatient.getIdPatient());
            interfaceLog.setInterfaceDesc("定时任务同步体软状态-更新体检人信息");
            interfaceLog.setThirdUrl(zhongkeApiProperties.getApiHost() + ThirdConstant.API_PATIENT_EXAM_RESULT_QUERY);
            interfaceLog.setSendParam(JSON.toJSONString(compare));
            interfaceLog.setReqParam(JSON.toJSONString(updateDetail));
            interfaceLog.setNote("触发原因：" + triggerReason);
            interfaceLog.setIsState(1);
            interfaceLog.setCreateTime(new Date());
            interfaceLog.setEndTime(new Date());
            sysInterfaceLogService.insertLogEntity(interfaceLog);
            log.info("定时任务同步体软状态触发更新，体检号：{}，已写入接口日志，触发原因：{}，变更字段：{}",
                    vocaPatient.getPatientCode(), triggerReason, changedFields);
        } catch (Exception e) {
            // 写日志失败不能影响状态同步主流程
            log.error("定时任务同步体软状态更新记录写入接口日志失败，体检号：{}", vocaPatient.getPatientCode(), e);
        }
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

                String directoryPath = "/usr/local/helianHome/staticfiles/";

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

        importPatientResult(examinationFormImportBO);

    }

    @Override
    public void syncGeneralReport(String patientCode) throws Exception{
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
            VocaPatient vocaPatient = selectFirstByExample(vocapatientMapper, example);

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
                // 更新失败时不写 md5，避免下次被判定为"无变化"而永远不再重试
                if (!updateDepart(vocaPatient.getIdPatient(), examinationFormImportBO)) {
                    log.error("体检编号：{}，分科数据更新失败，md5 不更新，等待下次重试", vocaPatient.getPatientCode());
                    continue;
                }
                vocaPatient.setThirdReportMd5(md5);
                vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
            }
        }
    }


    /**
     * 更新分科数据（科室/收费项/检查项）：存在则更新，不存在则新增
     *
     * @return true-全部科室处理成功；false-有科室处理失败（异常或新增失败），调用方不应把本次更新视为成功
     */
    private boolean updateDepart(Integer idPatient, ExaminationFormImportBO examinationFormImportBO) throws InterruptedException {

        List<ExaminationFormDepartImportBO> hospitalDepartmentList = examinationFormImportBO.getHospitalDepartmentList();
        // 对重复科室进行收费项合并
        hospitalDepartmentList = repeatDepartMerge(hospitalDepartmentList);

        // 各科室并行处理，失败信息统一收集（原实现把异常 printStackTrace 吞掉，导致上层误判成功、md5/任务状态被写成已完成）
        List<String> failMessages = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch countDownLatch = new CountDownLatch(hospitalDepartmentList.size());
        for (ExaminationFormDepartImportBO demonstrationHospitalDepartment : hospitalDepartmentList) {
            threadPoolTaskExecutor.submit(() -> {
                try{
                    String departmentName = demonstrationHospitalDepartment.getDepartmentName();
                    String departmentSummary = dealItemSummary(demonstrationHospitalDepartment);
                    // 名称或三方科室编码任一匹配即视为已存在（改名时走更新分支，不再新增科室）
                    VocaPatientDepart vocaPatientDepart = selectVocaPatientDepartByNameOrCode(idPatient, departmentName, demonstrationHospitalDepartment.getDepartmentCode());

                    if (vocaPatientDepart != null) {
                        vocaPatientDepart.setSummary(departmentSummary);
                        vocaPatientDepartMapper.updateByPrimaryKey(vocaPatientDepart);
                        // 开始录入收费项
                        List<ExaminationFormFeeItemImportBO> demonstrationFeeItemList = demonstrationHospitalDepartment.getExaminationFormFeeItemImportBOList();
                        updateFeeItem(idPatient,vocaPatientDepart.getIdDepart(),demonstrationFeeItemList,demonstrationHospitalDepartment);
                    } else {
                        Set<Integer> passDepart = new HashSet<>();
                        // 注意：saveSingleDepart 返回 true 表示失败
                        if (saveSingleDepart(idPatient,passDepart,demonstrationHospitalDepartment)) {
                            failMessages.add("科室[" + demonstrationHospitalDepartment.getDepartmentName() + "]新增失败");
                        }
                    }

                }catch (Exception e) {
                    failMessages.add("科室[" + demonstrationHospitalDepartment.getDepartmentName() + "]更新异常：" + e.getMessage());
                    log.error("体检号{}，科室[{}]更新异常", idPatient, demonstrationHospitalDepartment.getDepartmentName(), e);
                } finally {
                    countDownLatch.countDown();
                }
            });

        }
        countDownLatch.await();
        if (CollUtil.isNotEmpty(failMessages)) {
            log.error("体检号{}，分科数据更新失败，失败科室{}个：{}", idPatient, failMessages.size(), failMessages);
            return false;
        }
        return true;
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
            // 查询字典收费项：名称或三方收费项编码任一匹配即视为已存在（改名时不新增重复收费项）
            DictFeeItem dictFeeItemOld = selectDictFeeItemByNameOrCode(departId, demonstrationFeeItem.getFeeItemName(), demonstrationFeeItem.getFeeItemCode());
            if (dictFeeItemOld != null) {
                dictFeeItem = dictFeeItemOld;
            } else {
                dictFeeItem = new DictFeeItem();
                dictFeeItem.setIsState(demonstrationFeeItem.getIsState());
                dictFeeItem.setFeeItemName(demonstrationFeeItem.getFeeItemName());
                dictFeeItem.setBriefCode(Py.codeOf(demonstrationFeeItem.getFeeItemName()));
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
                DictFeeItem dictFeeItemNew = selectFirstByExample(dictFeeItemMapper, example1);
                dictFeeItem = dictFeeItemNew;
            }
            //查询收费项：名称或三方收费项编码任一匹配即视为已存在（改名时不新增重复收费项）
            Example example = new Example(VocaPatientFeeItem.class);
            example.createCriteria().andEqualTo("idPatient",idPatient)
                    .andEqualTo("idDepart", departId)
                    .andEqualTo("feeItemName", demonstrationFeeItem.getFeeItemName());
            VocaPatientFeeItem vocaPatientFeeItem = selectFirstByExample(vocaPatientFeeItemMapper, example);
            if (vocaPatientFeeItem == null && StrUtil.isNotBlank(demonstrationFeeItem.getFeeItemCode())) {
                Example codeExample = new Example(VocaPatientFeeItem.class);
                codeExample.createCriteria().andEqualTo("idPatient", idPatient)
                        .andEqualTo("thirdFeeCode", demonstrationFeeItem.getFeeItemCode());
                vocaPatientFeeItem = selectFirstByExample(vocaPatientFeeItemMapper, codeExample);
                if (vocaPatientFeeItem != null) {
                    log.info("体检人[{}]的收费项名称[{}]与三方收费项编码[{}]不一致，按三方编码命中已有收费项[{}]，不新增",
                            idPatient, demonstrationFeeItem.getFeeItemName(), demonstrationFeeItem.getFeeItemCode(), vocaPatientFeeItem.getFeeItemName());
                }
            }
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
                dictExamItem.setBriefCode(Py.codeOf(examinationItem.getItemName()));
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
                DictFeeExam dictfeeExam1 = selectFirstByExample(dictFeeExamMapper, example2);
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
            // 检查项字典已存在但外部编码为空 → 用三方编码回填（便于后续按编码匹配、避免再次重复）
            fillDictExamItemCode(dictexamitems.get(0), examinationItem.getItemCode());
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
            VocaPatientExamItemSign vocapatientexamitemsign = selectFirstByExample(vocaPatientExamItemSignMapper, example1);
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
        String departmentSummary = dealItemSummary(demonstrationHospitalDepartment);

        // 找到合适的科室：名称或三方科室编码任一匹配即视为已存在（改名时不新增重复科室）
        DictDepart dictDepartOld = selectDictDepartByNameOrCode(departmentName, demonstrationHospitalDepartment.getDepartmentCode());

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

        // 系统科室信息：命中的科室直接复用（三方改名时按名称重查会查不到）
        DictDepart dictdepart = dictDepartOld != null ? dictDepartOld : selectDictDepartByName(departmentName);
        passDepart.add(dictdepart.getIdDepart());

        // 保存业务科室信息
        VocaPatientDepart vocapatientdepart = new VocaPatientDepart();
        vocapatientdepart.setIdPatient(idPatient);
        vocapatientdepart.setIdDepart(dictdepart.getIdDepart());
        vocapatientdepart.setIsState("1");
        vocapatientdepart.setDepartName(dictdepart.getDepartName());
        vocapatientdepart.setSummary(demonstrationHospitalDepartment.getDepartmentSummary());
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
        VocaPatient vocaPatient = selectFirstByExample(vocapatientMapper, vpExample);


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
        VocaPatient vocaPatient = selectFirstByExample(vocapatientMapper, vpExample);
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
