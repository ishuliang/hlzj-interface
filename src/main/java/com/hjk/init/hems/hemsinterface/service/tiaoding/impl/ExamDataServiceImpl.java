package com.hjk.init.hems.hemsinterface.service.tiaoding.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.exceptions.ExceptionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdcardUtil;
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
import com.hjk.init.hems.hemsinterface.domain.bo.tiaoding.*;
import com.hjk.init.hems.hemsinterface.domain.bo.tiaoding.PatientExamResultRequestParam;
import com.hjk.init.hems.hemsinterface.domain.bo.tiaoding.QueryReportNoRequestParam;
import com.hjk.init.hems.hemsinterface.domain.dto.CalendarDataSyncRecordDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.Operate;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;
import com.hjk.init.hems.hemsinterface.enums.PushReportStatusEnum;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import com.hjk.init.hems.hemsinterface.service.SysConfigService;
import com.hjk.init.hems.hemsinterface.service.tiaoding.DictDataService;
import com.hjk.init.hems.hemsinterface.service.tiaoding.ExamDataService;
import com.hjk.init.hems.hemsinterface.util.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.io.BufferedWriter;
import java.io.File;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author zlp
 * @description
 * @since 2026/2/28
 */
@Slf4j
@Service("tiaodingExamDataService")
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
    private TiaodingApiProperties tiaodingApiProperties;
    @Resource
    private SysConfigService sysConfigService;

    @Resource
    private TrVocaPatientSSMMapper trVocaPatientSSMMapper;
    @Resource
    private TrVocaPatientSSMDetailMapper trVocaPatientSSMDetailMapper;
    @Resource
    private SsmProblemDao ssmProblemDao;
    @Resource
    private SsmProSubjectDao ssmProSubjectDao;
    @Resource
    private SsmSubChoiceDao ssmSubChoiceDao;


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
            // 保存检查结果
            for (PatientInfoRequest patientInfoRequest : patientInfoDataResponse.getRows()) {
                try {
                    patientInfoRequest.setStatus(String.valueOf(state));// 状态：1=分科完成、2=总检完成，3-总审完成
                    importPatientExamData(patientInfoRequest);
                } catch (Exception e) {
                    log.info("体检号：{}导入异常", patientInfoRequest.getPatientCode());
                    log.error("", e);
                }
            }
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
                .andGreaterThanOrEqualTo("isState", "6")
                .andGreaterThanOrEqualTo("checkFinishTime", date.offset(DateField.DAY_OF_YEAR, -offsetDays).toString("yyyy-MM-dd HH:mm:ss"))
                .andLessThanOrEqualTo("checkFinishTime", DateUtil.date().toString("yyyy-MM-dd HH:mm:ss"));
        List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(example);

        Set<String> exits = vocaPatients.stream().map(VocaPatient::getPatientCode).collect(Collectors.toSet());
        // 过滤已经主检的体检号，减少查询
        List<PatientCodeResponse> collect = patientCodeResponses.stream().filter(t -> !exits.contains(t.getPatientCode())).collect(Collectors.toList());
        log.info("时间段内的体检号：{}，需要查询的体检号：{}", patientCodeResponses.size(), collect.size());
        for (List<PatientCodeResponse> patientCodes : ListUtil.split(collect, 10)) {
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
    }

    @Override
    public void syncCalendarPatientData(Integer state, Boolean isFilterByPatientCode, Date startTime, Integer offsetDays) {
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

        for (List<PatientCodeResponse> patientCodes : ListUtil.split(patientCodeResponses, 10)) {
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

            PatientInfoDataResponse patientInfoDataResponse = getPatientInfoRequestList(queryData);
            if (patientInfoDataResponse == null || CollUtil.isEmpty(patientInfoDataResponse.getRows())) {
                break;
            }
            // 保存检查结果
            for (PatientInfoRequest patientInfoRequest : patientInfoDataResponse.getRows()) {
                try {
                    patientInfoRequest.setStatus(String.valueOf(state));// 状态：1=分科完成、2=总检完成，3-总审完成
                    importPatientCalendarData(patientInfoRequest, Lists.newArrayList(), Lists.newArrayList());
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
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
        VocaPatient oldVocaPatient = vocapatientMapper.selectOneByExample(example);
        // 报告正在重跑或已在重跑队列（canPushReport=1 / isRunning=1），跳过同步
        if (isRerunningOrQueued(oldVocaPatient)) {
            log.info("体检编号[{}]正在重跑或已在重跑队列，跳过同步", oldVocaPatient.getPatientCode());
            return;
        }
        String md5 = MD5Util.getMD5(JSON.toJSONString(patientInfoRequest.getDeptInfos()));
        patientInfoRequest.setThirdReportMd5(md5);
        if (oldVocaPatient != null && !needReImport(oldVocaPatient, patientInfoRequest)){
            // 分科数据不需要修改，仅同步初审医生信息
            syncPreFinalExam(patientInfoRequest.getPreExamName(), oldVocaPatient.getIdPatient(), oldVocaPatient.getPreFinalExamName());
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
            // 录入完成后写入初审医生信息：重新同步可能删除并重建体检人，必须使用最新的 idPatient
            syncPreFinalExam(patientInfoRequest.getPreExamName(), vocapatient.getIdPatient(), vocapatient.getPreFinalExamName());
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
        // 保存问卷数据
        if (CollUtil.isNotEmpty(examinationFormImportBO.getHealthQuestions())){
            saveHealthQuestions(vocapatient, examinationFormImportBO.getHealthQuestions());
        }
        return vocapatient;
    }

    private void saveHealthQuestions(VocaPatient vocapatient, List<HealthQuestion> healthQuestions) {
        try {
            Map<String, List<HealthQuestion>> collect = healthQuestions.stream()
                    .filter(t -> StrUtil.isNotBlank(t.getQuestionnaireTypeId()))
                    .collect(Collectors.groupingBy(HealthQuestion::getQuestionnaireTypeId));
            for (Map.Entry<String, List<HealthQuestion>> healthQuestion : collect.entrySet()) {
                HealthQuestion healthQuestion1 = healthQuestion.getValue().get(0);
                String questionnaireTypeName = healthQuestion1.getQuestionnaireTypeName();

                // 1. 根据问卷名称查询/创建问卷字典
                SsmProblem ssmProblem = getOrCreateSsmProblem(questionnaireTypeName);

                TrVocaPatientSSM trVocaPatientSSM = new TrVocaPatientSSM();
                trVocaPatientSSM.setIdentityCard(vocapatient.getIdentityCard());
                trVocaPatientSSM.setIdPro(ssmProblem.getIdPro());
                trVocaPatientSSM.setFirstTitle(questionnaireTypeName);
                trVocaPatientSSM.setCreatetime(DateUtil.now());
                trVocaPatientSSM.setPatientName(vocapatient.getPatientName());
                trVocaPatientSSM.setSex(vocapatient.getSex());
                trVocaPatientSSM.setAge(vocapatient.getAge());
                trVocaPatientSSM.setMarriage(vocapatient.getMarriage());
                trVocaPatientSSM.setPhone(vocapatient.getPhone());
                trVocaPatientSSM.setBirthday(vocapatient.getBirthday());
                trVocaPatientSSM.setIdPatient(vocapatient.getIdPatient());
                trVocaPatientSSM.setPatientCode(vocapatient.getPatientCode());

                trVocaPatientSSMMapper.insert(trVocaPatientSSM);

                for (HealthQuestion question : healthQuestion.getValue()) {
                    if (CollUtil.isEmpty(question.getQuestionnaireTopicList())) {
                        continue;
                    }
                    for (QuestionnaireTopic questionnaireTopic : question.getQuestionnaireTopicList()) {
                        // 2. 根据题目名称查询/创建题目字典
                        SsmProSubject ssmProSubject = getOrCreateSsmProSubject(
                                ssmProblem.getIdPro(), questionnaireTopic.getQuestionnaireTopic(), question.getType());

                        TrVocaPatientSSMdetail trVocaPatientSSMdetail = new TrVocaPatientSSMdetail();
                        trVocaPatientSSMdetail.setIdPatientSsm(String.valueOf(trVocaPatientSSM.getIdPatientSSM()));
                        trVocaPatientSSMdetail.setIdSub(ssmProSubject.getIdSub());
                        trVocaPatientSSMdetail.setSubName(questionnaireTopic.getQuestionnaireTopic());
                        trVocaPatientSSMdetail.setIsSelected(1);

                        // 3. 非文本类型才查询/创建选项字典
                        if (ssmProSubject.getAnsType() != null && ssmProSubject.getAnsType() != 0) {
                            SsmSubChoice ssmSubChoice = getOrCreateSsmSubChoice(
                                    ssmProSubject.getIdSub(), questionnaireTopic.getAnswer());
                            trVocaPatientSSMdetail.setIdChoice(String.valueOf(ssmSubChoice.getIdChoice()));
                        }

                        trVocaPatientSSMdetail.setChoiceName(questionnaireTopic.getAnswer());
                        trVocaPatientSSMDetailMapper.insert(trVocaPatientSSMdetail);
                    }
                }
            }
            log.info("{}：问卷数据插入成功", vocapatient.getPatientCode());
        } catch (Exception e) {
            log.error("保存问卷数据异常！", e);
        }
    }

    /**
     * 根据问卷名称查询问卷字典，不存在则创建
     */
    private SsmProblem getOrCreateSsmProblem(String firstTitle) {
        Example example = new Example(SsmProblem.class);
        example.createCriteria().andEqualTo("firstTitle", firstTitle);
        SsmProblem ssmProblem = ssmProblemDao.selectOneByExample(example);
        if (ssmProblem != null) {
            return ssmProblem;
        }
        // 不存在则创建
        ssmProblem = new SsmProblem();
        ssmProblem.setFirstTitle(firstTitle);
        ssmProblem.setIsState(1);
        ssmProblem.setIdOperate(operateId);
        ssmProblem.setOperateName(operateName);
        ssmProblem.setOperateTime(DateUtil.now());
        ssmProblemDao.insertSelective(ssmProblem);
        // 获取自增主键
        ssmProblem = ssmProblemDao.selectOneByExample(example);
        return ssmProblem;
    }

    /**
     * 根据题目名称和问卷ID查询题目字典，不存在则创建
     */
    private SsmProSubject getOrCreateSsmProSubject(Integer idPro, String subName, String questionType) {
        Example example = new Example(SsmProSubject.class);
        example.createCriteria().andEqualTo("idPro", idPro).andEqualTo("subName", subName);
        SsmProSubject ssmProSubject = ssmProSubjectDao.selectOneByExample(example);
        if (ssmProSubject != null) {
            return ssmProSubject;
        }
        // 不存在则创建
        ssmProSubject = new SsmProSubject();
        ssmProSubject.setIdPro(idPro);
        ssmProSubject.setSubName(subName);
        ssmProSubject.setIsNecessary(0);
        ssmProSubject.setAnsType(mapAnsType(questionType));
        ssmProSubject.setIdOperate(operateId);
        ssmProSubject.setOperateName(operateName);
        ssmProSubject.setOperateTime(DateUtil.now());
        ssmProSubjectDao.insertSelective(ssmProSubject);
        // 获取自增主键
        ssmProSubject = ssmProSubjectDao.selectOneByExample(example);
        return ssmProSubject;
    }

    /**
     * 根据选项名称和题目ID查询选项字典，不存在则创建
     */
    private SsmSubChoice getOrCreateSsmSubChoice(Integer idSub, String choiceName) {
        if (StrUtil.isBlank(choiceName)) {
            // 答案为空时返回一个空壳对象，idChoice 为 null
            return new SsmSubChoice();
        }
        Example example = new Example(SsmSubChoice.class);
        example.createCriteria().andEqualTo("idSub", idSub).andEqualTo("choiceName", choiceName);
        SsmSubChoice ssmSubChoice = ssmSubChoiceDao.selectOneByExample(example);
        if (ssmSubChoice != null) {
            return ssmSubChoice;
        }
        // 不存在则创建
        ssmSubChoice = new SsmSubChoice();
        ssmSubChoice.setIdSub(idSub);
        ssmSubChoice.setChoiceName(choiceName);
        ssmSubChoice.setIdOperate(operateId);
        ssmSubChoice.setOperateName(operateName);
        ssmSubChoice.setOperateTime(DateUtil.now());
        // 计算 displayOrder
        Integer maxOrder = ssmSubChoiceDao.selectMaxOrderBySubId(idSub);
        ssmSubChoice.setDisplayOrder(String.valueOf(maxOrder == null ? 1 : maxOrder + 1));
        ssmSubChoiceDao.insertSelective(ssmSubChoice);
        // 获取自增主键
        ssmSubChoice = ssmSubChoiceDao.selectOneByExample(example);
        return ssmSubChoice;
    }

    /**
     * 将问题类型映射为答案类型: 0=文本 1=单选 2=多选
     */
    private Integer mapAnsType(String questionType) {
        if (StrUtil.isBlank(questionType)) {
            return 0;
        }
        switch (questionType) {
            case "单选":
                return 1;
            case "多选":
                return 2;
            default:
                return 0;
        }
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
     * 同步初审医生信息到体检人表（vp）：按姓名查询人员字典，不存在则新增，
     * 再写入 ID_PreFinalExam、PreFinalExamName。初审医生姓名未变化时不更新。
     *
     * @param preExamName             调鼎同步的初审医生姓名
     * @param idPatient               体检人ID
     * @param currentPreFinalExamName vp 表当前初审医生姓名
     */
    private void syncPreFinalExam(String preExamName, Integer idPatient, String currentPreFinalExamName) {
        if (StrUtil.isBlank(preExamName) || idPatient == null) {
            return;
        }
        // 初审医生姓名没有变化，无需更新 vp
        if (StrUtil.equals(currentPreFinalExamName, preExamName)) {
            return;
        }
        try {
            DictUser dictUser = getOrCreateDictUserByName(preExamName);
            if (dictUser == null) {
                return;
            }
            VocaPatient update = new VocaPatient();
            update.setIdPatient(idPatient);
            update.setIdPreFinalExam(dictUser.getIdUser());
            update.setPreFinalExamName(dictUser.getUsername());
            vocapatientMapper.updateByPrimaryKeySelective(update);
        } catch (Exception e) {
            // 初审医生为附属同步字段，异常只记录日志，不阻断分科数据导入/刷新
            log.error("同步初审医生异常，preExamName={}，idPatient={}", preExamName, idPatient, e);
        }
    }

    /**
     * 按姓名查询人员字典，不存在时新增一条（医生角色、启用状态、默认密码）。
     */
    private DictUser getOrCreateDictUserByName(String userName) {
        Example example = new Example(DictUser.class);
        example.createCriteria().andEqualTo("username", userName);
        List<DictUser> dictUsers = dictUserMapper.selectByExample(example);
        if (CollUtil.isNotEmpty(dictUsers)) {
            return dictUsers.get(0);
        }
        log.info("初审医生不存在，新增人员字典：{}", userName);
        DictUser dictUser = new DictUser();
        dictUser.setUsername(userName);
        dictUser.setLoginName(userName);
        dictUser.setIsState("1");
        dictUser.setIdOperate(-1);
        dictUser.setIsSuper("0");
        dictUser.setIdRole(ROLE_ID);
        dictUser.setNote("系统同步");
        dictUser.setOperatename("管理员");
        dictUser.setOperatetime(DateUtil.now());
        dictUser.setLoginPassword(MD5Util.getMD5(defaultPassword));
        dictUserMapper.insertSelective(dictUser);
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
//        hospitalDepartmentList = repeatDepartMerge(hospitalDepartmentList);

        CountDownLatch countDownLatch = new CountDownLatch(hospitalDepartmentList.size());
        for (ExaminationFormDepartImportBO examinationFormDepartImportBO : hospitalDepartmentList) {
            threadPoolTaskExecutor.submit(() -> {
                try{
                    String deptName = examinationFormDepartImportBO.getDepartmentName();
                    String deptSummary = examinationFormDepartImportBO.getDepartmentSummary();
                    if (!"LIS".equals(examinationFormDepartImportBO.getDepartmentType())){
                        String itemSummaryKey = sysConfigService.getConfigValue("itemSummaryKey");
                        if (!StrUtil.isBlank(itemSummaryKey)){
                            // 处理检查项小结
                            String str = dealItemSummary(examinationFormDepartImportBO, itemSummaryKey);
                            if (StrUtil.isNotBlank(str)){
                                deptSummary = str;
                            }

                        }

                    }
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
                    vocapatientdepart.setIdOperate(operateId);
                    vocapatientdepart.setOperateName(operateName);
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

    private String dealItemSummary(ExaminationFormDepartImportBO examinationFormDepartImportBO,String itemSummaryKey) {
        List<String> keys = StrUtil.split(itemSummaryKey, ",");
        StringBuilder str = new StringBuilder();
        if (CollUtil.isEmpty(examinationFormDepartImportBO.getExaminationFormFeeItemImportBOList())){
            return "";
        }
        for (ExaminationFormFeeItemImportBO examinationFormFeeItemImportBO : examinationFormDepartImportBO.getExaminationFormFeeItemImportBOList()) {
            if (CollUtil.isEmpty(examinationFormFeeItemImportBO.getExaminationItemList())){
                continue;
            }
            for (ExaminationFormItemImportBO examinationFormItemImportBO : examinationFormFeeItemImportBO.getExaminationItemList()) {
                if (StrUtil.isBlank(examinationFormItemImportBO.getExamItemValue())){
                    continue;
                }
                // 遍历是否包含小结关键字
                for (String key : keys) {
                    if (StrUtil.contains(examinationFormItemImportBO.getItemName(), key)){
                        str.append(examinationFormItemImportBO.getExamItemValue()).append("\n");
                        break;
                    }
                }
            }
        }

        return str.toString();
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
                DictFeeItem dictFeeItemNew = dictFeeItemMapper.selectOneByExample(example1);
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
            vocaPatientExamItem.setOperateTime(StrUtil.isBlank(examinationItem.getExamItemSignTime()) ? DateUtil8.getNowTime_EN() : examinationItem.getExamItemSignTime());
            vocaPatientExamItem.setExamItemName(examinationItem.getItemName());
            vocaPatientExamItem.setExamItemValue(examinationItem.getExamItemValue());
            vocaPatientExamItem.setDiagnosticResult(examinationItem.getItemImageDesc());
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
                VocaPatientExamItemPicture examitemPicture = new VocaPatientExamItemPicture();
                examitemPicture.setIdPatient(vocaPatientExamItem.getIdPatient());
                examitemPicture.setIdPatientExamItem(idPatientExamItem);
                examitemPicture.setIdDepart(vocaPatientExamItem.getIdDepart());
                examitemPicture.setPictureUrl(StrUtil.replace(checkUrlItem.getExamCheckFileUrl(), "192.129.5.104", "1.100.210.38"));
                examitemPicture.setCollectionTime(DateUtil.now());
                examitemPicture.setFileFrom(1);
                examitemPicture.setIsState("1");
                if (StrUtil.isNotBlank(checkUrlItem.getExamCheckFileType())) {
                    examitemPicture.setFileType(Integer.valueOf(checkUrlItem.getExamCheckFileType()));
                }
                vocaPatientExamItemPictureMapper.insertSelective(examitemPicture);

                List<VocaPatientExamItemPictureConvert> vocaPatientExamItemPictureConvertList = new ArrayList<>();
                VocaPatientExamItemPictureConvert vocaPatientExamItemPictureConvert = new VocaPatientExamItemPictureConvert();
                vocaPatientExamItemPictureConvert.setPictureCode(checkUrlItem.getExamCheckFileUrl());
                vocaPatientExamItemPictureConvert.setPictureUrl(checkUrlItem.getExamCheckFileUrl());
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

            Example example6 = new Example(TrVocaPatientSSM.class);
            example6.createCriteria().andEqualTo("idPatient",vocapatient.getIdPatient());
            trVocaPatientSSMMapper.deleteByExample(example6);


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
        if (physicalNameMap.containsKey(patientInfoRequest.getPhysicalTypesName())){
            examinationFormImportBO.setPhysicalTypes(physicalNameMap.get(patientInfoRequest.getPhysicalTypesName()));
            examinationFormImportBO.setPhysicalTypesName(patientInfoRequest.getPhysicalTypesName());
        }else if (StrUtil.isBlank(patientInfoRequest.getPhysicalTypesName())){
            examinationFormImportBO.setPhysicalTypes("physical:types:A");
            examinationFormImportBO.setPhysicalTypesName("健康体检");
        } else {
            String py = Py.codeOf(patientInfoRequest.getPhysicalTypesName());
            String type = "physical:types:tiaoding:" + patientInfoRequest.getPhysicalTypes();
            // 新体检类型写入字典
            physicalNameMap.put(patientInfoRequest.getPhysicalTypesName(), type);
            SysCodeType sysCodeType = new SysCodeType();
            sysCodeType.setTypeCode(type);
            sysCodeType.setTypeName(patientInfoRequest.getPhysicalTypesName());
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
            examinationFormImportBO.setPhysicalTypesName(patientInfoRequest.getPhysicalTypesName());
        }

        examinationFormImportBO.setPatientName(patientInfoRequest.getPatientName());
        examinationFormImportBO.setPatientCode(patientInfoRequest.getPatientCode());
        examinationFormImportBO.setPatientIdCard(StrUtil.isBlank(patientInfoRequest.getIdCard()) ? patientInfoRequest.getPatientCode() : patientInfoRequest.getIdCard());
        if(StrUtil.equals("1", patientInfoRequest.getGender())){
            examinationFormImportBO.setPatientGender("1");
        }else if (StrUtil.equals("0", patientInfoRequest.getGender())){
            examinationFormImportBO.setPatientGender("2");
        } else if (StrUtil.isBlank(patientInfoRequest.getGender()) && StrUtil.isNotBlank(patientInfoRequest.getIdCard())) {
            examinationFormImportBO.setPatientGender(getGenderByIdCard(patientInfoRequest.getIdCard()));
        }else {
            examinationFormImportBO.setPatientGender("0");
        }

        examinationFormImportBO.setPatientPhone(patientInfoRequest.getPhone());
        if (StrUtil.equals("0", patientInfoRequest.getMarried())){
            examinationFormImportBO.setMarriage("2");
        } else if (StrUtil.equals("1", patientInfoRequest.getMarried())) {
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

        List<ExaminationFormDepartImportBO> hospitalDepartmentList = new ArrayList<>();

        for (DeptInfoRequest deptInfo : deptInfos) {
            if (StrUtil.isBlank(deptInfo.getDeptId())) {
                throw new MyBusinessException(-1,"科室id不能为空");
            }
            if (StrUtil.isBlank(deptInfo.getDeptName())) {
                throw new MyBusinessException(-1,"科室名称不能为空");
            }
            ExaminationFormDepartImportBO examinationFormDepartImportBO = new ExaminationFormDepartImportBO();
            examinationFormDepartImportBO.setDepartmentCode(StrUtil.isBlank(deptInfo.getDeptId()) ? deptInfo.getDeptCode() : deptInfo.getDeptId());
            examinationFormDepartImportBO.setDepartmentName(deptInfo.getDeptName());
            if ("dept.picture".equalsIgnoreCase(deptInfo.getDepartType())) {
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
        examinationFormImportBO.setHealthQuestions(patientInfoRequest.getHealthQuestions());
    }

    private String getGenderByIdCard(String idCard) {
        if (StrUtil.isBlank(idCard)){
            return "0";
        }
        try {
            int gender = IdcardUtil.getGenderByIdCard(idCard);
            if (gender == 1){
                return "1";
            } else if (gender == 0) {
                return "2";
            }
        }catch (Exception e){
            log.error("从身份证中提取性别异常：", e);
        }
        return "0";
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

        return StrUtil.format("{}/staticfiles/{}/{}.{}", tiaodingApiProperties.getFileHost(), date, fileName, fileType);
    }

    private String formatDateTime(String dateTime) {
        if (StrUtil.isBlank(dateTime)){
            return "";
        }
        // 定义输入和输出的日期时间格式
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

            String checkDoctorNamePic = StrUtil.format("{}_{}_CheckDoctorNamePic", patientCode, feeItemInfo.getFeeItemId());
            examinationFormFeeItemImportBO.setCheckDoctorNamePic(userNameMap.getOrDefault(feeItemInfo.getReviewDoctorName(), new DictUser()).getSignPicUrl());
            // 从检查项列表中取第一个检查项的值
            List<ExamItemInfoRequest> examItemInfos = feeItemInfo.getExamItemInfos();
            ExamItemInfoRequest firstExamItem = CollUtil.isNotEmpty(examItemInfos) ? examItemInfos.get(0) : null;
            examinationFormFeeItemImportBO.setCheckDate(firstExamItem != null ? formatDateTime(firstExamItem.getExamItemOperateTime()) : "");
            examinationFormFeeItemImportBO.setCheckDoctorName(firstExamItem != null ? firstExamItem.getExamItemOperateName() : "");
            examinationFormFeeItemImportBO.setReviewDoctorName(firstExamItem != null ? firstExamItem.getExamItemSignId() : "");
            examinationFormFeeItemImportBO.setReviewDate(firstExamItem != null ? formatDateTime(firstExamItem.getExamItemSignName()) : "");
            String reviewDoctorNamePic = StrUtil.format("{}_{}_ReviewDoctorNamePic", patientCode, feeItemInfo.getFeeItemId());
            examinationFormFeeItemImportBO.setReviewDoctorNamePic(userNameMap.getOrDefault(feeItemInfo.getReviewDoctorName(), new DictUser()).getSignPicUrl());
            examinationFormFeeItemImportBO.setDisplayOrder(feeItemInfo.getSortNo());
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

        // 过滤重复检查项：判断条件 检查项名称 + examItemValue，重复的保留首次出现
        Set<String> examItemKeySet = new HashSet<>();
        List<ExamItemInfoRequest> distinctExamItemInfos = new ArrayList<>(examItemInfos.size());
        for (ExamItemInfoRequest examItemInfo : examItemInfos) {
            String key = StrUtil.nullToEmpty(examItemInfo.getExamItemName()) + "-" + StrUtil.nullToEmpty(examItemInfo.getExamItemValue());
            if (examItemKeySet.add(key)) {
                distinctExamItemInfos.add(examItemInfo);
            } else {
                log.info("同步分科数据过滤重复检查项：检查项名称={}，examItemValue={}", examItemInfo.getExamItemName(), examItemInfo.getExamItemValue());
            }
        }
        if (distinctExamItemInfos.size() != examItemInfos.size()) {
            log.info("同步分科数据检查项去重完成：原始{}条，去重后{}条", examItemInfos.size(), distinctExamItemInfos.size());
        }
        examItemInfos = distinctExamItemInfos;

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
            if (StrUtil.equals(examinationFormDepartImportBO.getDepartmentType(), "PACS")){
                examinationFormItemImportBO.setItemImageDesc(examItemInfo.getExamItemValue());// 影像描述
            }
            if (StrUtil.contains(examinationFormDepartImportBO.getDepartmentName(), "心电")){
                examItemInfo.setAbnormalFlag(".");// 心电项目默认给异常
                examItemInfo.setExamItemLisTag(".");
            }
            examinationFormItemImportBO.setCheckDate(formatDateTime(examItemInfo.getCheckDate()));
            String checkDoctorNamePic = StrUtil.format("{}_{}_CheckDoctorNamePic", patientCode, examItemInfo.getExamItemId());
            examinationFormItemImportBO.setCheckDoctorNamePic(userNameMap.getOrDefault(examItemInfo.getCheckDoctorName(), new DictUser()).getSignPicUrl());
            examinationFormItemImportBO.setCheckDoctorName(examItemInfo.getExamItemOperateName());// 检查医生
            examinationFormItemImportBO.setCheckDate(formatDateTime(examItemInfo.getExamItemOperateTime()));
            examinationFormItemImportBO.setReviewDoctorName(examItemInfo.getExamItemSignId());// 审核医生
            examinationFormItemImportBO.setExamItemSignTime(examItemInfo.getExamItemSignName());// 审核时间
            examinationFormItemImportBO.setExamItemSignName(examItemInfo.getExamItemSignId());// 审核医生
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
            examinationFormItemImportBO.setRangeValue(examItemInfo.getRangeValue());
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
            String url = tiaodingApiProperties.getApiHost() + ThirdConstant.API_PATIENT_EXAM_BY_ID;
            ThirdApiResponse<List<PatientCodeResponse>> response = httpRequestUtil.sendPost(url, requestParam, new TypeReference<ThirdApiResponse<List<PatientCodeResponse>>>(){}, "查询体检编号", tiaodingApiProperties.isIgnoreSslVerify());
            if (response.getCode() == 200){
                return response.getRsp();
            }else {
                log.info("查询体检编号失败");
            }
        }catch (Exception e){
            log.error("查询体检编号异常", e);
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
            }else if (StrUtil.equals(row.getStatus(), "1") || StrUtil.equals(row.getStatus(), "4")){
                patientStatusDTO.setDepartmentStatus("1");
            }
            patientStatusDTO.setFirstInspectionTime(row.getFirstExamTime());
            patientStatusDTO.setFinalInspectionTime(row.getFinalExamTime());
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
            String url = tiaodingApiProperties.getApiHost() + ThirdConstant.API_PATIENT_EXAM_RESULT_QUERY;
            ThirdApiResponse<PatientInfoDataResponse> response = httpRequestUtil.sendPostNotPrintResponseBody(url, patientExamResultRequestParam, new TypeReference<ThirdApiResponse<PatientInfoDataResponse>>(){}, "查询体检人列表", tiaodingApiProperties.isIgnoreSslVerify());
            if (response.getCode() == 200){
                return response.getRsp();
            }else {
                log.info("查询体检人列表失败：{}", response);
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
            String url = tiaodingApiProperties.getApiHost() + ThirdConstant.API_SYNC_GENERAL_CONCLUSIONS;
            ThirdApiResponse<String> response = httpRequestUtil.sendPost(url, reportPushParam, new TypeReference<ThirdApiResponse<String>>(){}, "主检推送", tiaodingApiProperties.isIgnoreSslVerify());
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
            String url = tiaodingApiProperties.getApiHost() + ThirdConstant.API_REPORT_QUERY;
            Map<String, String> map = Maps.newHashMap();
            map.put("patientCode", patientCode);
            ThirdApiResponse<ReportDataDTO> response = httpRequestUtil.sendPostNotPrintResponseBody(url, map, new TypeReference<ThirdApiResponse<ReportDataDTO>>(){}, "查询主检结论信息", tiaodingApiProperties.isIgnoreSslVerify());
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
                executeCalendarData(null, calendarDataSyncRecord, 0);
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
        for (List<PatientCodeResponse> patientCodes : ListUtil.split(patientCodeResponses, 10)) {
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

    public void importPatientCalendarData(PatientInfoRequest patientInfoRequest, List<String> failPatientCode, List<String> failMessage) {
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
        if (CollUtil.isNotEmpty(examinationFormImportBO.getHealthQuestions())){
            saveHealthQuestions(vocapatient, examinationFormImportBO.getHealthQuestions());
        }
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

    private boolean syncTimeScope() {
        Date date = new Date();
        int hour = cn.hutool.core.date.DateUtil.hour(date, true);
        return 7 <= hour && hour <= 20;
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
            String url = tiaodingApiProperties.getApiHost() + ThirdConstant.API_DICT_REPORT_ITEM;
            ThirdApiResponse<PrintTemplateConfigDTO> response = httpRequestUtil.sendPost(url, requestParam, new TypeReference<ThirdApiResponse<PrintTemplateConfigDTO>>(){}, "查询体软打印模板配置", tiaodingApiProperties.isIgnoreSslVerify());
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
        for (List<VocaPatient> patients : ListUtil.split(vocaPatients, 10)) {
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
                if (!StrUtil.equals(reportStatusInfoVO.getDepartmentStatus(), "1")){
                    // 取消到分科
                    log.info("{}: 退回分科未完成", vocaPatient.getPatientCode());
                    vocaPatient.setFinalJudgmentTime("");
                    vocaPatient.setFinalJudgmentName("");
                    vocaPatient.setFinalInspectionDoctorNamePic("");
                    vocaPatient.setFinalExamTime("");
                    vocaPatient.setFinalExamName("");
                    vocaPatient.setFirstInspectionDoctorNamePic("");
                    vocaPatient.setIsState("4");// 分科未完成
                    vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
                    continue;
                }
                if (StrUtil.equals(vocaPatient.getIsState(), "6") &&
                        !StrUtil.equals(reportStatusInfoVO.getFirstCheckStatus(), "1")){
                    // 取消到初检
                    log.info("{}: 退回待初检", vocaPatient.getPatientCode());
                    vocaPatient.setFinalJudgmentTime("");
                    vocaPatient.setFinalJudgmentName("");
                    vocaPatient.setFinalInspectionDoctorNamePic("");
                    vocaPatient.setFinalExamTime("");
                    vocaPatient.setFinalExamName("");
                    vocaPatient.setFirstInspectionDoctorNamePic("");
                    vocaPatient.setIsState("5");// 待初检
                    vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
                    continue;
                }
                if (StrUtil.equals(vocaPatient.getIsState(), "8") &&
                        !StrUtil.equals(reportStatusInfoVO.getFinalCheckStatus(), "1")){
                    // 取消到待终审
                    log.info("{}: 退回待终审", vocaPatient.getPatientCode());
                    vocaPatient.setFinalJudgmentTime("");
                    vocaPatient.setFinalJudgmentName("");
                    vocaPatient.setFinalInspectionDoctorNamePic("");
                    vocaPatient.setIsState("6");// 待终审
                    vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
                }
            }
        }

    }
    /**
     * 报告是否正在重跑或已在重跑队列：canPushReport=1 在重跑队列，isRunning=1 正在重跑
     */
    private boolean isRerunningOrQueued(VocaPatient vocaPatient) {
        return vocaPatient != null
                && (Objects.equals(vocaPatient.getCanPushReport(), 1)
                || Objects.equals(vocaPatient.getIsRunning(), 1));
    }

    @Override
    public void updateVocaPatientStatus(int days) {
        DateTime date = DateUtil.date();
        Example example = new Example(VocaPatient.class);
        example.createCriteria()
                .andEqualTo("deleted",0)
                .andEqualTo("isCalendarData",0)
                .andIn("isState", Lists.newArrayList("5","6","7"))
                .andGreaterThanOrEqualTo("checkFinishTime", date.offset(DateField.DAY_OF_YEAR, -days).toString("yyyy-MM-dd HH:mm:ss"))
                .andLessThanOrEqualTo("checkFinishTime", DateUtil.date().toString("yyyy-MM-dd HH:mm:ss"));
        List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(example);
        log.info("size = {}", vocaPatients.size());
        if (CollUtil.isEmpty(vocaPatients)) {
            return;
        }

        for (List<VocaPatient> patients : ListUtil.split(vocaPatients, 10)){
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

                if (StrUtil.equals(reportStatusInfoVO.getFinalCheckStatus(), "1")){
                    // 同步报告终审状态
                    setFinalCheckStatus(reportStatusInfoVO, vocaPatient);
                    continue;
                }
                if (StrUtil.equals(vocaPatient.getIsState(), "5")
                        && StrUtil.equals(reportStatusInfoVO.getFirstCheckStatus(), "1")){
                    // 同步报告初审状态
                    setFirstCheckStatus(reportStatusInfoVO, vocaPatient);
                }
            }
        }
    }

    private void setFirstCheckStatus(PatientStatusDTO reportStatusInfoVO, VocaPatient vocaPatient) {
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
    }

    private void setFinalCheckStatus(PatientStatusDTO reportStatusInfoVO, VocaPatient vocaPatient) {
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
                } else {
                    updateDepart(vocaPatient.getIdPatient(), examinationFormImportBO);
                    vocaPatient.setThirdReportMd5(md5);
                    vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
                }
                // 初审医生最后写入：避免上面的整对象更新把 PreFinalExamName 写回旧值
                syncPreFinalExam(row.getPreExamName(), vocaPatient.getIdPatient(), vocaPatient.getPreFinalExamName());
            }
        }
    }


    private void updateDepart(Integer idPatient, ExaminationFormImportBO examinationFormImportBO) throws InterruptedException {

        List<ExaminationFormDepartImportBO> hospitalDepartmentList = examinationFormImportBO.getHospitalDepartmentList();
        // 对重复科室进行收费项合并
        hospitalDepartmentList = repeatDepartMerge(hospitalDepartmentList);

        CountDownLatch countDownLatch = new CountDownLatch(hospitalDepartmentList.size());
        for (ExaminationFormDepartImportBO demonstrationHospitalDepartment : hospitalDepartmentList) {
            threadPoolTaskExecutor.submit(() -> {
                try{
                    String departmentName = demonstrationHospitalDepartment.getDepartmentName();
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

        return  departMap.keySet().stream().map(departName -> {
            List<ExaminationFormDepartImportBO> demonstrationHospitalDepartments = departMap.get(departName);
            if (!CollUtil.isNotEmpty(demonstrationHospitalDepartments) && demonstrationHospitalDepartments.size() <= 1) {
                return demonstrationHospitalDepartments.get(0);
            }
            // 合并科室和收费项
            ExaminationFormDepartImportBO demonstrationHospitalDepartment = demonstrationHospitalDepartments.get(0);
            for (int i = 1; i < demonstrationHospitalDepartments.size(); i++) {
                ExaminationFormDepartImportBO demonstrationHospitalDepartmentRepeat = demonstrationHospitalDepartments.get(i);
                demonstrationHospitalDepartment.setDepartmentSummary(demonstrationHospitalDepartment.getDepartmentSummary()+"。"+demonstrationHospitalDepartmentRepeat.getDepartmentSummary());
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
}
