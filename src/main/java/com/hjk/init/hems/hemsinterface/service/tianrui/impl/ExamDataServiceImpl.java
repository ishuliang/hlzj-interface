package com.hjk.init.hems.hemsinterface.service.tianrui.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.collection.ConcurrentHashSet;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.exceptions.ExceptionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.domain.bo.ExamItemCheckUrl;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.dto.ConclusionAndSuggest;
import com.hjk.init.hems.hemsinterface.domain.dto.HealthGuidance;
import com.hjk.init.hems.hemsinterface.domain.dto.*;
import com.hjk.init.hems.hemsinterface.domain.dto.excel.PatientConclusionExcelData;
import com.hjk.init.hems.hemsinterface.domain.dto.excel.ReportExcelDeptData;
import com.hjk.init.hems.hemsinterface.domain.dto.excel.ReportExcelExamData;
import com.hjk.init.hems.hemsinterface.domain.dto.ssm.SsmProSubjectVo;
import com.hjk.init.hems.hemsinterface.domain.dto.ssm.SsmProblemUpdateRequest;
import com.hjk.init.hems.hemsinterface.domain.dto.ssm.SsmSubChoiceVo;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.domain.vo.ReportStatusInfoVO;
import com.hjk.init.hems.hemsinterface.domain.wj.VwConclusion;
import com.hjk.init.hems.hemsinterface.domain.wj.VwDepartInfo;
import com.hjk.init.hems.hemsinterface.enums.PushReportStatusEnum;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import com.hjk.init.hems.hemsinterface.mapper.wj.tianrui.ViewExamDataMapper;
import com.hjk.init.hems.hemsinterface.service.SysConfigService;
import com.hjk.init.hems.hemsinterface.service.SysInterfaceLogService;
import com.hjk.init.hems.hemsinterface.service.tianrui.ExamDataService;
import com.hjk.init.hems.hemsinterface.service.tianrui.ThirdExamData;
import com.hjk.init.hems.hemsinterface.util.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPFile;
import org.apache.commons.net.ftp.FTPReply;
import org.apache.logging.log4j.util.Strings;
import org.springframework.beans.BeanUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName ExamDataServiceImpl.java
 * @Description TODO
 * @createTime 2024年05月30日 23:25:00
 */
@Service("tianruiExamDataServiceImpl")
@Slf4j
public class ExamDataServiceImpl implements ExamDataService {

    @Resource(name = "tianruiViewExamDataMapper")
    private ViewExamDataMapper viewExamDataMapper;
    @Resource
    private VocapatientMapper vocapatientMapper;
    @Resource
    private VocaPatientExtendMapper vocaPatientExtendMapper;
    @Resource
    private DictDepartMapper dictdepartMapper;
    @Resource
    private VocaPatientDepartMapper vocapatientdepartMapper;
    @Resource
    private VocapatientconclusionMapper vocapatientconclusionMapper;
    @Resource
    private DictFeeItemMapper dictFeeItemMapper;
    @Resource
    private VocaPatientFeeItemMapper vocaPatientFeeItemMapper;
    @Resource
    private DictExamItemMapper dictExamItemMapper;
    @Resource
    private DictFeeExamMapper dictFeeExamMapper;
    @Resource
    private VocaPatientExamItemMapper vocaPatientExamItemMapper;
    @Resource
    private VocaPatientExamItemSignMapper vocaPatientExamItemSignMapper;
    @Resource
    private VocaPatientExamItemPictureMapper vocaPatientExamItemPictureMapper;
    @Resource
    private VocaPatientExamItemPictureConvertMapper vocaPatientExamItemPictureConvertMapper;
    @Resource
    private RedisUtil redisUtil;
    @Resource
    private CalendarDataSyncRecordMapper calendarDataSyncRecordMapper;
    @Resource
    private SysConfigService sysConfigService;

    @Resource(name = "departInputDataThreadPool")
    private ThreadPoolTaskExecutor departInputDataThreadPool;

    @Resource
    private DictConclusionMapper dictconclusionMapper;

    @Resource
    private ThirdDictConclusionMapper thirdDictConclusionMapper;
    @Resource
    private TrHmYwJkwjjgMapper trHmYwJkwjjgMapper;
    @Resource
    private QuestionnaireDictMapper questionnaireDictMapper;
    @Resource
    private SsmProblemDao ssmProblemDao;
    @Resource
    private SsmProSubjectDao ssmProSubjectDao;
    @Resource
    private SsmSubChoiceDao ssmSubChoiceDao;
    @Resource
    private DictUserMapper dictUserMapper;
    @Resource
    private SysCodeTypeMapper sysCodeTypeMapper;
    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private VocaPatientDepartMapper vocaPatientDepartMapper;
    @Resource(name = "singleIoTaskThreadPool")
    private ThreadPoolTaskExecutor singleIoTaskThreadPool;
    @Resource
    private SysInterfaceLogService sysInterfaceLogService;



    // 操作人信息
    Integer operateId = -2;
    String operateName = "芜湖二院";


    /**
     * redis init item
     */
    private static final String VERIFY_ITEM = "verify_report";

    /**
     * 过期时间
     */
    private static final Integer EXPIRE_TIME = 60 * 60 * 24 * 30 * 3;
    /**
     * 体检人状态：初始
     */
    public static final String DICT_VOCAPATIENT_STATE_INIT = "0";

    /**
     * 历年数据开始同步时间
     */
    private static final String SYNC_START_TIME = "20201231";

    /**
     * 历年同步数据结束时间
     */
    private static final String SYNC_END_TIME = "20200101";

    /**
     * 文件名
     */
    private static final String SYNC_CAL_DATA_FILENAME = "/app/shundelogs/syncCalendarDataRecord.json";

    /**
     * 缓存key
     */
    private static final String CAL_DATA_SYNC_REDIS_PREFIX_KEY = "hems:calendar:data:sync:";

    private final Set<String> physicalTypeName = ImmutableSet.of("单项体检", "健康证体检", "入学体检", "用工体检", "入职体检", "公务员入职");
    /**
     * 同步历年数据
     * @throws InterruptedException
     */
    public Boolean syncCalendarExamData() {

        // 创建同步记录文件，用来存储同步情况（报告总审日期、原报告数量、实际同步报告数量）
        createSyncRecordFile();
        // 读取同步记录文件，获取上次同步的最新总审日期
        String latestFinalExamTime = readLatestFinalExamTimeFromRecord();

        if (StrUtil.isBlank(latestFinalExamTime)) {
            latestFinalExamTime = SYNC_START_TIME;
        }
        if (latestFinalExamTime.compareTo(SYNC_END_TIME) < 0) {
            log.info("历年数据同步完成");
            return true;
        }

        log.info("开始同步总审时间：{}的历年报告", latestFinalExamTime);

        // 查询总审时间已同步的数量
        int actualSyncedCount = vocapatientMapper.selectCalCountByFinalExamTime(latestFinalExamTime);

        // 根据总审时间查询体检人员数量
        int count = viewExamDataMapper.selectByFinalExamTimeCount(latestFinalExamTime);


        if (count == 0 || count == actualSyncedCount) {
            log.info("日期：{}没有需要同步的体检人员数据",latestFinalExamTime);
            // 记录同步情况
            updateCalendarDataSyncRecord(latestFinalExamTime, count, actualSyncedCount);
            return false;
        } else if (count < actualSyncedCount) {
            throw new RuntimeException(latestFinalExamTime+"，已同步数据比医院同步数据多，属于异常现象");
        }

        // 准备体检人员数据
        List<DemonstrationReportObject> demonstrationReportObjects = preparePatientData(latestFinalExamTime);

        // 循环插入体检人员数据
        int syncedNum = 0;
        for (DemonstrationReportObject demonstrationReportObject : demonstrationReportObjects) {
            try {
                importHisPatientResult(demonstrationReportObject);
                syncedNum++;
            } catch (InterruptedException e) {
                e.printStackTrace();
            } finally {
//                writeFileToLocal(demonstrationReportObject);
            }
        }

        log.info("日期：{}，历年报告同步完成",latestFinalExamTime);

        // 记录同步情况
        updateCalendarDataSyncRecord(latestFinalExamTime, demonstrationReportObjects.size(), syncedNum);

        return false;
    }

    @Override
    public void syncCalendarExamDataToRedis() {

        String latestFinalExamTime = SYNC_START_TIME;
        int hour = 20;
        while (true) {
            hour = cn.hutool.core.date.DateUtil.hour(cn.hutool.core.date.DateUtil.date(), true);

            // 每天20点到6点之间同步数据
            if ( 6 <= hour && hour < 20) {
                continue;
            }

            try {

                if (latestFinalExamTime.compareTo(SYNC_END_TIME) == 0) {
                    log.info("历年数据同步完成");
                    latestFinalExamTime = SYNC_START_TIME;
                    Thread.sleep(60 * 1000);
                }

                // 根据总审时间查询体检人员数量
                int xiangYaCount = viewExamDataMapper.selectByFinalExamTimeCount(latestFinalExamTime);
                // 查询redis中该日期的数据条数
                Set<Object> actualCount = redisUtil.hmgetAllKeys(CAL_DATA_SYNC_REDIS_PREFIX_KEY + latestFinalExamTime);
                if (xiangYaCount == actualCount.size() || xiangYaCount == 0) {
                    log.info("日期：{}没有需要同步的体检人员数据",latestFinalExamTime);
                    latestFinalExamTime = DateUtil.lastDay(latestFinalExamTime, DateUtil.yyyyMMdd);
                    continue;
                }

                List<DemonstrationReportObject> demonstrationReportObjects = preparePatientData(latestFinalExamTime);
                // 根据体检编号分组
                Map<String, Object> patientCodeMap = demonstrationReportObjects.stream().collect(Collectors.toMap(DemonstrationReportObject::getPatientCode, o -> new JSONObject(o).toString()));
                redisUtil.hmset(CAL_DATA_SYNC_REDIS_PREFIX_KEY + latestFinalExamTime, patientCodeMap);

                log.info("日期：{}，历年报告同步完成",latestFinalExamTime);
                latestFinalExamTime = DateUtil.lastDay(latestFinalExamTime, DateUtil.yyyyMMdd);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public void syncDepartData() {

        // 查询天瑞所有科室
        List<VwDepartInfo> vwDepartInfos = viewExamDataMapper.selectAllTianRuiDeparts();

        // 查询主检系统所有科室
        List<DictDepart> dictDeparts = dictdepartMapper.selectAll();
        Map<String,DictDepart> dictDepartMap = dictDeparts.stream()
                .filter(dictDepart -> StrUtil.isNotBlank(dictDepart.getThirdIdDepart()))
                .collect(Collectors.toMap(DictDepart::getThirdIdDepart, dictDepart -> dictDepart));

        // 根据名称同步序号、天瑞科室id，一开始没有使用到天瑞科室id
        for (VwDepartInfo vwDepartInfo : vwDepartInfos) {
            DictDepart dictDepart = new DictDepart();
            dictDepart.setDepartName(vwDepartInfo.getDepartName());
            dictDepart.setDisplayOrder(vwDepartInfo.getReportDepartOrder());

            if (!dictDepartMap.containsKey(vwDepartInfo.getDepartId())) {
                dictDepart.setThirdIdDepart(vwDepartInfo.getDepartId());
            }
            Example example = new Example(DictDepart.class);
            example.createCriteria().andEqualTo("departName", vwDepartInfo.getDepartName());
            dictdepartMapper.updateByExampleSelective(dictDepart,example);
        }
    }

    @Override
    public void syncDictConclusionData() {
        // 根据名称同步序号、天瑞结论id，建议 、健康指导，颜色，主要一般
        List<ThirdDictConclusion> updateDictConclusions = new ArrayList<>();
        List<ThirdDictConclusion> disableDictConclusions = new ArrayList<>();
        List<ThirdDictConclusion> insertDictConclusions = new ArrayList<>();

        // 查询天瑞所有结论
        List<VwConclusion> vwConclusions = getVwConclusions();
        Set<String> vwIds = vwConclusions.stream().map(VwConclusion::getConclusionId).collect(Collectors.toSet());

        // 查询主检系统所有结论
        Map<String, List<ThirdDictConclusion>> thirdDictConclusionMap = getThirdDictConclusionMap();

        // thirdId不在vwConclusions 视为失效，进行失效状态更新
        List<String> toDisableIds = Lists.newArrayList();
        for (Map.Entry<String, List<ThirdDictConclusion>> entry : thirdDictConclusionMap.entrySet()) {
            String third = entry.getKey();
            List<ThirdDictConclusion> value = entry.getValue();
            if (value.size() > 1 ) {
                log.error("主检系统结论数据异常：{}-{},更新为失效状态",third,value.stream().map(ThirdDictConclusion::getConclusionName).collect(Collectors.toList()));
                for (ThirdDictConclusion thirdDictConclusion : value) {
                    thirdDictConclusion.setIsState("0");
                    disableDictConclusions.add(thirdDictConclusion);
                }
                toDisableIds.add(third);
            } else if (value.size() == 1) {
                ThirdDictConclusion thirdDictConclusion = value.get(0);
                if (Objects.isNull(third) || !vwIds.contains(third) || Strings.isBlank(thirdDictConclusion.getAnalysis())) {
                    log.info("第三方结论条目{}-{},更新为失效状态",third, value.get(0).getConclusionName());
                    thirdDictConclusion.setIsState("0");
                    disableDictConclusions.add(thirdDictConclusion);
                    toDisableIds.add(third);
                }
            }
        }

        // 根据vwConclusions更新ThirdDictConclusion
        vwConclusions.forEach(vwConclusion -> {
            String conclusionId = vwConclusion.getConclusionId();
            if (Strings.isBlank(conclusionId) || toDisableIds.contains(conclusionId)) {
                return;
            }
            if (thirdDictConclusionMap.containsKey(conclusionId)) {
                ThirdDictConclusion thirdDictConclusion = thirdDictConclusionMap.get(conclusionId).get(0);
                thirdDictConclusion.setConclusionName(vwConclusion.getConclusionName());
                thirdDictConclusion.setSuggest(vwConclusion.getSuggest());
                thirdDictConclusion.setAnalysis(vwConclusion.getHealthGuide());
                thirdDictConclusion.setIsState("1");
                thirdDictConclusion.setBriefCode(Py.codeOf(vwConclusion.getConclusionName()));
                updateDictConclusions.add(thirdDictConclusion);
            } else {
                ThirdDictConclusion thirdDictConclusion = new ThirdDictConclusion();
                thirdDictConclusion.setThirdId(conclusionId);
                thirdDictConclusion.setConclusionName(vwConclusion.getConclusionName());
                thirdDictConclusion.setSuggest(vwConclusion.getSuggest());
                thirdDictConclusion.setAnalysis(vwConclusion.getHealthGuide());
                thirdDictConclusion.setIsState("1");
                thirdDictConclusion.setBriefCode(Py.codeOf(vwConclusion.getConclusionName()));
                insertDictConclusions.add(thirdDictConclusion);
            }
        });

        log.info("体软结论数量：{}", vwIds.size());
        log.info("失效结论数量：{}", disableDictConclusions.size());
        log.info("更新结论数量：{}",updateDictConclusions.size());
        log.info("新增结论数量：{}",insertDictConclusions.size());

        // 批量更新
        updateDictConclusions.addAll(disableDictConclusions);
        if (CollUtil.isNotEmpty(updateDictConclusions)) {
            for (ThirdDictConclusion updateDictConclusion1 : updateDictConclusions) {
                thirdDictConclusionMapper.updateByPrimaryKeySelective(updateDictConclusion1);
            }
        }
        // 批量插入
        if (CollUtil.isNotEmpty(insertDictConclusions)) {
            for (List<ThirdDictConclusion> dictConclusions : Lists.partition(insertDictConclusions, 20)) {
                thirdDictConclusionMapper.insertList(dictConclusions);
            }
        }
        log.info("同步结论完成,更新结论数量：{}，新增结论数量：{}",updateDictConclusions.size(),insertDictConclusions.size());
    }

    @Override
    public void syncExamData(List<String> patientCodes, List<DemonstrationReportObject> realDemonstrationReportObjects) {
        if (!CollectionUtils.isEmpty(realDemonstrationReportObjects)) {
            for (int i = 0; i < realDemonstrationReportObjects.size(); i++) {
                DemonstrationReportObject demonstrationReportObject = realDemonstrationReportObjects.get(i);
                VocaPatient vocaPatient = importPatientResult(demonstrationReportObject);
                if (i % 10 == 0) {
                    log.info("同步数据进度百分比：{}，共计{}，已处理：{}", (int) i * 100.0 / realDemonstrationReportObjects.size(), realDemonstrationReportObjects.size(), i);
                }
            }
            return;
        }
        // 根据体检编号 查询 体检人数据
        List<DemonstrationReportObject> demonstrationReportObjects = viewExamDataMapper.selectPatientsByCodes(patientCodes);
        log.info("查询体检人数量(全部): {}", demonstrationReportObjects.size());
        /*demonstrationReportObjects = demonstrationReportObjects.stream().collect(Collectors.toList());
        log.info("查询体检人数量(存在医生id)：{}",demonstrationReportObjects.size());*/
        // 准备体检人数据
        demonstrationReportObjects = preparePatientData(demonstrationReportObjects);
        log.info("待同步体检人数量：{}",demonstrationReportObjects.size());

        // 导入报告数据
        for (DemonstrationReportObject demonstrationReportObject : demonstrationReportObjects) {
            // 特定类型的体检报告不需要导入
            /*if (physicalTypeName.contains(demonstrationReportObject.getPhysicalTypeName())) {
                log.info("{}：{}，体检报告不需要导入", demonstrationReportObject.getPatientCode(), demonstrationReportObject.getPhysicalTypeName());
                continue;
            }*/
//            log.info("开始同步体检人：{}",demonstrationReportObject.getPatientCode());
            VocaPatient vocaPatient = importPatientResult(demonstrationReportObject);
//            log.info("同步体检人：{}完成",demonstrationReportObject.getPatientCode());
        }

    }

    /**
     * 同步天瑞报告,供开始总检页面调用
     * @param patientCode
     */
    @Override
    public void syncGeneralReport(String patientCode) {
        // 根据体检编号 查询 体检人数据
        List<DemonstrationReportObject> demonstrationReportObjects = new ArrayList<>();
        DemonstrationReportObject reportObject = DemonstrationReportObject.builder().patientCode(patientCode).build();
        demonstrationReportObjects.add(reportObject);
        // 准备体检人数据
        demonstrationReportObjects = preparePatientData(demonstrationReportObjects);

        // 导入报告数据
        for (DemonstrationReportObject demonstrationReportObject : demonstrationReportObjects) {
            try {
                // 查询体检人员是否已存在
                Example example = new Example(VocaPatient.class);
                example.createCriteria().andEqualTo("patientThirdCode", demonstrationReportObject.getPatientCode());
                VocaPatient vocaPatient = vocapatientMapper.selectOneByExample(example);
                // 报告正在重跑或已在重跑队列（canPushReport=1 / isRunning=1），跳过同步
                if (isRerunningOrQueued(vocaPatient)) {
                    log.info("体检编号[{}]正在重跑或已在重跑队列，跳过同步", vocaPatient.getPatientCode());
                    continue;
                }
                if (vocaPatient != null) {
                    updateDepart(vocaPatient.getIdPatient(), demonstrationReportObject);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

        }
    }

    @Override
    public void checkExamDataTask(Boolean sync,Integer limit) {
        // 查询最近600份未总检的报告
        List<String> patientCodes = vocapatientMapper.selectLatestPatientCode(limit);
        log.info("校验体检人数量：{}",patientCodes.size());

        List<String> lossExamDataPatientCodes = new ArrayList<>();

        for (String code : patientCodes) {
            ThirdExamData<ExamCheckData> examCheckDataThirdExamData = patientCode -> viewExamDataMapper.selectCheckExamItemByPatientCode(patientCode);
            try {
                Boolean result = checkExamData(code, getGeneralExamCheckDataList(code), examCheckDataThirdExamData);
                if (!result) {
                    log.error("报告：{} 检查项数据缺失",code);
                    lossExamDataPatientCodes.add(code);
                    if (sync == null || !sync) {
                        continue;
                    }
                    // 同步数据
                    syncGeneralReport(code);
                }

            } catch (Exception e) {
                e.printStackTrace();
                log.error("报告：{}，比较出错",code);
            }
        }
        log.info("校验完成，缺失数据报告数量：{},明细：{}",lossExamDataPatientCodes.size(),lossExamDataPatientCodes);
    }

    @Override
    public void syncReportStatusTask(int day) {
        // 查询近15天未总检的报告
        List<VocaPatient> latestDaysVocaPatients = getLatestDaysVocaPatients(day);
        if (CollUtil.isEmpty(latestDaysVocaPatients)) {
            log.info("近三天没有未总检的报告");
            return;
        }

        // 初检
        List<VocaPatient> notFirstExamPatients = latestDaysVocaPatients.stream()
                .filter(vocaPatient -> ("5".equals(vocaPatient.getIsState())) && vocaPatient.getIsCalendarData() == 0)
                .collect(Collectors.toList());
        log.info("近三天未总检的报告数量：{}",notFirstExamPatients.size());
        for (VocaPatient vocaPatient : notFirstExamPatients) {
            try {
                // 查询报告状态
                ReportStatusInfoVO reportStatusInfoVO = viewExamDataMapper.selectReportStatus(vocaPatient.getPatientCode());
                if (reportStatusInfoVO == null) {
                    log.error("体检编号：{}，没有报告状态信息",vocaPatient.getPatientCode());
                    continue;
                }
                // 设置报告时间
                setReportTime(reportStatusInfoVO);
                // 设置报告初检信息，并置为删除状态
                if (setPatientFirstExamInfo(reportStatusInfoVO, vocaPatient)) {
                    int i = vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // 终检
        List<VocaPatient> notFinalExamPatients = latestDaysVocaPatients.stream()
                .filter(vocaPatient -> "6".equals(vocaPatient.getIsState()) &&
                        null != vocaPatient.getIsCalendarData() && vocaPatient.getIsCalendarData() == 0/* &&
                        null != vocaPatient.getDeleted() && vocaPatient.getDeleted() == 1*/
                )
                .collect(Collectors.toList());
        log.info("近三天未终检的报告数量：{}",notFinalExamPatients.size());
        for (VocaPatient vocaPatient : notFinalExamPatients) {
            try {
                // 查询报告状态
                ReportStatusInfoVO reportStatusInfoVO = viewExamDataMapper.selectReportStatus(vocaPatient.getPatientCode());
                if (reportStatusInfoVO == null) {
                    log.error("体检编号：{}，没有报告状态信息",vocaPatient.getPatientCode());
                    continue;
                }
                // 设置报告时间
                setReportTime(reportStatusInfoVO);
                // 设置报告终检信息
                if (setPatientFinalExamInfo(reportStatusInfoVO, vocaPatient)) {
                    int i = vocapatientMapper.updateByPrimaryKeySelective(vocaPatient);
                    // 同步结论信息
                    syncFinalExamConclusions(vocaPatient.getPatientCode(),vocaPatient.getIdPatient());
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 同步总检结论
     * @param patientCode
     * @param idPatient
     */
    @Transactional(rollbackFor = Exception.class)
    protected void syncFinalExamConclusions(String patientCode,Integer idPatient) {

        try {
            List<String> patientCodes = Arrays.asList(patientCode);

            // 查询结论建议数据
            List<ConclusionAndSuggest> conclusionAndSuggestList = viewExamDataMapper.selectConclusionAndSuggestByPatientCodes(patientCodes);
            // 查询健康指导
            List<HealthGuidance> healthGuidanceList = viewExamDataMapper.selectHealthGuidanceByPatientCodes(patientCodes);

            if (CollUtil.isEmpty(conclusionAndSuggestList)) {
                return;
            }

            // toMap
            Map<String,HealthGuidance> healthGuidanceMap = healthGuidanceList.stream().collect(Collectors.toMap(HealthGuidance::getDiseaseName, e -> e));

            // 删除结论
            if (null != idPatient) {
                Example example = new Example(Vocapatientconclusion.class);
                example.createCriteria().andEqualTo("idPatient",idPatient);
                int delete = vocapatientconclusionMapper.deleteByExample(example);
                log.info("idPatient:{}删除结论数量：{}",idPatient,delete);
            }

            List<Vocapatientconclusion> vocapatientconclusions = new ArrayList<>();
            for (ConclusionAndSuggest conclusionAndSuggest : conclusionAndSuggestList) {
                log.info("conclusionAndSuggest 开始:{}",conclusionAndSuggest);
                Vocapatientconclusion vocapatientconclusion = new Vocapatientconclusion();
                vocapatientconclusion.setIdPatient(idPatient);
                vocapatientconclusion.setConclusionName(conclusionAndSuggest.getConclusionName());
                vocapatientconclusion.setSuggest(conclusionAndSuggest.getSuggest());
                vocapatientconclusion.setHealthProblemType(Integer.valueOf(conclusionAndSuggest.getType() == null ? "2" : conclusionAndSuggest.getType()));
                vocapatientconclusion.setDisplayOrder(String.valueOf(conclusionAndSuggest.getConclusionOrder()));
                HealthGuidance healthGuidance = healthGuidanceMap.get(conclusionAndSuggest.getConclusionName());
                if (null != healthGuidance) {
                    vocapatientconclusion.setAnalysis(healthGuidance.getGuidance());
                }
                vocapatientconclusion.setIsMerge(0);
                vocapatientconclusion.setBasis("");
                vocapatientconclusion.setManualSplit(0);
                vocapatientconclusion.setSmartSplit(0);
                vocapatientconclusion.setTrySmartSplited(0);
                vocapatientconclusion.setCanSmartSplit(0);
                vocapatientconclusion.setRuleResultType(1);
                vocapatientconclusion.setIsState("1");
                vocapatientconclusion.setDeleted(0);
                vocapatientconclusions.add(vocapatientconclusion);
                log.info("conclusionAndSuggest 结束:{}",conclusionAndSuggest.getConclusionName());
            }
            log.info("需要插入的结论数量：{}",vocapatientconclusions.size());
            int i = vocapatientconclusionMapper.insertList(vocapatientconclusions);
            log.info("插入结论信息：{}", i);
        } catch (Exception e) {
            e.printStackTrace();
            log.error("体检编号：{}，同步结论信息出错",patientCode);
        }
    }

    /**
     * 设置初检信息
     * @param reportStatusInfoVO
     * @param vocaPatient
     * @return
     */
    protected Boolean setPatientFirstExamInfo(ReportStatusInfoVO reportStatusInfoVO, VocaPatient vocaPatient) {

        try {
            // 初检信息设置
            String firstCheckStatus = "1";
            if (firstCheckStatus.equals(reportStatusInfoVO.getFirstCheckStatus())) {
                // 更新初检信息
                if (null == reportStatusInfoVO.getFirstCheckDoctorId()) {
                    log.error("体检编号：{}，初检医生id为空",vocaPatient.getPatientCode());
                    return false;
                }
                if (StrUtil.isBlank(reportStatusInfoVO.getFirstCheckTime())) {
                    log.error("体检编号：{}，初检时间为空",vocaPatient.getPatientCode());
                    return false;
                }
                // 根据三方医生id查询人员id
                DictUser generalDoctor = getGeneralDoctor(reportStatusInfoVO.getFirstCheckDoctorId());
                if (generalDoctor == null) {
                    log.error("体检编号：{}，初检医生id：{}，在主检系统不存在",vocaPatient.getPatientCode(),reportStatusInfoVO.getFirstCheckDoctorId());
                    return false;
                }
                // 更新初检信息
                vocaPatient.setFinalExamName(generalDoctor.getUsername());
                vocaPatient.setIdFinalExam(generalDoctor.getIdUser());
                vocaPatient.setFinalExamTime(reportStatusInfoVO.getFirstCheckTime());
                vocaPatient.setIsState("6"); // 已总检
                vocaPatient.setDeleted(1); // 报告属于第三方报告，待终审不需要展示
                vocaPatient.setSource(-1); // -1 代表第三方
                vocaPatient.setNote("第三方同步，不属于主检系统做的报告");
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            log.error("体检编号：{}，更新审核信息报告状态出错",vocaPatient.getPatientCode());
        }
        return false;
    }

    /**
     * 设置终检检信息
     * @param reportStatusInfoVO
     * @param vocaPatient
     * @return
     */
    protected Boolean setPatientFinalExamInfo(ReportStatusInfoVO reportStatusInfoVO, VocaPatient vocaPatient) {

        try {
            // 终检信息设置
            String finalCheckStatus = "1";
            if (finalCheckStatus.equals(reportStatusInfoVO.getFinalCheckStatus())) {
                // 更新终检信息
                if (null == reportStatusInfoVO.getFinalCheckDoctorId()) {
                    log.error("体检编号：{}，终检医生id为空",vocaPatient.getPatientCode());
                    return false;
                }
                if (StrUtil.isBlank(reportStatusInfoVO.getFinalCheckTime())) {
                    log.error("体检编号：{}，终检时间为空",vocaPatient.getPatientCode());
                    return false;
                }
                // 根据三方医生id查询人员id
                DictUser finalDoctor = getGeneralDoctor(reportStatusInfoVO.getFinalCheckDoctorId());
                if (finalDoctor == null) {
                    log.error("体检编号：{}，终检医生id：{}，在主检系统不存在",vocaPatient.getPatientCode(),reportStatusInfoVO.getFinalCheckDoctorId());
                    return false;
                }
                // 更新终检信息
                vocaPatient.setFinalJudgmentName(finalDoctor.getUsername());
                vocaPatient.setIdFinalJudgment(finalDoctor.getIdUser());
                vocaPatient.setFinalJudgmentTime(reportStatusInfoVO.getFinalCheckTime());
                vocaPatient.setIsState("8"); // 已终审
                vocaPatient.setDeleted(0); // 报告属于第三方报告，已终审需要展示
                vocaPatient.setSource(-1); // -1 代表第三方同步过来的
                vocaPatient.setNote("第三方同步，不属于主检系统做的报告");
            }
            return true;

        } catch (Exception e) {
            e.printStackTrace();
            log.error("体检编号：{}，更新审核信息报告状态出错",vocaPatient.getPatientCode());
        }
        return false;
    }


    /**
     * 设置报告时间
     * @param reportStatusInfoVO
     * @return
     */
    protected  boolean setReportTime(ReportStatusInfoVO reportStatusInfoVO) {
        // 如果不为空 则处理日期
        if (reportStatusInfoVO == null) {
            return false;
        }

        try {
            // 初检时间 20240101 转成 2024-01-01
            if (StringUtils.isNotBlank(reportStatusInfoVO.getFirstCheckDate()) && StringUtils.isNotBlank(reportStatusInfoVO.getFirstCheckTime()) && !"00000000".equals(reportStatusInfoVO.getFirstCheckDate())) {
                DateTime dateTime = cn.hutool.core.date.DateUtil.parse(reportStatusInfoVO.getFirstCheckDate(), "yyyyMMdd");
                reportStatusInfoVO.setFirstCheckDate(cn.hutool.core.date.DateUtil.format(dateTime, "yyyy-MM-dd"));
                reportStatusInfoVO.setFirstCheckTime(reportStatusInfoVO.getFirstCheckDate() + " " + reportStatusInfoVO.getFirstCheckTime());
            }
            // 终审时间
            if (StringUtils.isNotBlank(reportStatusInfoVO.getFinalCheckDate())  && StringUtils.isNotBlank(reportStatusInfoVO.getFinalCheckTime())  && !"00000000".equals(reportStatusInfoVO.getFinalCheckDate())) {
                DateTime dateTime = cn.hutool.core.date.DateUtil.parse(reportStatusInfoVO.getFinalCheckDate(), "yyyyMMdd");
                reportStatusInfoVO.setFinalCheckDate(cn.hutool.core.date.DateUtil.format(dateTime, "yyyy-MM-dd"));
                reportStatusInfoVO.setFinalCheckTime(reportStatusInfoVO.getFinalCheckDate() + " " + reportStatusInfoVO.getFinalCheckTime());
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
        return true;
    }


    /**
     * 查询主检报告检查项数据
     * @param patientCode
     * @return
     */
    protected List<ExamCheckData> getGeneralExamCheckDataList(String patientCode) {
        if (StrUtil.isBlank(patientCode)) {
            throw new MyBusinessException(-1,"体检编号为空");
        }
        // 查询主检系统的检查项
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientCode", patientCode);
        VocaPatient vocaPatient = vocapatientMapper.selectOneByExample(example);
        if (vocaPatient == null) {
            throw new MyBusinessException(-1,"主检系统体检编号："+patientCode+"，不存在");
        }
        List<ExamCheckData> examCheckDataList = vocaPatientExamItemMapper.selectCheckDataByPatientCode(vocaPatient.getIdPatient());
        return examCheckDataList;
    }


    /**
     * 检查体检人报告数据是否一致
     * @param patientCode
     * @return
     */
    protected Boolean checkExamData(String patientCode,List<ExamCheckData> generalExamCheckDataList, ThirdExamData<ExamCheckData> thirdExamData) {

        // 三方医院检查项数据
        List<ExamCheckData> thirdExamDataList = thirdExamData.getExamData(patientCode);
        log.info("第三方医院检查项数据:{}",thirdExamDataList.size());

        if (CollUtil.isEmpty(generalExamCheckDataList)) {
           log.error("体检编号：{}，主检系统没有检查项", patientCode);
           return false;
       }
       if (CollUtil.isEmpty(thirdExamDataList)) {
           log.error("体检编号：{}，第三方医院没有检查项", patientCode);
           return false;
       }

        // 比较数量 是否一致
        if (generalExamCheckDataList.size() != thirdExamDataList.size()) {
            log.error("体检编号：{}，主检系统检查项数量：{}，第三方医院检查项数量：{}",patientCode,generalExamCheckDataList.size(),thirdExamDataList.size());
            return false;
        }
        Map<String, String> examCheckDataMap = new HashMap<>();
        for (ExamCheckData examCheckData : generalExamCheckDataList) {
            String key = examCheckData.getExamKey();
            examCheckDataMap.put(key, examCheckData.getExamItemValue());
        }

        for (ExamCheckData examCheckData : thirdExamDataList) {
            String key = examCheckData.getExamKey();
            if (!examCheckDataMap.containsKey(key)) {
                log.error("体检编号：{}，主检系统没有检查项：{}",patientCode,key);
                return false;
            }
            String value = examCheckDataMap.get(key);
            if (!StrUtil.equals(examCheckData.getExamItemValue(),value)) {
                log.error("体检编号：{}，主检系统检查项：{}，值不一致，主检系统：{}，第三方：{}",patientCode,key,value,examCheckData.getExamItemValue());
                return false;
            }
        }
        return true;
    }


    /**
     * 体检结果对象转换
     * @param demonstrationReportObject
     * @return
     */
    public PatientInfoRequest toPatientInfoRequest(DemonstrationReportObject demonstrationReportObject) {
        PatientInfoRequest patientInfoRequest = new PatientInfoRequest();
        try {
            patientInfoRequest.setPatientCode(demonstrationReportObject.getPatientCode());
            patientInfoRequest.setPatientId(demonstrationReportObject.getPatientCode());
            patientInfoRequest.setPatientName(demonstrationReportObject.getPatientName());
            patientInfoRequest.setGender(demonstrationReportObject.getPatientGender());
            patientInfoRequest.setAge(demonstrationReportObject.getAge());
            patientInfoRequest.setIdCard(demonstrationReportObject.getPatientIdCard());
            patientInfoRequest.setPhone(demonstrationReportObject.getPatientPhone());
            patientInfoRequest.setCardType("1");
            patientInfoRequest.setMarried(demonstrationReportObject.getMarriage());
            patientInfoRequest.setStatus("0");
            patientInfoRequest.setRegisterTime(demonstrationReportObject.getRegisterTime());
            patientInfoRequest.setThirdUniquePatientNumber(demonstrationReportObject.getThirdUniquePatientNumber());
            patientInfoRequest.setIsCalendarData(0);

            OrgInfoRequest orgInfoRequest = new OrgInfoRequest();
            orgInfoRequest.setOrgCode(demonstrationReportObject.getOrgId());
            orgInfoRequest.setOrgName(demonstrationReportObject.getOrgName());
            patientInfoRequest.setOrgInfo(orgInfoRequest);

            // 科室
            List<DeptInfoRequest> deptInfoRequests = new ArrayList<>();
            List<DemonstrationHospitalDepartment> hospitalDepartmentList = demonstrationReportObject.getHospitalDepartmentList();
            for (DemonstrationHospitalDepartment demonstrationHospitalDepartment : hospitalDepartmentList) {
                DeptInfoRequest deptInfoRequest = new DeptInfoRequest();
                deptInfoRequest.setDeptCode(demonstrationHospitalDepartment.getDepartmentCode());
                deptInfoRequest.setDeptId(demonstrationHospitalDepartment.getDepartmentCode());
                deptInfoRequest.setDeptName(demonstrationHospitalDepartment.getDepartmentName());
                deptInfoRequest.setDepartType(demonstrationHospitalDepartment.getDepartmentType());
                deptInfoRequest.setSummary(demonstrationHospitalDepartment.getDepartmentSummary());
                deptInfoRequest.setSummaryTime(demonstrationHospitalDepartment.getDepartmentSummaryTime());
                deptInfoRequests.add(deptInfoRequest);

                // 收费项
                List<DemonstrationFeeItem> feeItems = demonstrationHospitalDepartment.getDemonstrationFeeItemList();
                if (CollUtil.isEmpty(feeItems)) {
                    continue;
                }
                List<FeeItemInfoRequest> feeItemInfos = new ArrayList<>();
                for (DemonstrationFeeItem feeItem : feeItems) {
                    FeeItemInfoRequest feeItemInfoRequest = new FeeItemInfoRequest();
                    feeItemInfoRequest.setFeeItemId(feeItem.getFeeItemCode());
                    feeItemInfoRequest.setFeeItemCode(feeItem.getFeeItemCode());
                    feeItemInfoRequest.setFeeItemName(feeItem.getFeeItemName());
                    feeItemInfoRequest.setFeeItemId(feeItem.getFeeItemCode());
                    feeItemInfoRequest.setIsState("1");
                    feeItemInfos.add(feeItemInfoRequest);

                    // 检查项
                    List<DemonstrationExaminationItem> examItems = feeItem.getExaminationItemList();
                    if (CollUtil.isEmpty(examItems)) {
                        continue;
                    }
                    List<ExamItemInfoRequest> examItemInfoRequests = new ArrayList<>();
                    for (DemonstrationExaminationItem examItem : examItems) {
                        ExamItemInfoRequest examItemInfoRequest = new ExamItemInfoRequest();
                        examItemInfoRequest.setExamItemId(examItem.getItemCode());
                        examItemInfoRequest.setExamItemName(examItem.getItemName());
                        examItemInfoRequest.setExamItemValue(examItem.getExamItemValue());
                        examItemInfoRequest.setExamItemResult(examItem.getItemCheckResult());
                        examItemInfoRequest.setUnit(examItem.getUnit());
                        examItemInfoRequest.setExamItemView(examItem.getExamItemValue());
                        examItemInfoRequest.setRangeValue(examItem.getRangeValue());
                        examItemInfoRequest.setExamItemLisTag(examItem.getItemAbnormalFlag());
                        examItemInfoRequests.add(examItemInfoRequest);
                    }
                    feeItemInfoRequest.setExamItemInfos(examItemInfoRequests);
                }
                deptInfoRequest.setFeeItemInfos(feeItemInfos);
            }

            patientInfoRequest.setDeptInfos(deptInfoRequests);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return patientInfoRequest;
    }
    /**
     * 体检结果对象转换
     * @param patientInfoRequest
     * @return
     */
    public DemonstrationReportObject toDemonstrationReportObject(PatientInfoRequest patientInfoRequest) {
        DemonstrationReportObject demonstrationReportObject = new DemonstrationReportObject();
        try {
            demonstrationReportObject.setPatientCode(Strings.isNotBlank(patientInfoRequest.getPatientCode()) ? patientInfoRequest.getPatientCode() : patientInfoRequest.getPatientId());
            demonstrationReportObject.setPatientName(patientInfoRequest.getPatientName());
            demonstrationReportObject.setPatientGender(patientInfoRequest.getGender());
            demonstrationReportObject.setAge(patientInfoRequest.getAge());
            demonstrationReportObject.setPatientIdCard(patientInfoRequest.getIdCard());
            demonstrationReportObject.setPatientPhone(patientInfoRequest.getPhone());
            demonstrationReportObject.setMarriage(patientInfoRequest.getMarried());
            demonstrationReportObject.setStatus("0");
            demonstrationReportObject.setRegisterTime(patientInfoRequest.getRegisterTime());
            demonstrationReportObject.setThirdUniquePatientNumber(patientInfoRequest.getThirdUniquePatientNumber());

            demonstrationReportObject.setOrgName(patientInfoRequest.getOrgInfo().getOrgName());
            demonstrationReportObject.setOrgId(Objects.nonNull(patientInfoRequest.getOrgInfo().getOrgId()) ? patientInfoRequest.getOrgInfo().getOrgId() : patientInfoRequest.getOrgInfo().getOrgCode());

            // 科室
            List<DeptInfoRequest> deptInfos = patientInfoRequest.getDeptInfos();
            List<DemonstrationHospitalDepartment> hospitalDepartmentList = Lists.newArrayList();
            for (DeptInfoRequest deptInfoRequest : deptInfos) {
                DemonstrationHospitalDepartment deptInfo = new DemonstrationHospitalDepartment();
                deptInfo.setDepartmentCode(deptInfoRequest.getDeptCode());
                deptInfo.setDepartmentCode(deptInfoRequest.getDeptId());
                deptInfo.setDepartmentName(deptInfoRequest.getDeptName());
                deptInfo.setDepartmentType(deptInfoRequest.getDepartType());
                deptInfo.setDepartmentSummary(deptInfoRequest.getSummary());
                deptInfo.setDepartmentSummaryTime(deptInfoRequest.getSummaryTime());
                hospitalDepartmentList.add(deptInfo);

                // 收费项
                List<FeeItemInfoRequest> feeItemInfos = deptInfoRequest.getFeeItemInfos();
                if (CollUtil.isEmpty(feeItemInfos)) {
                    continue;
                }
                List<DemonstrationFeeItem> feeItems = new ArrayList<>();
                for (FeeItemInfoRequest feeItemInfoRequest : feeItemInfos) {
                    DemonstrationFeeItem feeItem = new DemonstrationFeeItem();
                    feeItem.setFeeItemCode(feeItemInfoRequest.getFeeItemCode());
                    feeItem.setFeeItemName(feeItemInfoRequest.getFeeItemName());
                    feeItem.setIsState("1");
                    feeItems.add(feeItem);

                    // 检查项
                    List<ExamItemInfoRequest> examItemInfoRequests = feeItemInfoRequest.getExamItemInfos();
                    if (CollUtil.isEmpty(examItemInfoRequests)) {
                        continue;
                    }
                    List<DemonstrationExaminationItem> examItems = new ArrayList<>();
                    for (ExamItemInfoRequest examItem : examItemInfoRequests) {
                        DemonstrationExaminationItem demonstrationExaminationItem = new DemonstrationExaminationItem();
                        demonstrationExaminationItem.setItemCode(examItem.getExamItemId());
                        demonstrationExaminationItem.setItemName(examItem.getExamItemName());
                        demonstrationExaminationItem.setExamItemValue(examItem.getExamItemValue());
                        demonstrationExaminationItem.setItemCheckResult(examItem.getExamItemResult());
                        demonstrationExaminationItem.setUnit(examItem.getUnit());
                        demonstrationExaminationItem.setExamItemValue(examItem.getExamItemView());
                        demonstrationExaminationItem.setRangeValue(examItem.getRangeValue());
                        demonstrationExaminationItem.setItemAbnormalFlag(examItem.getExamItemLisTag());
                        examItems.add(demonstrationExaminationItem);

                    }
                    feeItem.setExaminationItemList(examItems);
                }
                deptInfo.setDemonstrationFeeItemList(feeItems);
            }

            demonstrationReportObject.setHospitalDepartmentList(hospitalDepartmentList);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return demonstrationReportObject;
    }

    @Override
    public void syncNotImportPatients(Integer days,Integer limit) {

        // 查询近days天内，没有导入的报告
        DateTime today = new DateTime();

        DateTime beforeDateTime = cn.hutool.core.date.DateUtil.offset(today, DateField.DAY_OF_YEAR, days-1);
        String beforeDate = cn.hutool.core.date.DateUtil.format(beforeDateTime, "yyyyMMdd");

        DateTime afterDateTime = cn.hutool.core.date.DateUtil.offset(today, DateField.DAY_OF_YEAR, 1);
        String afterDate = cn.hutool.core.date.DateUtil.format(afterDateTime, "yyyyMMdd");

        List<String> patientCodes = viewExamDataMapper.selectNotImportPatientCodes(beforeDate,afterDate);
        if (CollUtil.isEmpty(patientCodes)) {
            return;
        }
        if (limit != null && limit > 0) {
            patientCodes = patientCodes.subList(0, limit);
        }

        // 同步检查数据
        List<List<String>> list = ListUtil.split(patientCodes, 500);
        for (int i = 0; i < list.size(); i++) {
            List<String> patientCodeList = list.get(i);
            List<String> realPatientCodes = Lists.newArrayList();
            List<DemonstrationReportObject> realDemonstrationReportObjects = Lists.newArrayList();
            int neverImportCount = 0;
            // 根据体检编号 查询 体检人数据
            List<DemonstrationReportObject> demonstrationReportObjects = viewExamDataMapper.selectPatientsByCodes(patientCodeList);
            demonstrationReportObjects = preparePatientData(demonstrationReportObjects);
            for (DemonstrationReportObject demonstrationReportObject : demonstrationReportObjects) {
                // 特定类型的体检报告不需要导入
                /*if (physicalTypeName.contains(demonstrationReportObject.getPhysicalTypeName())) {
                    log.info("{}：{}，体检报告不需要导入", demonstrationReportObject.getPatientCode(), demonstrationReportObject.getPhysicalTypeName());
                    continue;
                }*/
                realPatientCodes.add(demonstrationReportObject.getPatientCode());
                realDemonstrationReportObjects.add(demonstrationReportObject);
            }
            // 查询体检人员是否已存在
            Example example = new Example(VocaPatient.class);
            example.createCriteria().andIn("patientThirdCode", realPatientCodes);
            List<String> vocaPatientCodes = vocapatientMapper.selectByExample(example).stream().map(VocaPatient::getPatientThirdCode).collect(Collectors.toList());
            List<String> temList = Lists.newArrayList(realPatientCodes);
            temList.removeAll(vocaPatientCodes);
            log.info("同步批次：{}，体软未总检报告数量：{}，第一次同步的报告数量：{}:{}",
                    i + 1, realPatientCodes.size(), temList.size(), temList);
            syncExamData(realPatientCodes, realDemonstrationReportObjects);
        }
        log.info("耗时: {}s", (System.currentTimeMillis() - today.getTime()) / 1000);

    }

    @Override
    public void ftpFileSync(String path) {
        ftpFilesSync(Lists.newArrayList(path));
    }

    @Override
    public void ftpFilesSync(String patientCode) {

        List<VocaPatientExamItemPicture> vocaPatientExamItemPictureList = vocaPatientExamItemPictureMapper.selectByPatientCode(patientCode);

        if (CollUtil.isEmpty(vocaPatientExamItemPictureList)) {
            log.warn("体检编号：{}，没有图片",patientCode);
            return;
        }
        String ecgFtpDept = sysConfigService.getConfigValue("EcgFtpDept");
        Set<Integer> ecgDeptIds = StrUtil.split(ecgFtpDept, ",").stream().map(Integer::valueOf).collect(Collectors.toSet());
        List<String> ecgPicPaths = vocaPatientExamItemPictureList.stream()
                .filter(vocaPatientExamItemPicture -> StrUtil.isNotBlank(vocaPatientExamItemPicture.getPictureUrl()))
                .filter(t->ecgDeptIds.contains(t.getIdDepart()))
                .map(VocaPatientExamItemPicture::getPictureUrl).collect(Collectors.toList());
        List<String> picPaths = vocaPatientExamItemPictureList.stream()
                .map(VocaPatientExamItemPicture::getPictureUrl)
                .filter(StrUtil::isNotBlank).collect(Collectors.toList());
        log.info("体检编号：{}，图片数量：{}",patientCode, picPaths.size());
        ftpFilesSync(picPaths);
        // ftpFilesSyncEcg(ecgPicPaths);
    }

    @Override
    public void syncImage() {
        // 获取近3天的报告数据
        List<VocaPatient> latestDaysVocaPatients = getLatestDaysVocaPatients(3);
        for (VocaPatient vocaPatient : latestDaysVocaPatients) {
            ftpFilesSync(vocaPatient.getPatientCode());
        }
    }

    @Override
    public void syncAssignDoctorInfoTask() {
        try {
            // 获取近30天的报告数据
            // List<VocaPatient> vocaPatients = getLatestDaysVocaPatients(30);

/*            if (CollUtil.isEmpty(vocaPatients)) {
                return;
            }*/

            Example example = new Example(VocaPatient.class);
            example.createCriteria().andEqualTo("isCalendarData", 0)
                    .andEqualTo("isState", "5");
            example.and().andIsNull("finalExamTime").orEqualTo("finalExamTime","");
            List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(example);

            // vocaPatients = vocaPatients.stream().filter(t->StrUtil.isBlank(t.getFinalExamTime())).collect(Collectors.toList());
            // 状态 筛选出属于 isState=5 总检时间为空 不是历年数据
            List<String> patientCodes = vocaPatients.stream()
                    // .filter(e -> "5".equals(e.getIsState()) && null == e.getFinalExamTime() && Integer.valueOf(0).equals(e.getIsCalendarData()))
                    .map(VocaPatient::getPatientCode).collect(Collectors.toList());
            Map<String, VocaPatient> mapVocaPatient = vocaPatients.stream().collect(Collectors.toMap(VocaPatient::getPatientCode, Function.identity(), (v1,v2)->v2));

            List<DemonstrationReportObject> demonstrationReportObjects = new ArrayList<>();
            for (List<String> subPatientCodes : Lists.partition(patientCodes, 200)) {
                List<DemonstrationReportObject> subDemonstrationReportObjects = viewExamDataMapper.selectPatientsByCodes(subPatientCodes);
                demonstrationReportObjects.addAll(subDemonstrationReportObjects);
            }

            log.info("需要分配的人员数量有：{}",demonstrationReportObjects.size());
            for (DemonstrationReportObject demonstrationReportObject : demonstrationReportObjects) {

                DictUser generalDoctor = getGeneralDoctor(demonstrationReportObject.getReportAssignmentDoctorId());
                if (generalDoctor == null) {
                    continue;
                }
                VocaPatient vocaPatient1 = mapVocaPatient.get(demonstrationReportObject.getPatientCode());
                if (Objects.isNull(vocaPatient1)) {
                    continue;
                }
                Integer doctorId = vocaPatient1.getIdFinalExam();
                if (Objects.isNull(doctorId) || !doctorId.equals(generalDoctor.getIdUser())) {
                    // String now = DateUtil8.getNowTime_EN();
                    String now = "";
                    int update = vocapatientMapper.updateAssignInfoByPatientCode(demonstrationReportObject.getPatientCode(),generalDoctor.getIdUser(),generalDoctor.getUsername(),now);
                    log.info("patientCode:{},更新分配信息成功，update:{}",demonstrationReportObject.getPatientCode(),update);
                    // 更新报告优先级
                    //VocaPatient vocaPatient = mapVocaPatient.getOrDefault(demonstrationReportObject.getPatientCode(), null);
                    //updatePriority(vocaPatient, generalDoctor.getUsername());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    private void updatePriority(VocaPatient vocaPatient, String doctorName) {
        if (Objects.isNull(vocaPatient)) {
            return;
        }
        if (Objects.equals(1, vocaPatient.getCanPushReport())
                && Lists.newArrayList("任中豪", "黄莉茹", "马丽敏", "刘慧", "郑植元", "马亚萍"
                ,"李进营", "郭真真", "许琨", "王琦", "雷淼", "袁莉莉", "代佳", "李旭").contains(doctorName)) {
            if (Objects.nonNull(vocaPatient.getGeneratePriority()) && vocaPatient.getGeneratePriority() <= -1) {
                return;
            }
            // 更新报告优先级
            int i = vocapatientMapper.updateGeneratePriorityByPatientCode(vocaPatient.getPatientCode(), -1);
            log.info("patientCode:{},更新报告优先级成功，update:{}",vocaPatient.getPatientCode(),i);
        }
    }

    /**
     * 获取近n天体检人
     * @param latestDays
     * @return
     */
    private List<VocaPatient> getLatestDaysVocaPatients(Integer latestDays) {
        // 查询近n天体检人编号
        //查询近n天的开始时间和结束时间
        DateTime beforeDateTime = cn.hutool.core.date.DateUtil.offset(new Date(), DateField.DAY_OF_YEAR, -latestDays-1);
        String beforeDate = cn.hutool.core.date.DateUtil.format(beforeDateTime, "yyyyMMdd");

        DateTime toDay = new DateTime();
        String toDayDate = cn.hutool.core.date.DateUtil.format(toDay, "yyyyMMdd");

        List<VocaPatient> vocaPatients = vocapatientMapper.selectByDays(beforeDate,toDayDate);
        log.info("开始：{}结束：{}，数量：{}",beforeDate,toDayDate,vocaPatients.size());
        return vocaPatients;
    }


    @Override
    public void syncDictQuestionnaire() {

        // 查询没有题目的题目
        List<DictQuestionnaireDTO> dictQuestionnaireDTOS = trHmYwJkwjjgMapper.selectNotHasWjData(null);

        // 查询题目下的选项
        for (DictQuestionnaireDTO allDictQuestionnaireDTO : dictQuestionnaireDTOS) {
            List<String> options = trHmYwJkwjjgMapper.selectQuestionnaireOptions(allDictQuestionnaireDTO.getQuestionName());
            if (CollUtil.isNotEmpty(options)) {
                allDictQuestionnaireDTO.setOptions(options);
            }
            log.info("题目：{},类别：{}",allDictQuestionnaireDTO.getQuestionName(),allDictQuestionnaireDTO.getCategory());
            log.info("选项：{}",allDictQuestionnaireDTO.getOptions());
        }

        log.info("题目数量：{}",dictQuestionnaireDTOS.size());

        List<SsmProblemUpdateRequest> ssmProblemUpdateRequests = transSsmProblemUpdateRequest(dictQuestionnaireDTOS);
        log.info("ssmProblemUpdateRequests 问卷题目数量：{}",ssmProblemUpdateRequests.size());
        ssmProblemUpdateRequests.forEach(item -> {
            try {
                insertOrUpdate(item);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });
    }

    /**
     * 转换问卷题目
     * @param dictQuestionnaireDTOS
     * @return
     */
    private List<SsmProblemUpdateRequest> transSsmProblemUpdateRequest(List<DictQuestionnaireDTO> dictQuestionnaireDTOS) {
        if (CollUtil.isEmpty(dictQuestionnaireDTOS)) {
            return Arrays.asList();
        }
        // 对类别分组
        Map<String, List<DictQuestionnaireDTO>> categoryMap = dictQuestionnaireDTOS.stream().collect(Collectors.groupingBy(DictQuestionnaireDTO::getCategory));

        List<SsmProblemUpdateRequest> ssmProblemUpdateRequests = new ArrayList<>();
        categoryMap.forEach((category,questions) -> {
            SsmProblemUpdateRequest ssmProblemUpdateRequest = new SsmProblemUpdateRequest();
            ssmProblemUpdateRequest.setFirstTitle(category);
            ssmProblemUpdateRequest.setIsState(1);
            ssmProblemUpdateRequest.setDescription("0");

            List<SsmProSubjectVo> ssmProSubjectVos = new ArrayList<>();
            for (DictQuestionnaireDTO question : questions) {
                SsmProSubjectVo ssmProSubjectVo = new SsmProSubjectVo();
                ssmProSubjectVo.setSubName(question.getQuestionName());
                ssmProSubjectVo.setIsNecessary(0);
                ssmProSubjectVo.setChoicesList(Arrays.asList());
                ssmProSubjectVo.setAnsType(0);
                ssmProSubjectVos.add(ssmProSubjectVo);
            }
            ssmProblemUpdateRequest.setSsmProSubjectVos(ssmProSubjectVos);
            ssmProblemUpdateRequests.add(ssmProblemUpdateRequest);

        });
        return ssmProblemUpdateRequests;
    }

    /**
     * 插入问卷题目
     * @param ssmProblemUpdateRequest
     */
    public void insertOrUpdate(SsmProblemUpdateRequest ssmProblemUpdateRequest){
        SsmProblem ssmProblem = new SsmProblem();
        BeanUtils.copyProperties(ssmProblemUpdateRequest,ssmProblem);
        ssmProblem.setOperateName("人工");
        ssmProblem.setOperateTime(DateUtil.dateToString4(new Date()));
        ssmProblem.setIdOperate(1);

        Example example = new Example(SsmProblem.class);
        example.createCriteria().andEqualTo("firstTitle",ssmProblemUpdateRequest.getFirstTitle());
        ssmProblem = ssmProblemDao.selectOneByExample(example);
        if (null == ssmProblem) {
            ssmProblemDao.insertSelective(ssmProblem);
            ssmProblem = ssmProblemDao.select(ssmProblem).get(0);
        }

        //循环题目list，获取嵌套的选项list并保存
        if(ssmProblemUpdateRequest.getSsmProSubjectVos()!=null&&ssmProblemUpdateRequest.getSsmProSubjectVos().size()>0) {
            int i = 0;
            for (SsmProSubjectVo ssmProSubjectVo : ssmProblemUpdateRequest.getSsmProSubjectVos()) {
                i++;
                List<SsmSubChoiceVo> ssmSubChoiceList = ssmProSubjectVo.getChoicesList();
                SsmProSubject ssmProSubject = new SsmProSubject();
                BeanUtils.copyProperties(ssmProSubjectVo, ssmProSubject);
                ssmProSubject.setOperateName("人工");
                ssmProSubject.setOperateTime(DateUtil.dateToString4(new Date()));
                ssmProSubject.setIdOperate(1);
                ssmProSubject.setIdPro(ssmProblem.getIdPro());
                ssmProSubject.setDisplayOrder(i);
                Example example1 = new Example(SsmProSubject.class);
                example1.createCriteria().andEqualTo("subName",ssmProSubjectVo.getSubName());
                List<SsmProSubject> ssmProSubjects = ssmProSubjectDao.selectByExample(example1);
                if (CollUtil.isNotEmpty(ssmProSubjects)) {
                    continue;
                }
//                ssmProSubjectDao.updateByPrimaryKey(ssmProSubject);
                ssmProSubjectDao.insertSelective(ssmProSubject);
                ssmProSubject = ssmProSubjectDao.select(ssmProSubject).get(0);
                int j = 0;
                if(ssmSubChoiceList!=null&&ssmSubChoiceList.size()>0) {
                    for (SsmSubChoiceVo ssmSubChoiceVo : ssmSubChoiceList) {
                        j++;
                        SsmSubChoice ssmSubChoice = new SsmSubChoice();
                        BeanUtils.copyProperties(ssmSubChoiceVo, ssmSubChoice);
                        ssmSubChoice.setIdSub(ssmProSubject.getIdSub());
                        ssmSubChoice.setOperateName(ThreadLocalUtil.getOperate().getOperateName());
                        ssmSubChoice.setOperateTime(DateUtil.dateToString4(new Date()));
                        ssmSubChoice.setIdOperate(ThreadLocalUtil.getOperate().getIdOperate());
                        ssmSubChoice.setDisplayOrder(String.valueOf(j));
//                        ssmSubChoiceDao.updateByPrimaryKey(ssmSubChoice);
                        ssmSubChoiceDao.insertSelective(ssmSubChoice);

                    }
                    //anstype 0：文本 1：单选 2：多选
                }else if (ssmProSubject.getAnsType()!=0&&(ssmSubChoiceList==null||ssmSubChoiceList.size()<1)){
                    throw new MyBusinessException(-1, "选择题必须有至少一个选项！");
                }
            }
        }
    }

    /**
     * 补充缺失choice的字典数据
     */
    @Override
    public void fillChoiceMissSub() {

        try {
            // 找出所有 VocapatientSSMdetail 存在 choice_name为空的sub_id
            List<Integer> subIds = trHmYwJkwjjgMapper.selectSubIdsChoiceIsNull();
            if (CollUtil.isEmpty(subIds)) {
                return;
            }

            List<SsmProSubject> ssmProSubjects = ssmProSubjectDao.selectAll();
            if (CollUtil.isEmpty(ssmProSubjects)) {
                return;
            }
            Map<Integer,SsmProSubject> ssmProSubjectMap = ssmProSubjects.stream().collect(Collectors.toMap(SsmProSubject::getIdSub, ssmProSubject -> ssmProSubject));

            for (Integer subId : subIds) {

                SsmProSubject ssmProSubject = ssmProSubjectMap.get(subId);
                if (ssmProSubject == null || ssmProSubject.getAnsType() == null || 0 == ssmProSubject.getAnsType()) {
                    // 如果为文本，不需要补充选项，跳过
                    log.warn("subId：{}，为空/文本题，不需要补充选项",subId);
                    continue;
                }
                // 查询SSM_Sub_Choice表中的选项
                List<String> dictChoiceNameList = ssmSubChoiceDao.selectChoiceNameBySubId(subId);
                // 查询问卷原始表HM_YW_JKWJJG的choice数据
                List<String> hmChoiceNameList = trHmYwJkwjjgMapper.selectChoiceBySubId(subId);
                // 如果根据subId查询不到，那么 修饰subName再尝试查询
                String subName = ssmProSubject.getSubName();
                if (StrUtil.isNotBlank(subName)) {
                    // 移除subName最后一个.之前的字符
                    String subNameTrim = subName.substring(subName.lastIndexOf(".")+1);
                    log.info("subNameTrim:{}",subNameTrim);
                    if (StrUtil.isBlank(subNameTrim)) {
                        continue;
                    }
                    hmChoiceNameList.addAll(trHmYwJkwjjgMapper.selectChoiceBySubName(subNameTrim));
                }

                // dictChoiceNameList 和 hmChoiceNameList 对比 将dictChoiceNameList缺失的插入SSM_Sub_Choice表中
                List<String> missChoiceList = new ArrayList<>();
                for (String hmChoiceName : hmChoiceNameList) {
                    if (StrUtil.isNotBlank(hmChoiceName) && !dictChoiceNameList.contains(hmChoiceName) && !dictChoiceNameList.contains(hmChoiceName.trim())) {
                        missChoiceList.add(hmChoiceName);
                    }
                }

                if (CollUtil.isEmpty(missChoiceList)) {
                    continue;
                }
                log.info("subId：{}，缺失选项：{}",subId,missChoiceList);

                Integer maxOrder =  ssmSubChoiceDao.selectMaxOrderBySubId(subId)+1;
                for (String choiceName : missChoiceList) {

                    // 判重
                    Example example = new Example(SsmSubChoice.class);
                    example.createCriteria().andEqualTo("choiceName",choiceName);
                    int count = ssmSubChoiceDao.selectCountByExample(example);
                    if (count > 0) {
                        continue;
                    }

                    SsmSubChoice ssmSubChoice = new SsmSubChoice();
                    ssmSubChoice.setIdSub(ssmProSubject.getIdSub());
                    ssmSubChoice.setChoiceName(choiceName);
                    ssmSubChoice.setOperateName("系统");
                    ssmSubChoice.setOperateTime(DateUtil.dateToString4(new Date()));
                    ssmSubChoice.setIdOperate(1);
                    ssmSubChoice.setDisplayOrder(String.valueOf(maxOrder));
                    ssmSubChoice.setIsDefault(0);
                    ssmSubChoice.setIsSupplement(0);
                    int i = ssmSubChoiceDao.insertSelective(ssmSubChoice);
//                    log.info("插入选项：{}，结果：{}",choiceName,i);

                    maxOrder++;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            log.error("补充缺失选项出错：{}",e.getMessage());
        }
    }

    protected void ftpFilesSync(List<String> remoteDirs) {
        String server = "192.168.1.186";
        int port = 23;
        String username = "image";
        String password = "image";
        String localDir = "/helian/staticfiles";

        FTPClient ftpClient = new FTPClient();
        try {
            // 登录ftp
            if (!loginFtp(server, port, username, password, ftpClient)) return;
            for (String remoteDir : remoteDirs) {


                syncFiles(remoteDir, localDir, ftpClient);
            }

            ftpClient.logout();
        } catch (IOException ex) {
            ex.printStackTrace();
        } finally {
            try {
                if (ftpClient.isConnected()) {
                    ftpClient.disconnect();
                }
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    protected void ftpFilesSyncEcg(List<String> remoteDirs) {
        String server = "192.168.1.169";
        int port = 21;
        String username = "tj";
        String password = "tj";
        String localDir = "/helian/staticfiles";

        FTPClient ftpClient = new FTPClient();
        try {
            // 登录ftp
            if (!loginFtp(server, port, username, password, ftpClient)) return;
            for (String remoteDir : remoteDirs) {


                syncFiles(remoteDir, localDir, ftpClient);
            }

            ftpClient.logout();
        } catch (IOException ex) {
            ex.printStackTrace();
        } finally {
            try {
                if (ftpClient.isConnected()) {
                    ftpClient.disconnect();
                }
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    private static boolean loginFtp(String server, int port, String username, String password, FTPClient ftpClient) throws IOException {
        ftpClient.connect(server, port);
        ftpClient.login(username, password);
        ftpClient.enterLocalPassiveMode(); // 使用被动模式
        ftpClient.setFileType(FTP.BINARY_FILE_TYPE); // 设置传输模式为二进制
        //判断ftp是否连接成功
        int replyCode = ftpClient.getReplyCode();

        if (!FTPReply.isPositiveCompletion(replyCode)) {
            log.info("连接ftp服务器失败");
            return false;
        }

        boolean connected = ftpClient.isConnected();
        log.info("============================ftp.connected : " + connected);
        return connected;
    }

    private static void syncFiles(String remoteDir, String localDir, FTPClient ftpClient) throws IOException {

        String localFilePath = localDir + "/" + remoteDir;
        remoteDir = "/" + remoteDir;
        // 检查本地文件是否存在大小不为0
        try {
            File localFile = new File(localFilePath);
            if (!Files.exists(Paths.get(localFilePath))) {
                log.info("本地目录：{}下载文件：{}",localFilePath,remoteDir);
                FileUtil.touch(localFile);
                FileUtil.writeFromStream(ftpClient.retrieveFileStream(remoteDir), localFile);
                ftpClient.completePendingCommand();
            }else if (localFile.length() <= 0){
                log.info("本地目录：{}下载文件：{}",localFilePath,remoteDir);
                FileUtil.del(localFile);
                FileUtil.touch(localFilePath);
                FileUtil.writeFromStream(ftpClient.retrieveFileStream(remoteDir), localFile);
                ftpClient.completePendingCommand();
            }
        } catch (Exception e) {
            log.error("下载文件失败：{}", e.getMessage());
        }

    }


    private VwConclusion replaceSuggest(VwConclusion vwConclusion) {
        String containStr = "健康管理门诊";
        String newSuggest = vwConclusion.getSuggest().replace(containStr, "健康管理科门诊");
        vwConclusion.setSuggest(newSuggest);
        return vwConclusion;
    }

    /**
     * 查询主检系统所有可用结论
     */
    protected Map<String, List<ThirdDictConclusion>> getThirdDictConclusionMap() {
        Example example1 = new Example(ThirdDictConclusion.class);
        example1.createCriteria().andEqualTo("isState", 1);

        List<ThirdDictConclusion> thirdDictConclusions = thirdDictConclusionMapper.selectByExample(example1);
        Map<String, List<ThirdDictConclusion>> dictConclusionMap = thirdDictConclusions.stream()
                .collect(Collectors.groupingBy(ThirdDictConclusion::getThirdId));

        return dictConclusionMap;
    }

    /**
     * 获取天瑞字典结论
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    protected List<VwConclusion> getVwConclusions() {
        return viewExamDataMapper.selectAllTianRuiConclusions();
    }

    /**
     * 新增结论到结论集合
     * @param vwConclusion
     * @param insertDictConclusions
     */
    private void insertDictConclusion(VwConclusion vwConclusion, List<DictConclusion> insertDictConclusions) {
        DictConclusion dictConclusion = new DictConclusion();
        dictConclusion.setConclusionName(vwConclusion.getConclusionName());
        vwConclusion.setSuggest(removeBraces(vwConclusion.getSuggest()));
        dictConclusion.setSuggest(vwConclusion.getSuggest());
        dictConclusion.setSuggestPinyin(Py.codeOf(dictConclusion.getSuggest()));
        dictConclusion.setAnalysis(vwConclusion.getHealthGuide());
        dictConclusion.setThirdIdConclusion(vwConclusion.getConclusionId());
        dictConclusion.setHealthProblemType(vwConclusion.getHealthProblemType());
        dictConclusion.setIsMergelevel(0d);
        dictConclusion.setIdOperate(operateId);
        dictConclusion.setOperatename(operateName);
        dictConclusion.setOperatetime(DateUtil8.getNowTime_EN());
        dictConclusion.setIsMaster(1);
        dictConclusion.setBriefcode(Py.codeOf(vwConclusion.getConclusionName()));
        dictConclusion.setNote("同步新增数据");
        dictConclusion.setIsState("1");
        // 设置较低优先级
        dictConclusion.setMatchPriority(5);

        insertDictConclusions.add(dictConclusion);
    }

    private void insertDictNoNameConclusion(String suggest, List<DictConclusion> insertDictConclusions) {
        DictConclusion dictConclusion = new DictConclusion();
        dictConclusion.setConclusionName("无结论");
        dictConclusion.setSuggest(removeBraces(suggest));
        dictConclusion.setSuggestPinyin(Py.codeOf(suggest));
        dictConclusion.setAnalysis("");
        dictConclusion.setHealthProblemType(2);
        dictConclusion.setIsMergelevel(0d);
        dictConclusion.setIdOperate(operateId);
        dictConclusion.setOperatename(operateName);
        dictConclusion.setOperatetime(DateUtil8.getNowTime_EN());
        dictConclusion.setIsMaster(1);
        dictConclusion.setBriefcode(Py.codeOf("无结论"));
        dictConclusion.setNote("同步新增无结论数据");
        dictConclusion.setIsState("0");
        insertDictConclusions.add(dictConclusion);
    }

    private String removeBraces(String str) {
        if (StrUtil.isBlank(str)) {
            return str;
        }
        if (StrUtil.isNotBlank(str) &&
                (str.contains("[") || str.contains("]"))) {
            String newStr = str.replace("]", "").replace("[", "");
            return newStr;
        }
        return str;
    }

    /**
     * 更新结论
     * @param vwConclusion
     * @param oldDictConclusions
     */
    private void updateDictConclusion(VwConclusion vwConclusion,List<DictConclusion> oldDictConclusions) {

        for (DictConclusion oldDictConclusion : oldDictConclusions) {
            // 更新天瑞结论id
            oldDictConclusion.setThirdIdConclusion(vwConclusion.getConclusionId());
            oldDictConclusion.setAnalysis(vwConclusion.getHealthGuide());
            oldDictConclusion.setNote("同步更新数据");
        }
    }


    private void writeFileToLocal(DemonstrationReportObject patientInfoRequest) {
        try {
            String filePath = "report";

            // 获取resource目录下的文件
            // 检查是否有report文件夹，没有则创建
            log.info("文件路径：{}", filePath);
            File file = new File(filePath);
            if (!file.exists()) {
                file.mkdir();
            }

            // 对象转json 写入文件
            String json = JSONUtil.toJsonStr(patientInfoRequest);
            File file1 = new File(file.getPath() + "/" + patientInfoRequest.getPatientCode() + ".json");

            file1.createNewFile();
            FileUtil.writeString(json, file1, "UTF-8");
        } catch (Exception e) {
            log.error("写入文件失败：{}", e.getMessage());
        }

    }

    /**
     * 记录同步情况
     * @param finalExamTime 总审日期
     * @param originalReportNum 原报告数量
     * @param syncedNum 实际同步报告数量
     */
    private void updateCalendarDataSyncRecord(String finalExamTime, int originalReportNum, int syncedNum) {
        // 记录同步情况
        CalendarDataSyncRecordDTO calendarDataSyncRecordDTO = new CalendarDataSyncRecordDTO();
        calendarDataSyncRecordDTO.setFinalExamDate(finalExamTime);
        calendarDataSyncRecordDTO.setOriginalReportNum(originalReportNum);
        calendarDataSyncRecordDTO.setSyncedReportNum(syncedNum);

        String syncCalData = FileUtil.readUtf8String(SYNC_CAL_DATA_FILENAME);
        if (StrUtil.isBlank(syncCalData)) {
            syncCalData = "[]";
        }
        JSONArray syncCalDataArray = new JSONArray(syncCalData);
        syncCalDataArray.add(0,calendarDataSyncRecordDTO);
        FileUtil.writeUtf8String(syncCalDataArray.toString(), SYNC_CAL_DATA_FILENAME);
    }

    /**
     * 读取同步记录文件,获取上次同步的最新总审日期
     */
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


    /**
     * 创建同步记录文件
     */
    private void createSyncRecordFile() {
        // 创建同步记录文件，用来存储同步情况（报告总审日期、原报告数量、实际同步报告数量）

        // 如果存在则删除文件
        if (FileUtil.exist(SYNC_CAL_DATA_FILENAME)) {
            FileUtil.del(SYNC_CAL_DATA_FILENAME);
        }

        if (!FileUtil.exist(SYNC_CAL_DATA_FILENAME)) {
            FileUtil.touch(SYNC_CAL_DATA_FILENAME);
        }
    }

    /**
     * 准备体检人员数据
     * @param latestFinalExamTime 上次同步的最新登记时间
     */
    public List<DemonstrationReportObject> preparePatientData(String latestFinalExamTime) {

        // 查询体检人员数据
        int limit = 10;
        List<DemonstrationReportObject> demonstrationReportObjects = viewExamDataMapper.selectByFinalExamTime(latestFinalExamTime, null);
        if (null == demonstrationReportObjects || demonstrationReportObjects.isEmpty()) {
            return demonstrationReportObjects;
        }

        // 准备体检人员体检数据
        return preparePatientData(demonstrationReportObjects);
    }

    /**
     * 准备体检人员体检数据
     * @param demonstrationReportObjects
     * @return
     */
    private List<DemonstrationReportObject> preparePatientData(List<DemonstrationReportObject> demonstrationReportObjects) {
        // 获取天瑞体检编号
        List<String> tianRuiPatientCodes = demonstrationReportObjects.stream().map(DemonstrationReportObject::getPatientCode).collect(Collectors.toList());
        if (CollUtil.isEmpty(tianRuiPatientCodes)){
            return Lists.newArrayList();
        }
        // 根据天瑞体检号查询科室数据
        List<DemonstrationHospitalDepartment> hospitalDepartmentList = viewExamDataMapper.selectDepartListByPatientCodes(tianRuiPatientCodes);
        if (null == hospitalDepartmentList || hospitalDepartmentList.isEmpty()) {
            return demonstrationReportObjects;
        }

        // 查询影像图片数据
        List<DemonstrationDepartPic> demonstrationDepartPics =  viewExamDataMapper.selectDepartPics(tianRuiPatientCodes);

        // 查询收费项数据
        List<DemonstrationFeeItem> demonstrationFeeItemList = viewExamDataMapper.selectFeeItemByPatientCodes(tianRuiPatientCodes);
        if (null == demonstrationFeeItemList || demonstrationFeeItemList.isEmpty()) {
            return demonstrationReportObjects;
        }

        // 查询检查项数据
        List<DemonstrationExaminationItem> demonstrationExaminationItems = viewExamDataMapper.selectExamItemByPatientCodes(tianRuiPatientCodes);
        if (null == demonstrationExaminationItems || demonstrationExaminationItems.isEmpty()) {
            return demonstrationReportObjects;
        }

        // 查询结论建议数据
        List<ConclusionAndSuggest> conclusionAndSuggestList = viewExamDataMapper.selectConclusionAndSuggestByPatientCodes(tianRuiPatientCodes);
        // 查询健康指导
        List<HealthGuidance> healthGuidanceList = viewExamDataMapper.selectHealthGuidanceByPatientCodes(tianRuiPatientCodes);

        // 查询人员类型字典信息
        List<ThirdUserType> thirdUserTypes = viewExamDataMapper.selectDictUserType();
//        log.info("人员类型字典信息:{}",thirdUserTypes);
        //TODO 同步到配置中

        // 组装数据
        return buildReportObject(demonstrationReportObjects, hospitalDepartmentList, demonstrationFeeItemList, demonstrationExaminationItems, conclusionAndSuggestList, healthGuidanceList, demonstrationDepartPics,thirdUserTypes);
    }


    /**
     * 组装体检数据
     * @param demonstrationReportObjects 体检人员数据
     * @param hospitalDepartmentList 科室数据
     * @param demonstrationFeeItemList 收费项数据
     * @param demonstrationExaminationItems 检查项数据
     * @param conclusionAndSuggestList 结论建议数据
     * @param healthGuidanceList 健康指导数据
     * @param demonstrationDepartPics 影像图片数据
     * @return
     */
    protected List<DemonstrationReportObject> buildReportObject(List<DemonstrationReportObject> demonstrationReportObjects, List<DemonstrationHospitalDepartment> hospitalDepartmentList, List<DemonstrationFeeItem> demonstrationFeeItemList, List<DemonstrationExaminationItem> demonstrationExaminationItems, List<ConclusionAndSuggest> conclusionAndSuggestList, List<HealthGuidance> healthGuidanceList,List<DemonstrationDepartPic> demonstrationDepartPics,List<ThirdUserType> thirdUserTypes) {

        Example example = new Example(SysCodeType.class);
        example.createCriteria().andEqualTo("parentTypeCode", "physical:types");
        List<SysCodeType> physicalList = sysCodeTypeMapper.selectByExample(example);
        Map<String, String> physicalNameMap = physicalList.stream().collect(Collectors.toMap(SysCodeType::getTypeName, SysCodeType::getTypeCode, (v1, v2) -> v1));

        // 检查项目 根据体检人员编号、科室编号分组、收费项编号分组
        Map<Object, List<DemonstrationExaminationItem>> examItemMap = demonstrationExaminationItems.stream()
                .collect(Collectors.groupingBy(e -> e.getPatientCode() + e.getDepartmentCode() + e.getFeeItemCode()));
        // 设置收费项下的检查项目
        for (DemonstrationFeeItem feeItem : demonstrationFeeItemList) {
            List<DemonstrationExaminationItem> examinationItemList = examItemMap.get(feeItem.getPatientCode() + feeItem.getDepartmentCode() + feeItem.getFeeItemCode());
            feeItem.setExaminationItemList(examinationItemList);
        }

        // 收费项 根据体检人员编号、科室编号分组
        Map<Object, List<DemonstrationFeeItem>> feeItemMap = demonstrationFeeItemList.stream()
                .collect(Collectors.groupingBy(f -> f.getPatientCode() + f.getDepartmentCode()));
        // 设置科室下的收费项
        for (DemonstrationHospitalDepartment department : hospitalDepartmentList) {
            List<DemonstrationFeeItem> feeItemList = feeItemMap.get(department.getPatientCode() + department.getDepartmentCode());
            department.setDemonstrationFeeItemList(feeItemList);
        }

        // 科室图片 根据体检人员编号和科室分组
        Map<Object, List<DemonstrationDepartPic>> departPicMap = demonstrationDepartPics.stream()
                .collect(Collectors.groupingBy(item -> item.getPatientCode()+item.getDepartId()));

        // 科室 根据体检人员编号分组
        Map<Object, List<DemonstrationHospitalDepartment>> departmentMap = hospitalDepartmentList.stream()
                .collect(Collectors.groupingBy(DemonstrationHospitalDepartment::getPatientCode));
        // 结论建议 根据体检人员编号分组
        Map<Object, List<ConclusionAndSuggest>> conclusionAndSuggestMap = conclusionAndSuggestList.stream()
                .collect(Collectors.groupingBy(ConclusionAndSuggest::getPatientCode));
        // 健康指导 根据体检人员编号分组
        Map<Object, List<HealthGuidance>> healthGuidanceMap = healthGuidanceList.stream()
                .collect(Collectors.groupingBy(HealthGuidance::getPatientCode));
        // 体检人员类型
        Map<String, String> userTypeMap = thirdUserTypes.stream()
                .filter(item -> StrUtil.isNotBlank(item.getCode()) && StrUtil.isNotBlank(item.getType()))
                .collect(Collectors.toMap(ThirdUserType::getCode, ThirdUserType::getType));

        // 设置体检人员下的科室、结论建议、健康指导
        for (DemonstrationReportObject reportObject : demonstrationReportObjects) {
            List<DemonstrationHospitalDepartment> departments = departmentMap.getOrDefault(reportObject.getPatientCode(), Lists.newArrayList());
            for (DemonstrationHospitalDepartment department : departments) {
                department.setDemonstrationDepartPicList(departPicMap.get(reportObject.getPatientCode()+department.getDepartmentCode()));
            }
            reportObject.setHospitalDepartmentList(departments);

            List<ConclusionAndSuggest> conclusionAndSuggests = conclusionAndSuggestMap.get(reportObject.getPatientCode());
            reportObject.setConclusionAndSuggest(conclusionAndSuggests);

            List<HealthGuidance> healthGuidances = healthGuidanceMap.get(reportObject.getPatientCode());
            reportObject.setHealthGuidance(healthGuidances);
            if (physicalNameMap.containsKey(reportObject.getPhysicalTypeName())){
                reportObject.setPhysicalType(physicalNameMap.get(reportObject.getPhysicalTypeName()));
            }else {
                String py = Py.codeOf(reportObject.getPhysicalTypeName());
                String type = "physical:types:wuhuer:" + py;
                // 新体检类型写入字典
                physicalNameMap.put(reportObject.getPhysicalTypeName(), type);
                SysCodeType sysCodeType = new SysCodeType();
                sysCodeType.setTypeCode(type);
                sysCodeType.setTypeName(reportObject.getPhysicalTypeName());
                sysCodeType.setDisplayOrder("99");
                sysCodeType.setBriefCode(py);
                sysCodeType.setIsState("1");
                sysCodeType.setIdOperate(1);
                sysCodeType.setOperateName("管理员");
                sysCodeType.setOperateTime(cn.hutool.core.date.DateUtil.format(new Date(), "yyyy-MM-dd HH:mm:ss"));
                sysCodeType.setTypeLevel(2);
                sysCodeType.setParentTypeCode("physical:types");
                sysCodeTypeMapper.insertSelective(sysCodeType);

                reportObject.setPhysicalType(type);
            }

            //TODO 后续需要同步人员字典
            String patientLevelCode = userTypeMap.get(reportObject.getThirdUserTypeCode());
            if ("1".equals(patientLevelCode)) {
                reportObject.setPatientLevelCode(2);
            }
        }


        return demonstrationReportObjects;
    }

    @Transactional(rollbackFor = Exception.class)
    protected VocaPatient importHisPatientResult(DemonstrationReportObject demonstrationReportObject) throws InterruptedException {

        VocaPatient vocapatient = null;

        long start = System.currentTimeMillis();
        // 查询体检人员是否已存在
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientThirdCode", demonstrationReportObject.getPatientCode());
        VocaPatient vocapatientOld = vocapatientMapper.selectOneByExample(example);
        if (null != vocapatientOld) {
//                log.warn("体检人员已存在，patientCode:{}", demonstrationReportObject.getPatientCode());
            return vocapatientOld;
        }

        Operate operate = new Operate();
        operate.setIdOperate(operateId);
        operate.setOperateName(operateName);
        ThreadLocalUtil.setOperate(operate);

        // 身份信息入录

        vocapatient = saveHisPatientInfo(demonstrationReportObject,operate);
        log.info("vocapatient:{}", vocapatient);
        long end = System.currentTimeMillis();

        // 科室、检查项入录
        Set<Integer> departIds = saveDepart(vocapatient.getIdPatient(), demonstrationReportObject);
        log.info("科室数量：{}",departIds.size());


        // 插入结论信息
        insertConclusions(vocapatient.getIdPatient(),demonstrationReportObject);

        // 更新体检人报告状态
        VocaPatient newVocapatient = new VocaPatient();
        newVocapatient.setIdPatient(vocapatient.getIdPatient());
        newVocapatient.setPatientCode(vocapatient.getPatientCode());
        newVocapatient.setIsState("8");
        newVocapatient.setCanPushReport(PushReportStatusEnum.ENTERED.getStatus());
        setFinalExam(newVocapatient);
        vocapatientMapper.updateByPrimaryKeySelective(newVocapatient);

        log.info("{},身份信息入录耗时：{}秒", vocapatient.getPatientCode(),(end - start) / 1000);

        return vocapatient;

    }

    private void setFinalExam(VocaPatient vocapatient) {
        ReportStatusInfoVO reportStatusInfoVO = viewExamDataMapper.selectReportStatus(vocapatient.getPatientCode());
        DictUser generalDoctor = getGeneralDoctor(reportStatusInfoVO.getFirstCheckDoctorId());
        if (generalDoctor != null){
            vocapatient.setIdFinalExam(generalDoctor.getIdUser());
            vocapatient.setFinalExamName(generalDoctor.getUsername());

        }
        DictUser finGeneralDoctor = getGeneralDoctor(reportStatusInfoVO.getFinalCheckDoctorId());
        if (finGeneralDoctor != null){
            vocapatient.setIdFinalJudgment(finGeneralDoctor.getIdUser());
            vocapatient.setFinalJudgmentName(finGeneralDoctor.getUsername());
        }
        if (setReportTime(reportStatusInfoVO)){
            vocapatient.setFinalExamTime(reportStatusInfoVO.getFirstCheckTime());
            vocapatient.setFinalJudgmentTime(reportStatusInfoVO.getFinalCheckTime());
        }
    }

    @Transactional(rollbackFor = Exception.class)
    protected VocaPatient importPatientResult(DemonstrationReportObject demonstrationReportObject) {
//        log.info("导入报告：{},人员类型：{}", demonstrationReportObject.getPatientCode(),demonstrationReportObject.getThirdUserTypeCode());

        VocaPatient vocapatient = null;

        long start = System.currentTimeMillis();
        long end = 0;
        try {
            // 查询体检人员是否已存在
            Example example = new Example(VocaPatient.class);
            example.createCriteria().andEqualTo("patientThirdCode", demonstrationReportObject.getPatientCode());
            VocaPatient vocapatientOld = vocapatientMapper.selectOneByExample(example);

            // 报告正在重跑或已在重跑队列（canPushReport=1 / isRunning=1），跳过同步
            if (isRerunningOrQueued(vocapatientOld)) {
                log.info("体检编号[{}]正在重跑或已在重跑队列，跳过同步", vocapatientOld.getPatientCode());
                return vocapatientOld;
            }

            String md5 = MD5Util.getMD5(JSON.toJSONString(demonstrationReportObject.getHospitalDepartmentList()));
            demonstrationReportObject.setThirdReportMd5(md5);
            if (vocapatientOld != null && !needReImport(vocapatientOld, demonstrationReportObject)){
                // 分科数据不需要修改
                return vocapatientOld;
            }

            Operate operate = new Operate();
            operate.setIdOperate(operateId);
            operate.setOperateName(operateName);
            ThreadLocalUtil.setOperate(operate);

            // 身份信息入录

            vocapatient = savePatientInfo(demonstrationReportObject,operate);
            log.info("vocapatient:{}", vocapatient);

            // 科室、检查项入录
            Set<Integer> departIds = saveDepart(vocapatient.getIdPatient(), demonstrationReportObject);


            // 更新体检人报告状态
            VocaPatient newVocapatient = new VocaPatient();
            newVocapatient.setIdPatient(vocapatient.getIdPatient());
            newVocapatient.setIsState("5");
            newVocapatient.setCanPushReport(PushReportStatusEnum.ENTERED.getStatus());
            vocapatientMapper.updateByPrimaryKeySelective(newVocapatient);
            String patientCode = vocapatient.getPatientCode();
            // 同步影像图片
            // singleIoTaskThreadPool.submit(()->ftpFilesSync(patientCode));

            // 保存到redis中，方便后续导出问题报告
            JSONObject patientInfoJson = new JSONObject(toPatientInfoRequest(demonstrationReportObject));
            redisUtil.hset(VERIFY_ITEM,demonstrationReportObject.getPatientCode(), patientInfoJson.toString(), EXPIRE_TIME);

        } catch (Exception e) {
            e.printStackTrace();
            log.error("报告导入失败：{}",demonstrationReportObject.getPatientCode());
            sysInterfaceLogService.insertSyncReportFail(demonstrationReportObject.getPatientCode(), JSON.toJSONString(demonstrationReportObject),e);
        }

        end = System.currentTimeMillis();

        log.info("报告录入耗时：{}秒", (end - start) / 1000);

        return vocapatient;

    }

    /**
     * 判断分科数据是否需要重置，如果分科数据md5与上次不一致或者处于分科状态则处理分科数据
     * @param oldVocaPatient
     * @param demonstrationReportObject
     * @return
     */
    private boolean needReImport(VocaPatient oldVocaPatient, DemonstrationReportObject demonstrationReportObject) throws InterruptedException {
        if (Integer.parseInt(oldVocaPatient.getIsState()) >= 6){
            return false;
        }
        String thirdReportMd5 = oldVocaPatient.getThirdReportMd5();
        if (StrUtil.isBlank(thirdReportMd5)){
            oldVocaPatient.setThirdReportMd5(demonstrationReportObject.getThirdReportMd5());
            vocapatientMapper.updateByPrimaryKeySelective(oldVocaPatient);
            return false;
        }else if (!StrUtil.equals(demonstrationReportObject.getThirdReportMd5(), thirdReportMd5) && Integer.parseInt(oldVocaPatient.getIsState()) == 5){
            log.info("体检号{}，分科数据md5值发生变化更新分科数据，原始值{}，新值{}",oldVocaPatient.getPatientCode(), oldVocaPatient.getThirdReportMd5(), demonstrationReportObject.getThirdReportMd5());
            // updateDepart(oldVocaPatient.getIdPatient(), demonstrationReportObject);
            // return false;
            resetPatientConclusionInfo(demonstrationReportObject.getPatientCode());
            return true;
        } else if (Integer.parseInt(oldVocaPatient.getIsState()) < 5) {
            log.info("体检号{}，状态打回分科，重新同步分科数据", oldVocaPatient.getPatientCode());
            resetPatientConclusionInfo(demonstrationReportObject.getPatientCode());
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

    @Override
    public void exportReportData(HttpServletResponse response, List<String> patientCodes) {
        // 根据患者编码列表获取报告数据
        List<PatientInfoRequest> reportDataList = Lists.newArrayList();
        for (String patientCode : patientCodes) {
            PatientInfoRequest patientInfoRequest = null;
            Object o = redisUtil.hget(VERIFY_ITEM, patientCode);
            try {
                patientInfoRequest = com.alibaba.fastjson.JSONObject.parseObject((String) o, PatientInfoRequest.class);
            } catch (Exception e) {
                log.error("{}转换失败，json为：{}", patientCode, (String) o);
            }
            if (Objects.nonNull(patientInfoRequest)) {
                reportDataList.add(patientInfoRequest);
            }
        }

        // 设置响应内容类型为JSON
        response.setContentType("application/json;charset=UTF-8");

        try {
            // 使用FastJSON将对象转换为JSON字符串
            String jsonOutput = JSON.toJSONString(reportDataList);

            // 将JSON字符串写入响应输出流
            response.getWriter().write(jsonOutput);
        } catch (IOException e) {
            // 处理异常情况
            e.printStackTrace();
            try {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                response.getWriter().write("{\"error\": \"Error during export\"}");
            } catch (IOException ioException) {
                ioException.printStackTrace();
            }
        }
    }


    @Override
    public void importReportData(MultipartFile file) {
        try {
            // 读取文件内容
            BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), "UTF-8"));
            StringBuilder jsonContentBuilder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                jsonContentBuilder.append(line);
            }
            String jsonContent = jsonContentBuilder.toString();

            // 使用FastJSON将JSON字符串转换为List<ReportData>
            List<PatientInfoRequest> patientInfoRequests = JSON.parseObject(jsonContent, new TypeReference<List<PatientInfoRequest>>() {});

            // 在此处处理reportDataList，例如保存到数据库等
            for (PatientInfoRequest patientInfoRequest : patientInfoRequests) {
                try {
                    if (Objects.isNull(patientInfoRequest.getPatientCode())) {
                        patientInfoRequest.setPatientCode(patientInfoRequest.getPatientId());
                    }
                    long start = System.currentTimeMillis();
                    importPatientResult(patientInfoRequest);
                    long end = System.currentTimeMillis();
                    log.info("体检编号【" + patientInfoRequest.getPatientCode() + "】同步数据花费：" + (end - start)/1000 + "秒");
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
            log.error("报告导入失败：{}", e.getMessage());
        }
    }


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
            vocapatientdepartMapper.deleteByExample(example1);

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
            throw new MyBusinessException(-1, "体检号重复");
        }
    }

    /**
     * 获取主检人员
     * @param thirdDoctorId 第三方医生id
     */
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

    private VocaPatient savePatientInfo(DemonstrationReportObject demonstrationReportObject, Operate operate) {
        VocaPatient vocapatient = new VocaPatient();
        VocaPatientExtend vocaPatientExtend = new VocaPatientExtend();


        // demonstrationReportObject 属性赋值给 vocapatient 和 vocaPatientExtend
        vocapatient.setPatientName(demonstrationReportObject.getPatientName());
        vocapatient.setPatientCode(demonstrationReportObject.getPatientCode());
        vocapatient.setSex(demonstrationReportObject.getPatientGender());
        vocapatient.setBirthday(demonstrationReportObject.getPatientBirthDate());

        // 接口定义与数据库定义不一致，需要转换
        String trueMarriage = getTrueMarriage(demonstrationReportObject.getMarriage());
        vocapatient.setMarriage(trueMarriage);

        vocapatient.setPhone(demonstrationReportObject.getPatientPhone());
        vocapatient.setAge(Integer.valueOf(demonstrationReportObject.getAge()));
        vocapatient.setCardType("1");
        vocapatient.setIdentityCard(demonstrationReportObject.getPatientIdCard());
        vocapatient.setIdOrg(Integer.valueOf(demonstrationReportObject.getOrgId()));
        vocapatient.setOrgName(demonstrationReportObject.getOrgName());
        vocapatient.setBriefCode(Py.codeOf(vocapatient.getPatientName()));
        vocapatient.setIsState(DICT_VOCAPATIENT_STATE_INIT);
        vocapatient.setCreateTime(DateUtil.dateToString4(new Date()));
        vocapatient.setIdOperate(operate.getIdOperate());
        vocapatient.setOperateName(operate.getOperateName());
        vocapatient.setOperateTime(DateUtil.dateToString4(new Date()));
        vocapatient.setIsReset(0);
        vocapatient.setStandardizeStatus(1);
        vocapatient.setPatientThirdCode(demonstrationReportObject.getPatientCode());
        vocapatient.setThirdUniquePatientNumber(demonstrationReportObject.getThirdUniquePatientNumber());
        vocapatient.setRegisterTime(demonstrationReportObject.getRegisterTime());
        vocapatient.setIdPatientLevel(demonstrationReportObject.getPatientLevelCode() == null ? 1 : demonstrationReportObject.getPatientLevelCode());
        vocapatient.setIsCalendarData(0);
        vocapatient.setGeneratePriority(1);
        vocapatient.setNote("");
        vocapatient.setExamTypeCode(demonstrationReportObject.getPhysicalTypes());
        vocapatient.setHospitalCode(demonstrationReportObject.getHospitalCode());
        vocapatient.setFirstAssignmentTime(demonstrationReportObject.getFirstAssignmentTime());
        vocapatient.setFirstRegisterTime(demonstrationReportObject.getFirstRegisterTime());
        vocapatient.setThirdReportMd5(demonstrationReportObject.getThirdReportMd5());
        DictUser generalDoctor = getGeneralDoctor(demonstrationReportObject.getReportAssignmentDoctorId());
        if (generalDoctor != null){
            vocapatient.setIdFinalExam(generalDoctor.getIdUser());
            vocapatient.setFinalExamName(generalDoctor.getUsername());
        }

        log.info("vocapatient:{}", new JSONObject(vocapatient));
        int insert = vocapatientMapper.insertWithId(vocapatient);
        if (insert <= 0) {
            log.error("身份信息入录失败，vocapatient:{}", vocapatient);
            throw new RuntimeException("身份信息入录失败");
        }

        vocaPatientExtend.setIdPatient(vocapatient.getIdPatient());
        vocaPatientExtend.setIdOperate(operate.getIdOperate());
        vocaPatientExtend.setOperateName(operate.getOperateName());
        vocaPatientExtend.setOperateTime(DateUtil.dateToString4(new Date()));
        vocaPatientExtend.setPhysicalTypes(demonstrationReportObject.getPhysicalType());
        vocaPatientExtend.setPhysicalTypeName(demonstrationReportObject.getPhysicalTypeName());
        vocaPatientExtend.setPatientTypeName(demonstrationReportObject.getPatientTypeName());
        vocaPatientExtend.setVisitRegistrationNumberStr(demonstrationReportObject.getRegistrationNumber());

        int insertExtend = vocaPatientExtendMapper.insertSelective(vocaPatientExtend);
        if (insertExtend <= 0) {
            log.error("身份信息扩展入录失败，vocaPatientExtend:{}", vocaPatientExtend);
            throw new RuntimeException("身份信息扩展入录失败");
        }
        return vocapatient;
    }

    /**
     *
     * @param marriage
     * @return
     */
    protected String getTrueMarriage(String marriage) {
        if ("0".equals(marriage)) {
            return "1";
        } else if ("1".equals(marriage)) {
            return "2";
        } else if ("2".equals(marriage)) {
            return "3";
        } else {
            return marriage;
        }
    }


    /**
     * 身份信息录入
     */
    @Transactional(rollbackFor = Exception.class)
    protected VocaPatient saveHisPatientInfo(DemonstrationReportObject demonstrationReportObject,Operate operate){


        VocaPatient vocapatient = new VocaPatient();
        VocaPatientExtend vocaPatientExtend = new VocaPatientExtend();

        // 终审日期处理 20200102 转 2020-01-02 00:00:00
        String finalExamTime = demonstrationReportObject.getFinalExamDate();
        if (StrUtil.isNotBlank(finalExamTime) && finalExamTime.length() == 8) {
            finalExamTime = finalExamTime.substring(0, 4) + "-" + finalExamTime.substring(4, 6) + "-" + finalExamTime.substring(6, 8) + " 00:00:00";
        }

        // demonstrationReportObject 属性赋值给 vocapatient 和 vocaPatientExtend
        vocapatient.setPatientName("历年-"+demonstrationReportObject.getPatientCode());
        vocapatient.setPatientCode(demonstrationReportObject.getPatientCode());
        vocapatient.setSex(demonstrationReportObject.getPatientGender());
        vocapatient.setBirthday(demonstrationReportObject.getPatientBirthDate());
        vocapatient.setMarriage(demonstrationReportObject.getMarriage());
        vocapatient.setPhone(demonstrationReportObject.getPatientPhone());
        vocapatient.setAge(Integer.valueOf(demonstrationReportObject.getAge()));
        vocapatient.setCardType("1");
        vocapatient.setIdentityCard(demonstrationReportObject.getPatientIdCard());
        vocapatient.setIdOrg(Integer.valueOf(demonstrationReportObject.getOrgId()));
        vocapatient.setOrgName(demonstrationReportObject.getOrgName());
        vocapatient.setBriefCode(Py.codeOf(vocapatient.getPatientName()));
        vocapatient.setIsState("8");
        vocapatient.setGeneratePriority(5);
        vocapatient.setCreateTime(DateUtil.dateToString4(new Date()));
        vocapatient.setIdOperate(operate.getIdOperate());
        vocapatient.setOperateName(operate.getOperateName());
        vocapatient.setOperateTime(DateUtil.dateToString4(new Date()));
        vocapatient.setIsReset(0);
        vocapatient.setStandardizeStatus(1);
        vocapatient.setPatientThirdCode(demonstrationReportObject.getPatientCode());
        vocapatient.setThirdUniquePatientNumber(demonstrationReportObject.getThirdUniquePatientNumber());
        vocapatient.setRegisterTime(demonstrationReportObject.getRegisterTime());
        vocapatient.setIdPatientLevel(1);
        vocapatient.setFinalExamTime(finalExamTime);
        vocapatient.setIsCalendarData(1);
        vocapatient.setHospitalCode(demonstrationReportObject.getHospitalCode());
        vocapatient.setFirstAssignmentTime(demonstrationReportObject.getFirstAssignmentTime());
        vocapatient.setFirstRegisterTime(demonstrationReportObject.getFirstRegisterTime());
        int insert = vocapatientMapper.insertWithId(vocapatient);
        if (insert <= 0) {
            log.error("身份信息入录失败，vocapatient:{}", vocapatient);
            throw new RuntimeException("身份信息入录失败");
        }

        vocaPatientExtend.setIdPatient(vocapatient.getIdPatient());
        vocaPatientExtend.setIdOperate(operate.getIdOperate());
        vocaPatientExtend.setOperateName(operate.getOperateName());
        vocaPatientExtend.setOperateTime(DateUtil.dateToString4(new Date()));
        vocaPatientExtend.setPhysicalTypes(demonstrationReportObject.getPhysicalType());
        vocaPatientExtend.setPhysicalTypeName(demonstrationReportObject.getPhysicalTypeName());
        vocaPatientExtend.setPatientTypeName(demonstrationReportObject.getPatientTypeName());
        vocaPatientExtend.setVisitRegistrationNumberStr(demonstrationReportObject.getRegistrationNumber());

        int insertExtend = vocaPatientExtendMapper.insertSelective(vocaPatientExtend);
        if (insertExtend <= 0) {
            log.error("身份信息扩展入录失败，vocaPatientExtend:{}", vocaPatientExtend);
            throw new RuntimeException("身份信息扩展入录失败");
        }
        return vocapatient;
    }

    /**
     * 科室录入
     * @param idPatient
     * @param demonstrationReportObject
     */
    private Set<Integer> saveDepart(Integer idPatient, DemonstrationReportObject demonstrationReportObject) throws InterruptedException {

        Set<Integer> passDepart = new ConcurrentHashSet<>();

        List<DemonstrationHospitalDepartment> hospitalDepartmentList = demonstrationReportObject.getHospitalDepartmentList();
        // 对重复科室进行收费项合并
        hospitalDepartmentList = repeatDepartMerge(hospitalDepartmentList);
        CountDownLatch countDownLatch = new CountDownLatch(hospitalDepartmentList.size());
        for (DemonstrationHospitalDepartment demonstrationHospitalDepartment : hospitalDepartmentList) {
            threadPoolTaskExecutor.submit(()->{
                try{
                    saveSingleDepart(idPatient, passDepart, demonstrationHospitalDepartment);
                }catch (Exception e) {
                    e.printStackTrace();
                }finally {
                    countDownLatch.countDown();
                }
            });

        }
        countDownLatch.await();
        return passDepart;

    }

    /**
     * 录入单个科室数据
     * @param idPatient
     * @param passDepart
     * @param demonstrationHospitalDepartment
     * @return
     * @throws InterruptedException
     */
    private boolean saveSingleDepart(Integer idPatient, Set<Integer> passDepart, DemonstrationHospitalDepartment demonstrationHospitalDepartment) throws InterruptedException {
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
            dictdepart.setThirdIdDepart(demonstrationHospitalDepartment.getDepartmentCode());
            dictdepart.setDisplayOrder(demonstrationHospitalDepartment.getSortNo());
            // dictdepart.setDataType(2);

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
        vocapatientdepart.setSummary(departmentSummary);
        vocapatientdepart.setSummaryTime(demonstrationHospitalDepartment.getDepartmentSummaryTime());
        vocapatientdepart.setOperateTime(DateUtil8.getNowTime_EN());
        if (NumberUtil.isNumber(demonstrationHospitalDepartment.getDepartOperateId())) {

            DictUser generalDoctor = getGeneralDoctor(demonstrationHospitalDepartment.getDepartOperateId());
            if (generalDoctor != null) {
                vocapatientdepart.setIdOperate(generalDoctor.getIdUser());
                vocapatientdepart.setOperateName(generalDoctor.getUsername());
            } else {
                log.error("科室操作id找不到：{}",demonstrationHospitalDepartment.getDepartOperateId());
            }

        } else {
            vocapatientdepart.setIdOperate(operateId);
            vocapatientdepart.setOperateName(operateName);
        }
        if (NumberUtil.isNumber(demonstrationHospitalDepartment.getDepartAuditId())) {
            DictUser generalDoctor = getGeneralDoctor(demonstrationHospitalDepartment.getDepartAuditId());
            if (generalDoctor != null) {
                // 审核人(暂时不用
                vocapatientdepart.setIdAudit(generalDoctor.getIdUser());
                vocapatientdepart.setAuditName(generalDoctor.getUsername());
            } else {
                log.error("科室审核id找不到：{}",demonstrationHospitalDepartment.getDepartAuditId());
            }

        } else {
            vocapatientdepart.setAuditName(operateName);
            vocapatientdepart.setIdAudit(operateId);
        }

        vocapatientdepart.setThirdIdDepart(demonstrationHospitalDepartment.getDepartmentCode());

        int departInsert = vocapatientdepartMapper.insertSelective(vocapatientdepart);

        if (departInsert != 1) {
            log.error("科室信息录入失败: {}", departmentName);
            return true;
        }

        // 开始录入收费项
        List<DemonstrationFeeItem> demonstrationFeeItemList = demonstrationHospitalDepartment.getDemonstrationFeeItemList();
        saveFeeItem(idPatient,dictdepart.getIdDepart(),demonstrationFeeItemList, demonstrationHospitalDepartment);
        return false;
    }

    private void updateDepart(Integer idPatient, DemonstrationReportObject demonstrationReportObject) throws InterruptedException {

        List<DemonstrationHospitalDepartment> hospitalDepartmentList = demonstrationReportObject.getHospitalDepartmentList();
        // 对重复科室进行收费项合并
        hospitalDepartmentList = repeatDepartMerge(hospitalDepartmentList);

        CountDownLatch countDownLatch = new CountDownLatch(hospitalDepartmentList.size());
        for (DemonstrationHospitalDepartment demonstrationHospitalDepartment : hospitalDepartmentList) {
            departInputDataThreadPool.submit(() -> {
                try{
                    String departmentName = demonstrationHospitalDepartment.getDepartmentName();
                    String departmentSummary = demonstrationHospitalDepartment.getDepartmentSummary();

                    Example example = new Example(VocaPatientDepart.class);
                    example.createCriteria().andEqualTo("idPatient", idPatient)
                            .andEqualTo("departName", departmentName);
                    VocaPatientDepart vocaPatientDepart = vocapatientdepartMapper.selectOneByExample(example);

                    if (vocaPatientDepart != null) {
                        vocaPatientDepart.setSummary(departmentSummary);
                        vocapatientdepartMapper.updateByPrimaryKey(vocaPatientDepart);
                        // 开始录入收费项
                        List<DemonstrationFeeItem> demonstrationFeeItemList = demonstrationHospitalDepartment.getDemonstrationFeeItemList();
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

    private void updateFeeItem(Integer idPatient, Integer departId, List<DemonstrationFeeItem> demonstrationFeeItemList
            , DemonstrationHospitalDepartment demonstrationHospitalDepartment) throws InterruptedException {

        if (CollUtil.isEmpty(demonstrationFeeItemList)) {
            return;
        }

        // 查询所有收费项
        for (DemonstrationFeeItem demonstrationFeeItem : demonstrationFeeItemList) {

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
                if (StringUtils.equals(demonstrationFeeItem.getRejectFlag(), "1")){
                    vocaPatientFeeItem.setIsExamine("3");
                }else {
                    vocaPatientFeeItem.setIsExamine("1");
                }
                vocaPatientFeeItemMapper.updateByPrimaryKey(vocaPatientFeeItem);
                updateExamItem(idPatient,dictFeeItem,demonstrationFeeItem.getExaminationItemList(),demonstrationHospitalDepartment,vocaPatientFeeItem);
            } else {
                addFeeItem(idPatient, dictFeeItem,demonstrationHospitalDepartment,demonstrationFeeItem);
            }
        }
    }

    private void updateExamItem(Integer idPatient, DictFeeItem dictfeeitem, List<DemonstrationExaminationItem> examinationItemList, DemonstrationHospitalDepartment demonstrationHospitalDepartment,VocaPatientFeeItem vocaPatientFeeItem) {

        if (CollUtil.isEmpty(examinationItemList)) {
            return;
        }
        for (DemonstrationExaminationItem examinationItem : examinationItemList) {
            // 保存检查项
            Example example = new Example(DictExamItem.class);
            example.createCriteria().andEqualTo("idDepart",dictfeeitem.getIdDepart())
                    .andEqualTo("examItemName", examinationItem.getItemName());
            List<DictExamItem> dictexamitems = dictExamItemMapper.selectByExample(example);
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
                // dictExamItem.setDataType(2);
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
                        .andEqualTo("idPatientFeeItem",vocaPatientFeeItem.getIdPatientFeeItem())
                ;
                vocaPatientExamItem = vocaPatientExamItemMapper.selectOneByExample(example3);
            } catch (Exception e) {
                e.printStackTrace();
                log.error("idPatient:{},idExamItem:{},idPatientFeeItem:{}",idPatient,dictexamitem.getIdExamItem(),vocaPatientFeeItem.getIdPatientFeeItem());
                continue;
            }
            if (vocaPatientExamItem != null) {
                //更新
                vocaPatientExamItem.setExamItemName(examinationItem.getItemName());
                vocaPatientExamItem.setExamItemValue(examinationItem.getItemCheckResult());
                vocaPatientExamItem.setFeeItemName(dictfeeitem.getFeeItemName());
                vocaPatientExamItem.setRangeValue(examinationItem.getRangeValue());
                vocaPatientExamItem.setUnit(examinationItem.getUnit());
                vocaPatientExamItem.setExamItemValue(examinationItem.getItemCheckResult());
                if (StrUtil.isNotBlank(examinationItem.getItemAbnormalFlag())) {
                    vocaPatientExamItem.setLisTag(examinationItem.getItemAbnormalFlag());
                    vocaPatientExamItem.setIdSevereLevel(3);
                }

                // 天瑞穿过来的检查项异常标识 1=检查结果异常
                String exceptionType = "1";
                if (StrUtil.isNotBlank(examinationItem.getServerId())
                        && exceptionType.equals(examinationItem.getServerId())
                        && StrUtil.isBlank(vocaPatientExamItem.getLisTag())
                ) {
                    vocaPatientExamItem.setLisTag("↑");
                    vocaPatientExamItem.setIdSevereLevel(3);
                }
                vocaPatientExamItemMapper.updateByPrimaryKey(vocaPatientExamItem);

                // 如果属于pacs科室
                Example example1 = new Example(VocaPatientExamItemSign.class);
                example1.createCriteria().andEqualTo("idPatientExamItem",vocaPatientExamItem.getIdPatientExamItem());
                VocaPatientExamItemSign vocapatientexamitemsign = vocaPatientExamItemSignMapper.selectOneByExample(example1);
                if (vocapatientexamitemsign == null && "PACS".equalsIgnoreCase(demonstrationHospitalDepartment.getDepartmentType())) {
                    vocapatientexamitemsign = new VocaPatientExamItemSign();
                    vocapatientexamitemsign.setIdPatient(idPatient);
                    vocapatientexamitemsign.setIdPatientExamItem(vocaPatientExamItem.getIdPatientExamItem());
                    vocapatientexamitemsign.setExamItemSignName(examinationItem.getItemName());
                    vocapatientexamitemsign.setSignValue(examinationItem.getItemCheckResult());
                    vocapatientexamitemsign.setIdSevereLevel(0);
                    vocapatientexamitemsign.setOperateTime(DateUtil8.getNowTime_EN());
                    int i1 = vocaPatientExamItemSignMapper.insertSelective(vocapatientexamitemsign);
                    log.info("pacs检查项签名信息录入成功: {}", i1);
                } else if (vocapatientexamitemsign != null && "PACS".equalsIgnoreCase(demonstrationHospitalDepartment.getDepartmentType())) {
                    //更新
                    vocapatientexamitemsign.setExamItemSignName(examinationItem.getItemName());
                        vocapatientexamitemsign.setSignValue(examinationItem.getItemCheckResult());
                    vocapatientexamitemsign.setOperateTime(DateUtil8.getNowTime_EN());
                    vocaPatientExamItemSignMapper.updateByPrimaryKeySelective(vocapatientexamitemsign);
                }
            } else {
                //新增
                VocaPatientExamItem vocapatientexamitem = new VocaPatientExamItem();
                vocapatientexamitem.setIdPatient(idPatient);
                vocapatientexamitem.setIdExamItem(dictexamitem.getIdExamItem());
                vocapatientexamitem.setIdDepart(dictfeeitem.getIdDepart());
                vocapatientexamitem.setOperateTime(DateUtil8.getNowTime_EN());
                vocapatientexamitem.setExamItemName(examinationItem.getItemName());
                vocapatientexamitem.setExamItemValue(examinationItem.getItemCheckResult());
                vocapatientexamitem.setFeeItemName(dictfeeitem.getFeeItemName());
                vocapatientexamitem.setRangeValue(examinationItem.getRangeValue());
                vocapatientexamitem.setUnit(examinationItem.getUnit());
                vocapatientexamitem.setThirdItemCode(examinationItem.getItemCode());

                if (StrUtil.isNotBlank(examinationItem.getItemAbnormalFlag())) {
                    vocapatientexamitem.setLisTag(examinationItem.getItemAbnormalFlag());
                    vocapatientexamitem.setIdSevereLevel(3);
                }

                // 查询业务收费项id
                Example example1 = new Example(VocaPatientFeeItem.class);
                example1.createCriteria().andEqualTo("idPatient", idPatient)
                        .andEqualTo("feeItemName", dictfeeitem.getFeeItemName());
                List<VocaPatientFeeItem> vocapatientfeeitems = vocaPatientFeeItemMapper.selectByExample(example1);
                if (CollUtil.isNotEmpty(vocapatientfeeitems)) {
                    vocapatientexamitem.setIdPatientFeeItem(vocapatientfeeitems.get(0).getIdPatientFeeItem());
                }
                vocaPatientExamItemMapper.insertSelective(vocapatientexamitem);
            }
        }
    }

    private void addFeeItem(Integer idPatient, DictFeeItem dictfeeitem
            , DemonstrationHospitalDepartment demonstrationHospitalDepartment
            , DemonstrationFeeItem demonstrationFeeItem) {
        VocaPatientFeeItem vocapatientfeeitem = new VocaPatientFeeItem();
        vocapatientfeeitem.setIdPatient(idPatient);
        vocapatientfeeitem.setIdFeeItem(dictfeeitem.getIdFeeItem());
        vocapatientfeeitem.setFeeItemName(dictfeeitem.getFeeItemName());
        vocapatientfeeitem.setPrice(dictfeeitem.getPrice());
        vocapatientfeeitem.setFactprice(dictfeeitem.getPrice());
        vocapatientfeeitem.setIsSuitType("3");
        vocapatientfeeitem.setIsFeeType("0");
        vocapatientfeeitem.setIsDataFrom("0");
        vocapatientfeeitem.setIsRegister("1");
        vocapatientfeeitem.setIsFeeState("1");
        vocapatientfeeitem.setOperateTime(DateUtil8.getNowTime_EN());
        vocapatientfeeitem.setIsExamine("1");
        vocapatientfeeitem.setIsConsum("0");
        vocapatientfeeitem.setIdDepart(dictfeeitem.getIdDepart());
        if (StringUtils.equals(demonstrationFeeItem.getRejectFlag(), "1")){
            vocapatientfeeitem.setIsExamine("3");
        }else {
            vocapatientfeeitem.setIsExamine("1");
        }

        vocaPatientFeeItemMapper.insertSelective(vocapatientfeeitem);
        //检查项
        updateExamItem(idPatient, dictfeeitem, demonstrationFeeItem.getExaminationItemList()
                ,demonstrationHospitalDepartment,vocapatientfeeitem);
    }



    /**
     * 对重复科室进行收费项合并
     * @param hospitalDepartmentList
     * @return
     */
    private List<DemonstrationHospitalDepartment> repeatDepartMerge(List<DemonstrationHospitalDepartment> hospitalDepartmentList) {

        Map<String, List<DemonstrationHospitalDepartment>> departMap = hospitalDepartmentList.stream().collect(Collectors.groupingBy(DemonstrationHospitalDepartment::getDepartmentName));

        return  departMap.keySet().stream().map(departName -> {
            List<DemonstrationHospitalDepartment> demonstrationHospitalDepartments = departMap.get(departName);
            if (!CollUtil.isNotEmpty(demonstrationHospitalDepartments) && demonstrationHospitalDepartments.size() <= 1) {
                return demonstrationHospitalDepartments.get(0);
            }
            // 合并科室和收费项
            DemonstrationHospitalDepartment demonstrationHospitalDepartment = demonstrationHospitalDepartments.get(0);
            for (int i = 1; i < demonstrationHospitalDepartments.size(); i++) {
                DemonstrationHospitalDepartment demonstrationHospitalDepartmentRepeat = demonstrationHospitalDepartments.get(i);
                demonstrationHospitalDepartment.setDepartmentSummary(demonstrationHospitalDepartment.getDepartmentSummary()+"。"+demonstrationHospitalDepartmentRepeat.getDepartmentSummary());
                demonstrationHospitalDepartment.getDemonstrationFeeItemList().addAll(demonstrationHospitalDepartmentRepeat.getDemonstrationFeeItemList());
            }
            return demonstrationHospitalDepartment;
        }).collect(Collectors.toList());

    }

    /**
     * 收费项录入
     *
     * @param idPatient
     * @param departId
     * @param demonstrationFeeItemList
     * @param demonstrationHospitalDepartment
     */
    private void saveFeeItem(Integer idPatient, Integer departId, List<DemonstrationFeeItem> demonstrationFeeItemList, DemonstrationHospitalDepartment demonstrationHospitalDepartment) throws InterruptedException {

        Set<DictFeeItem> passDictFeeItem = new HashSet<>();

        if (CollUtil.isEmpty(demonstrationFeeItemList)) {
            return;
        }

        // 查询所有收费项
        for (DemonstrationFeeItem demonstrationFeeItem : demonstrationFeeItemList) {

            DictFeeItem dictfeeitem = null;
            // 查询字典收费项
            Example example = new Example(DictFeeItem.class);
            example.createCriteria().andEqualTo("idDepart",departId).andEqualTo("feeItemName", demonstrationFeeItem.getFeeItemName());
            DictFeeItem dictFeeItemOld = dictFeeItemMapper.selectOneByExample(example);
            if (dictFeeItemOld != null) {
                passDictFeeItem.add(dictFeeItemOld);
                dictfeeitem = dictFeeItemOld;
            } else {
                // 新增字典收费项
                dictfeeitem = new DictFeeItem();
                dictfeeitem.setIsState(demonstrationFeeItem.getIsState());
                dictfeeitem.setFeeItemName(demonstrationFeeItem.getFeeItemName());
                dictfeeitem.setBriefCode(Py.codeOf(demonstrationFeeItem.getFeeItemName()));
                dictfeeitem.setIdOperate(operateId);
                dictfeeitem.setOperateName(operateName);
                dictfeeitem.setIdDepart(departId);
                dictfeeitem.setOperateTime(DateUtil8.getNowTime_EN());
                dictfeeitem.setPrice(new BigDecimal(1.0));
                dictfeeitem.setLimitDiscount("0");
                dictfeeitem.setIsConsum("0");
                dictfeeitem.setInterfaceCode1(demonstrationFeeItem.getFeeItemCode());
                // dictFeeItem.setDataType(2);
                dictFeeItemMapper.insertSelective(dictfeeitem);
                // 查询字典收费项
                Example example1 = new Example(DictFeeItem.class);
                example1.createCriteria().andEqualTo("idDepart",departId).andEqualTo("feeItemName", demonstrationFeeItem.getFeeItemName());
                DictFeeItem dictFeeItemNew = dictFeeItemMapper.selectOneByExample(example1);
                passDictFeeItem.add(dictFeeItemNew);
                dictfeeitem = dictFeeItemNew;

            }
            // 为空则更新顺序
            if (StrUtil.isBlank(dictfeeitem.getDisplayOrder()) && StrUtil.isNotBlank(demonstrationFeeItem.getDisplayOrder())){
                dictfeeitem.setDisplayOrder(demonstrationFeeItem.getDisplayOrder());
                dictfeeitem.setNote("同步天瑞字典收费项顺序");
                dictFeeItemMapper.updateByPrimaryKeySelective(dictfeeitem);
            }

            VocaPatientFeeItem vocapatientfeeitem = new VocaPatientFeeItem();
            vocapatientfeeitem.setIdPatient(idPatient);
            vocapatientfeeitem.setIdFeeItem(dictfeeitem.getIdFeeItem());
            vocapatientfeeitem.setFeeItemName(dictfeeitem.getFeeItemName());
            vocapatientfeeitem.setPrice(dictfeeitem.getPrice());
            vocapatientfeeitem.setFactprice(dictfeeitem.getPrice());
            vocapatientfeeitem.setIsSuitType("3");
            vocapatientfeeitem.setIsFeeType("0");
            vocapatientfeeitem.setIsDataFrom("0");
            vocapatientfeeitem.setIsRegister("1");
            vocapatientfeeitem.setIsFeeState("1");
            vocapatientfeeitem.setOperateTime(DateUtil8.getNowTime_EN());
            if (StringUtils.equals(demonstrationFeeItem.getRejectFlag(), "1")){
                vocapatientfeeitem.setIsExamine("3");
            }else {
                vocapatientfeeitem.setIsExamine("1");
            }

            vocapatientfeeitem.setIsConsum("0");
            vocapatientfeeitem.setIdDepart(dictfeeitem.getIdDepart());


            Example example1 = new Example(VocaPatientFeeItem.class);
            example1.createCriteria().andEqualTo("idPatient", idPatient).andEqualTo("idFeeItem", dictfeeitem.getIdFeeItem());
            List<VocaPatientFeeItem> vocapatientfeeitems = vocaPatientFeeItemMapper.selectByExample(example1);
            if (vocapatientfeeitems.size() > 0) {
                continue;
            }

            int i = 0;
            try {
                i = vocaPatientFeeItemMapper.insertSelective(vocapatientfeeitem);
            } catch (Exception e) {
                log.error("异常：{} 收费项信息录入失败: {}",e.getMessage(), vocapatientfeeitem.getFeeItemName());
            }

            if (i != 1) {
                log.error("收费项信息录入失败: {}", vocapatientfeeitem.getFeeItemName());
            } else {
                log.info("收费项信息录入成功: {}", vocapatientfeeitem.getFeeItemName());
            }

            // 科室影像图片
            List<DemonstrationDepartPic> demonstrationDepartPicList = demonstrationHospitalDepartment.getDemonstrationDepartPicList();

            if (CollUtil.isNotEmpty(demonstrationDepartPicList)) {
                List<VocaPatientExamItemPicture> examitemPictures = new ArrayList<>();
                for (DemonstrationDepartPic demonstrationDepartPic : demonstrationDepartPicList) {
                    VocaPatientExamItemPicture examitemPicture = new VocaPatientExamItemPicture();
                    examitemPicture.setIdPatient(idPatient);
                    examitemPicture.setIdDepart(departId);
                    examitemPicture.setPictureUrl(demonstrationDepartPic.getFileAddress());
                    examitemPicture.setCollectionTime(DateUtil.dateToString4(new Date()));
                    examitemPicture.setFileFrom(0);
                    examitemPicture.setIsState("1");
                    if (NumberUtil.isNumber(demonstrationDepartPic.getFileType())) {
                        examitemPicture.setFileType(Integer.valueOf(demonstrationDepartPic.getFileType()));
                    }
                    // 判重
                    Example example2 = new Example(VocaPatientExamItemPicture.class);
                    example2.createCriteria().andEqualTo("pictureUrl", demonstrationDepartPic.getFileAddress());
                    int count = vocaPatientExamItemPictureMapper.selectCountByExample(example2);
                    if (count > 0) {
                        continue;
                    }
                    examitemPictures.add(examitemPicture);
                }
                if (CollUtil.isNotEmpty(examitemPictures)) {
                    int insert = vocaPatientExamItemPictureMapper.insertList(examitemPictures);
                    log.info("科室影像图片录入成功: {}", insert);
                }
            }


            // 检查项录入
            saveExamItem(idPatient,dictfeeitem,demonstrationFeeItem.getExaminationItemList(),demonstrationHospitalDepartment);


        }

    }


    /**
     * 检查项录入
     *
     * @param idPatient
     * @param dictfeeitem
     * @param examinationItemList
     * @param demonstrationHospitalDepartment
     */
    private void saveExamItem(Integer idPatient, DictFeeItem dictfeeitem, List<DemonstrationExaminationItem> examinationItemList, DemonstrationHospitalDepartment demonstrationHospitalDepartment) {

        if (CollUtil.isEmpty(examinationItemList)) {
            return;
        }
        for (DemonstrationExaminationItem examinationItem : examinationItemList) {
            // 保存检查项
            Example example = new Example(DictExamItem.class);
            example.createCriteria().andEqualTo("idDepart",dictfeeitem.getIdDepart()).andEqualTo("examItemName", examinationItem.getItemName());
            List<DictExamItem> dictexamitems = dictExamItemMapper.selectByExample(example);


            if (dictexamitems.size() == 0) {
                log.error("检查项信息不存在: {}，尝试插入字典检查信息", examinationItem.getItemName());
                DictExamItem dictexamitem = new DictExamItem();
                dictexamitem.setDisplayOrder(examinationItem.getExamItemOrder());
                dictexamitem.setExamItemName(examinationItem.getItemName());
                dictexamitem.setBriefCode(Py.codeOf(examinationItem.getItemName()));
                dictexamitem.setIsState("1");
                dictexamitem.setIdOperate(operateId);
                dictexamitem.setOperateName(operateName);
                dictexamitem.setOperateTime(DateUtil8.getNowTime_EN());
                dictexamitem.setIdDepart(dictfeeitem.getIdDepart());
                dictexamitem.setInterfaceCode1(examinationItem.getItemCode());
                // dictExamItem.setDataType(2);

                // 检查项类型判断 这里如果检查项的值为纯数字那么设置为计算型检查项，否则设置为录入型检查项
                // 1为录入型 2为计算型结果 3 为体征型结果
                if (NumberUtil.isNumber(examinationItem.getExamItemValue())) {
                    dictexamitem.setValuetype("2");
                } else {
                    dictexamitem.setValuetype("1");
                }
                String departType = demonstrationHospitalDepartment.getDepartmentType();
                if ("LIS".equalsIgnoreCase(departType)) {
                    String lisBasisTemplate = sysConfigService.getConfigValue("lisBasisTemplate");
                    if (Strings.isBlank(lisBasisTemplate)) {
                        dictexamitem.setBasisTemplate("${itemName}：${itemValue}${(unit)}${listag}${(range)}");
                    } else {
                        dictexamitem.setBasisTemplate(lisBasisTemplate);
                    }
                } else {
                    dictexamitem.setBasisPrefix(demonstrationHospitalDepartment.getDepartmentName() + "示：");
                    String pacsBasisTemplate = sysConfigService.getConfigValue("pacsBasisTemplate");
                    if (Strings.isBlank(pacsBasisTemplate)) {
                        dictexamitem.setBasisTemplate("${sourceSummary}");
                    } else {
                        dictexamitem.setBasisTemplate(pacsBasisTemplate);
                    }
                }
                int i = dictExamItemMapper.insertSelective(dictexamitem);
                if (i != 1) {
                    log.error("检查项信息录入失败: {}", examinationItem.getItemName());
                } else {
                    log.info("检查项信息录入成功: {}", examinationItem.getItemName());
                }
                if (i != 1 || dictexamitem.getIdExamItem() == null) {
                    throw new MyBusinessException(-1, "检查项字典新增失败或未返回主键：" + dictexamitem.getExamItemName());
                }
                // 使用本次插入返回的主键，避免同科室同名旧项抢占收费映射。
                dictexamitems = Collections.singletonList(dictexamitem);

                // 插入检查项、收费项关联表
                DictFeeExam dictfeeExam = new DictFeeExam();
                dictfeeExam.setIdFeeItem(dictfeeitem.getIdFeeItem());
                dictfeeExam.setIdExamItem(dictexamitems.get(0).getIdExamItem());
                dictfeeExam.setOperateTime(DateUtil8.getNowTime_EN());
                dictfeeExam.setIdOperate(operateId);
                dictfeeExam.setOperateName(operateName);

                Example example2 = new Example(DictFeeExam.class);
                example2.createCriteria().andEqualTo("idFeeItem", dictfeeitem.getIdFeeItem()).andEqualTo("idExamItem", dictexamitems.get(0).getIdExamItem());
                DictFeeExam dictfeeExam1 = dictFeeExamMapper.selectOneByExample(example2);
                if (dictfeeExam1 == null) {
                    int i1 = dictFeeExamMapper.insertSelective(dictfeeExam);
                    if (i1 != 1) {
                        log.error("检查项、收费项关联信息录入失败: {}", examinationItem.getItemName());
                    } else {
                        log.info("检查项、收费项关联信息录入成功: {}", examinationItem.getItemName());
                    }
                }




            } else {
                // 插入检查项、收费项关联表
                DictFeeExam dictfeeExam = new DictFeeExam();
                dictfeeExam.setIdFeeItem(dictfeeitem.getIdFeeItem());
                dictfeeExam.setIdExamItem(dictexamitems.get(0).getIdExamItem());
                dictfeeExam.setOperateTime(DateUtil8.getNowTime_EN());
                dictfeeExam.setIdOperate(operateId);
                dictfeeExam.setOperateName(operateName);

                Example example1 = new Example(DictFeeExam.class);
                example1.createCriteria().andEqualTo("idFeeItem", dictfeeitem.getIdFeeItem()).andEqualTo("idExamItem", dictexamitems.get(0).getIdExamItem());
                DictFeeExam dictfeeExam1 = dictFeeExamMapper.selectOneByExample(example1);
                if (dictfeeExam1 == null) {
                    int i1 = dictFeeExamMapper.insertSelective(dictfeeExam);
                    if (i1 != 1) {
                        log.error("检查项、收费项关联信息录入失败: {}", examinationItem.getItemName());
                    } else {
                        log.info("检查项、收费项关联信息录入成功: {}", examinationItem.getItemName());
                    }
                }
            }

            DictExamItem dictexamitem = dictexamitems.get(0);

            // 如果检查项的顺序为空则更新顺序
            if (StrUtil.isBlank(dictexamitem.getDisplayOrder()) && StrUtil.isNotBlank(examinationItem.getExamItemOrder())) {
                dictexamitem.setDisplayOrder(examinationItem.getExamItemOrder());
                dictexamitem.setNote("同步天瑞字典检查项顺序");
                int i = dictExamItemMapper.updateByPrimaryKeySelective(dictexamitem);
                log.info("检查项顺序更新成功: {},顺序：{}", i, examinationItem.getExamItemOrder());
            }

            VocaPatientExamItem vocapatientexamitem = new VocaPatientExamItem();
            vocapatientexamitem.setIdPatient(idPatient);
            vocapatientexamitem.setIdExamItem(dictexamitem.getIdExamItem());
            vocapatientexamitem.setIdDepart(dictfeeitem.getIdDepart());
            vocapatientexamitem.setOperateTime(DateUtil8.getNowTime_EN());
            vocapatientexamitem.setExamItemName(examinationItem.getItemName());
            vocapatientexamitem.setExamItemValue(examinationItem.getItemCheckResult());
            vocapatientexamitem.setFeeItemName(dictfeeitem.getFeeItemName());
            vocapatientexamitem.setRangeValue(examinationItem.getRangeValue());
            vocapatientexamitem.setUnit(examinationItem.getUnit());
            vocapatientexamitem.setThirdItemCode(examinationItem.getItemCode());

            if (StrUtil.isNotBlank(examinationItem.getItemAbnormalFlag())) {
                vocapatientexamitem.setLisTag(examinationItem.getItemAbnormalFlag());
                vocapatientexamitem.setIdSevereLevel(3);
            }

            // 天瑞穿过来的检查项异常标识 1=检查结果异常
            String exceptionType = "1";
            if (StrUtil.isNotBlank(examinationItem.getServerId())
                    && exceptionType.equals(examinationItem.getServerId())
                    && StrUtil.isBlank(vocapatientexamitem.getLisTag())
            ) {
                vocapatientexamitem.setLisTag("↑");
                vocapatientexamitem.setIdSevereLevel(3);
            }


            // 查询业务收费项id
            Example example1 = new Example(VocaPatientFeeItem.class);
            example1.createCriteria().andEqualTo("idPatient", idPatient).andEqualTo("feeItemName", dictfeeitem.getFeeItemName());
            List<VocaPatientFeeItem> vocapatientfeeitems = vocaPatientFeeItemMapper.selectByExample(example1);
            if (CollUtil.isNotEmpty(vocapatientfeeitems)) {
                vocapatientexamitem.setIdPatientFeeItem(vocapatientfeeitems.get(0).getIdPatientFeeItem());
            }
            int i = vocaPatientExamItemMapper.insertSelective(vocapatientexamitem);
            if (i != 1) {
                log.error("检查项信息录入失败: {}", examinationItem.getItemName());
            } else {
                log.info("检查项信息录入成功: {}", examinationItem.getItemName());
            }

            // 查询检查项id
            Integer idPatientExamItem = null;
            Example example2 = new Example(VocaPatientExamItem.class);
            example2.createCriteria().andEqualTo("idPatient", idPatient).andEqualTo("idExamItem", dictexamitem.getIdExamItem());
            List<VocaPatientExamItem> vocapatientexamitems = vocaPatientExamItemMapper.selectByExample(example2);
            if (CollUtil.isNotEmpty(vocapatientexamitems)) {
                idPatientExamItem = vocapatientexamitems.get(0).getIdPatientExamItem();
            }
            if (null == idPatientExamItem) {
                log.error("检查项信息录入失败: {}", examinationItem.getItemName());
                continue;
            }


            // 如果属于pacs科室
            if ("PACS".equalsIgnoreCase(demonstrationHospitalDepartment.getDepartmentType())) {
                VocaPatientExamItemSign vocapatientexamitemsign = new VocaPatientExamItemSign();
                vocapatientexamitemsign.setIdPatient(idPatient);
                vocapatientexamitemsign.setIdPatientExamItem(idPatientExamItem);
                vocapatientexamitemsign.setExamItemSignName(examinationItem.getItemName());
                vocapatientexamitemsign.setSignValue(examinationItem.getItemCheckResult());
                vocapatientexamitemsign.setIdSevereLevel(0);
                vocapatientexamitemsign.setOperateTime(DateUtil8.getNowTime_EN());
                int i1 = vocaPatientExamItemSignMapper.insertSelective(vocapatientexamitemsign);
                log.info("检查项签名信息录入成功: {}", i1);

            }


        }


    }

    public VocaPatientExamItemPictureConvert form(VocaPatientExamItemPictureConvert vocaPatientExamItemPictureConvert, VocaPatientExamItemPicture vocaPatientExamItemPicture,Operate operate) {
        vocaPatientExamItemPictureConvert.setIdDepart(vocaPatientExamItemPicture.getIdDepart());
        vocaPatientExamItemPictureConvert.setIdPatient(vocaPatientExamItemPicture.getIdPatient());
        vocaPatientExamItemPictureConvert.setIdPatientExamItem(vocaPatientExamItemPicture.getIdPatientExamItem());
        vocaPatientExamItemPictureConvert.setIdOperate(operate.getIdOperate());
        vocaPatientExamItemPictureConvert.setOperateName(operate.getOperateName());
        vocaPatientExamItemPictureConvert.setOperateTime(DateUtil8.getNowTime_EN());
        vocaPatientExamItemPictureConvert.setIsState(1);
        vocaPatientExamItemPictureConvert.setFileFrom(2);
        vocaPatientExamItemPicture.setFileType(1);
        vocaPatientExamItemPictureConvert.setIdExamItemPicture(vocaPatientExamItemPicture.getIdExamItemPicture());
        return vocaPatientExamItemPictureConvert;
    }



    /**
     * 插入结论信息
     * @param idPatient
     * @param demonstrationReportObject
     */
    private void insertConclusions(Integer idPatient, DemonstrationReportObject demonstrationReportObject) {


        List<ConclusionAndSuggest> conclusionAndSuggestList = demonstrationReportObject.getConclusionAndSuggest();
        List<HealthGuidance> healthGuidanceList = demonstrationReportObject.getHealthGuidance();
        if (CollUtil.isEmpty(conclusionAndSuggestList)) {
            return;
        }
        log.info("conclusionAndSuggestList size:{}",conclusionAndSuggestList.size());
        log.info("healthGuidanceList size:{}",healthGuidanceList.size());


        // toMap
        Map<String,HealthGuidance> healthGuidanceMap = healthGuidanceList.stream().collect(Collectors.toMap(HealthGuidance::getDiseaseName, e -> e, (v1,v2)->v1));

        List<Vocapatientconclusion> vocapatientconclusions = new ArrayList<>();
        for (ConclusionAndSuggest conclusionAndSuggest : conclusionAndSuggestList) {
            log.info("conclusionAndSuggest 开始:{}",conclusionAndSuggest);
            Vocapatientconclusion vocapatientconclusion = new Vocapatientconclusion();
            vocapatientconclusion.setIdPatient(idPatient);
            vocapatientconclusion.setConclusionName(conclusionAndSuggest.getConclusionName());
            vocapatientconclusion.setSuggest(conclusionAndSuggest.getSuggest());
            vocapatientconclusion.setHealthProblemType(Integer.valueOf(conclusionAndSuggest.getType() == null ? "2" : conclusionAndSuggest.getType()));
            vocapatientconclusion.setDisplayOrder(String.valueOf(conclusionAndSuggest.getConclusionOrder()));
            HealthGuidance healthGuidance = healthGuidanceMap.get(conclusionAndSuggest.getConclusionName());
            if (null != healthGuidance) {
                vocapatientconclusion.setAnalysis(healthGuidance.getGuidance());
            }
            vocapatientconclusion.setIsMerge(0);
            vocapatientconclusion.setBasis("");
            vocapatientconclusion.setManualSplit(0);
            vocapatientconclusion.setSmartSplit(0);
            vocapatientconclusion.setTrySmartSplited(0);
            vocapatientconclusion.setCanSmartSplit(0);
            vocapatientconclusion.setRuleResultType(1);
            vocapatientconclusion.setIsState("1");
            vocapatientconclusion.setDeleted(0);
            vocapatientconclusions.add(vocapatientconclusion);
            log.info("conclusionAndSuggest 结束:{}",conclusionAndSuggest.getConclusionName());
        }

        log.info("需要插入的结论数量：{}",vocapatientconclusions.size());
        for (List<Vocapatientconclusion> vocapatientconclusionList : ListUtil.split(vocapatientconclusions, 10)) {
            int i = vocapatientconclusionMapper.insertList(vocapatientconclusionList);
            log.info("插入结论信息：{}", i);
        }


    }

    @Override
    public void syncVisitRegistrationNumber() {
        List<VocaPatient> patientList = vocapatientMapper.listByVisitRegistrationNumberIsNull();
        List<VocaPatient> failList = Lists.newArrayList();
        for (List<VocaPatient> vocaPatients : ListUtil.split(patientList, 500)) {
            // 从历年视图查询登记号
            List<String> patientCodes = vocaPatients.stream().map(VocaPatient::getPatientCode).collect(Collectors.toList());
            List<DemonstrationReportObject> visitRegistrationNumberList = viewExamDataMapper.queryVisitRegistrationNumber(patientCodes);
            Map<String, String> visitRegistrationNumberMap = visitRegistrationNumberList.stream().collect(Collectors.toMap(DemonstrationReportObject::getPatientCode, DemonstrationReportObject::getRegistrationNumber, (v1, v2) -> v1));
            VocaPatientExtend vocaPatientExtend = new VocaPatientExtend();
            for (VocaPatient vocaPatient : vocaPatients) {
                String visitRegistrationNumber = visitRegistrationNumberMap.get(vocaPatient.getPatientCode());
                if (visitRegistrationNumber == null){
                    failList.add(vocaPatient);
                    continue;
                }
                Example example = new Example(VocaPatientExtend.class);
                example.createCriteria().andEqualTo("idPatient", vocaPatient.getIdPatient());
                vocaPatientExtend.setVisitRegistrationNumberStr(visitRegistrationNumber);
                vocaPatientExtendMapper.updateByExampleSelective(vocaPatientExtend, example);
            }
        }

        if (failList.size() != 0){
            // 尝试从最近体检视图查询，登记号
            for (List<VocaPatient> vocaPatients : ListUtil.split(failList, 500)) {
                List<String> patientCodes = vocaPatients.stream().map(VocaPatient::getPatientCode).collect(Collectors.toList());
                List<DemonstrationReportObject> visitRegistrationNumberList = viewExamDataMapper.queryVisitRegistrationNumber2(patientCodes);
                Map<String, String> visitRegistrationNumberMap = visitRegistrationNumberList.stream().collect(Collectors.toMap(DemonstrationReportObject::getPatientCode, DemonstrationReportObject::getRegistrationNumber, (v1, v2) -> v1));
                VocaPatientExtend vocaPatientExtend = new VocaPatientExtend();
                for (VocaPatient vocaPatient : vocaPatients) {
                    String visitRegistrationNumber = visitRegistrationNumberMap.get(vocaPatient.getPatientCode());
                    if (visitRegistrationNumber == null){
                        continue;
                    }
                    Example example = new Example(VocaPatientExtend.class);
                    example.createCriteria().andEqualTo("idPatient", vocaPatient.getIdPatient());
                    vocaPatientExtend.setVisitRegistrationNumberStr(visitRegistrationNumber);
                    vocaPatientExtendMapper.updateByExampleSelective(vocaPatientExtend, example);
                }
            }
        }
    }

    @Override
    public void syncRejectFlag() {
        List<DemonstrationFeeItem> feeItemList = viewExamDataMapper.queryRejectFlag();
        log.info("延弃项目数量：{}", feeItemList.size() );
        VocaPatientFeeItem vocaPatientFeeItem = new VocaPatientFeeItem();
        for (List<DemonstrationFeeItem> demonstrationFeeItems : ListUtil.split(feeItemList, 500)) {
            List<String> patientCodeList = demonstrationFeeItems.stream().map(DemonstrationFeeItem::getPatientCode).collect(Collectors.toList());
            Example vocaPatientExample = new Example(VocaPatient.class);
            vocaPatientExample.createCriteria().andIn("patientCode", patientCodeList);
            List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(vocaPatientExample);
            Map<String, Integer> vocaPatientMap = vocaPatients.stream().collect(Collectors.toMap(VocaPatient::getPatientCode, VocaPatient::getIdPatient));
            for (DemonstrationFeeItem demonstrationFeeItem : demonstrationFeeItems) {
                Integer idPatient = vocaPatientMap.get(demonstrationFeeItem.getPatientCode());
                if (idPatient == null){
                    continue;
                }
                Example example = new Example(VocaPatientFeeItem.class);
                example.createCriteria().andEqualTo("idPatient", idPatient)
                        .andEqualTo("feeItemName", demonstrationFeeItem.getFeeItemName());
                vocaPatientFeeItem.setIsExamine("3");
                vocaPatientFeeItemMapper.updateByExampleSelective(vocaPatientFeeItem, example);
            }
        }
    }

    @Override
    public void syncHospitalCode() {
        List<VocaPatient> patientList = vocapatientMapper.listByHospitalCodeIsNull();
        List<VocaPatient> failList = Lists.newArrayList();
        for (List<VocaPatient> vocaPatients : ListUtil.split(patientList, 500)) {
            // 从历年视图查询登记号
            List<String> patientCodes = vocaPatients.stream().map(VocaPatient::getPatientCode).collect(Collectors.toList());
            List<DemonstrationReportObject> hospitalCodeList = viewExamDataMapper.queryHospitalCode(patientCodes);
            Map<String, String> hospitalCodeMap = hospitalCodeList.stream().collect(Collectors.toMap(DemonstrationReportObject::getPatientCode, DemonstrationReportObject::getHospitalCode, (v1, v2) -> v1));
            VocaPatient vocaPatientNew = new VocaPatient();
            for (VocaPatient vocaPatient : vocaPatients) {
                String hospitalCode = hospitalCodeMap.get(vocaPatient.getPatientCode());
                if (StringUtils.isBlank(hospitalCode)){
                    failList.add(vocaPatient);
                    continue;
                }
                Example example = new Example(VocaPatient.class);
                example.createCriteria().andEqualTo("idPatient", vocaPatient.getIdPatient());
                vocaPatientNew.setHospitalCode(hospitalCode);
                vocapatientMapper.updateByExampleSelective(vocaPatientNew, example);
            }
        }

        if (failList.size() != 0){
            // 尝试从最近体检视图查询，登记号
            for (List<VocaPatient> vocaPatients : ListUtil.split(failList, 500)) {
                List<String> patientCodes = vocaPatients.stream().map(VocaPatient::getPatientCode).collect(Collectors.toList());
                List<DemonstrationReportObject> hospitalCodeList = viewExamDataMapper.queryHospitalCode2(patientCodes);
                Map<String, String> hospitalCodeMap = hospitalCodeList.stream().collect(Collectors.toMap(DemonstrationReportObject::getPatientCode, DemonstrationReportObject::getHospitalCode, (v1, v2) -> v1));
                VocaPatient vocaPatientNew = new VocaPatient();
                for (VocaPatient vocaPatient : vocaPatients) {
                    String hospitalCode = hospitalCodeMap.get(vocaPatient.getPatientCode());
                    if (StringUtils.isBlank(hospitalCode)){
                        continue;
                    }
                    Example example = new Example(VocaPatient.class);
                    example.createCriteria().andEqualTo("idPatient", vocaPatient.getIdPatient());
                    vocaPatientNew.setHospitalCode(hospitalCode);
                    vocapatientMapper.updateByExampleSelective(vocaPatientNew, example);
                }
            }
        }
    }

    @Override
    public void syncCalendarData() {
        Example example = new Example(CalendarDataSyncRecord.class);
        example.createCriteria().andEqualTo("success", 0);
        List<CalendarDataSyncRecord> calendarDataSyncRecordList = calendarDataSyncRecordMapper.selectByExample(example);

        for (CalendarDataSyncRecord calendarDataSyncRecord : calendarDataSyncRecordList) {
            try {
                log.info("开始同步历年报告：{}", calendarDataSyncRecord.getFinalExamDate());
                execSyncReportData(calendarDataSyncRecord);
            }catch (Exception e){
                calendarDataSyncRecord.setMessage(ExceptionUtil.stacktraceToString(e));
                calendarDataSyncRecord.setSuccess(2);
            }
            calendarDataSyncRecordMapper.updateByPrimaryKey(calendarDataSyncRecord);
        }
    }

    private boolean inTimeScope() {
        // 20点到凌晨6点，视图可见
        Date date = new Date();
        int hour = cn.hutool.core.date.DateUtil.hour(date, true);
        if (20 <= hour || (0<=hour && hour <= 5)){
            return true;
        }
        return false;
    }

    private void execSyncReportData(CalendarDataSyncRecord calendarDataSyncRecord) {
        long start = System.currentTimeMillis();
        // 查询总审时间已同步的数量

        // 准备体检人员数据
        List<DemonstrationReportObject> demonstrationReportObjects = preparePatientData(calendarDataSyncRecord.getFinalExamDate());

        calendarDataSyncRecord.setOriginalReportNum(demonstrationReportObjects.size());
        calendarDataSyncRecord.setSuccess(1);
        // 循环插入体检人员数据
        int syncedNum = 0;
        List<String> failPatientCode = Lists.newArrayList();
        List<String> failMessage = Lists.newArrayList();
        for (DemonstrationReportObject demonstrationReportObject : demonstrationReportObjects) {
            try {
                importHisPatientResult(demonstrationReportObject);
                syncedNum++;
            } catch (Exception e) {
                e.printStackTrace();
                failPatientCode.add(demonstrationReportObject.getPatientCode());
                failMessage.add(ExceptionUtil.stacktraceToString(e));
                calendarDataSyncRecord.setSuccess(2);
            }
        }
        long cost = (System.currentTimeMillis() - start) / 1000;
        log.info("日期：{}，历年报告同步完成，同步报告数：{}，耗时：{}s",calendarDataSyncRecord.getFinalExamDate(), syncedNum, cost);
        // 记录同步情况
        calendarDataSyncRecord.setFailPatientCodes(JSON.toJSONString(failPatientCode));
        calendarDataSyncRecord.setSyncedReportNum(syncedNum);
        calendarDataSyncRecord.setMessage(JSON.toJSONString(failMessage));
    }

    @Override
    public void syncPhysicalTypeName() {
        Example sysExample = new Example(SysCodeType.class);
        sysExample.createCriteria().andEqualTo("parentTypeCode", "physical:types");
        List<SysCodeType> physicalList = sysCodeTypeMapper.selectByExample(sysExample);
        Map<String, String> physicalNameMap = physicalList.stream().collect(Collectors.toMap(SysCodeType::getTypeName, SysCodeType::getTypeCode, (v1, v2) -> v1));

        List<VocaPatient> patientList = vocapatientMapper.listByPhysicalTypeNameIsNull();
        List<VocaPatient> failList = Lists.newArrayList();
        for (List<VocaPatient> vocaPatients : ListUtil.split(patientList, 500)) {
            // 从历年视图查询登记号
            List<String> patientCodes = vocaPatients.stream().map(VocaPatient::getPatientCode).collect(Collectors.toList());
            List<DemonstrationReportObject> list = viewExamDataMapper.queryHospitalCode(patientCodes);
            Map<String, DemonstrationReportObject> map = list.stream().collect(Collectors.toMap(DemonstrationReportObject::getPatientCode, Function.identity(), (v1, v2) -> v1));
            VocaPatientExtend vocaPatientExtend = new VocaPatientExtend();
            for (VocaPatient vocaPatient : vocaPatients) {
                DemonstrationReportObject obj = map.get(vocaPatient.getPatientCode());
                if (obj == null){
                    failList.add(vocaPatient);
                    continue;
                }
                if (physicalNameMap.containsKey(obj.getPhysicalTypeName())){
                    obj.setPhysicalType(physicalNameMap.get(obj.getPhysicalTypeName()));
                }else {
                    String py = Py.codeOf(obj.getPhysicalTypeName());
                    String type = "physical:types:wuhuer:" + py;
                    // 新体检类型写入字典
                    physicalNameMap.put(obj.getPhysicalTypeName(), type);
                    SysCodeType sysCodeType = new SysCodeType();
                    sysCodeType.setTypeCode(type);
                    sysCodeType.setTypeName(obj.getPhysicalTypeName());
                    sysCodeType.setDisplayOrder("99");
                    sysCodeType.setBriefCode(py);
                    sysCodeType.setIsState("1");
                    sysCodeType.setIdOperate(1);
                    sysCodeType.setOperateName("管理员");
                    sysCodeType.setOperateTime(cn.hutool.core.date.DateUtil.format(new Date(), "yyyy-MM-dd HH:mm:ss"));
                    sysCodeType.setTypeLevel(2);
                    sysCodeType.setParentTypeCode("physical:types");
                    sysCodeTypeMapper.insertSelective(sysCodeType);

                    obj.setPhysicalType(type);
                }
                Example example = new Example(VocaPatientExtend.class);
                example.createCriteria().andEqualTo("idPatient", vocaPatient.getIdPatient());
                vocaPatientExtend.setPatientTypeName(obj.getPatientTypeName());
                vocaPatientExtend.setPhysicalTypeName(obj.getPhysicalTypeName());
                vocaPatientExtend.setPhysicalTypes(obj.getPhysicalType());
                vocaPatientExtendMapper.updateByExampleSelective(vocaPatientExtend, example);
            }
        }

        if (failList.size() != 0){
            // 尝试从最近体检视图查询，登记号
            for (List<VocaPatient> vocaPatients : ListUtil.split(failList, 500)) {
                List<String> patientCodes = vocaPatients.stream().map(VocaPatient::getPatientCode).collect(Collectors.toList());
                List<DemonstrationReportObject> list = viewExamDataMapper.queryHospitalCode2(patientCodes);
                Map<String, DemonstrationReportObject> map = list.stream().collect(Collectors.toMap(DemonstrationReportObject::getPatientCode, Function.identity(), (v1, v2) -> v1));
                VocaPatientExtend vocaPatientExtend = new VocaPatientExtend();
                for (VocaPatient vocaPatient : vocaPatients) {
                    DemonstrationReportObject obj = map.get(vocaPatient.getPatientCode());
                    if (obj == null){
                        continue;
                    }
                    if (physicalNameMap.containsKey(obj.getPhysicalTypeName())){
                        obj.setPhysicalType(physicalNameMap.get(obj.getPhysicalTypeName()));
                    }else {
                        String py = Py.codeOf(obj.getPhysicalTypeName());
                        String type = "physical:types:wuhuer:" + py;
                        // 新体检类型写入字典
                        physicalNameMap.put(obj.getPhysicalTypeName(), type);
                        SysCodeType sysCodeType = new SysCodeType();
                        sysCodeType.setTypeCode(type);
                        sysCodeType.setTypeName(obj.getPhysicalTypeName());
                        sysCodeType.setDisplayOrder("99");
                        sysCodeType.setBriefCode(py);
                        sysCodeType.setIsState("1");
                        sysCodeType.setIdOperate(1);
                        sysCodeType.setOperateName("管理员");
                        sysCodeType.setOperateTime(cn.hutool.core.date.DateUtil.format(new Date(), "yyyy-MM-dd HH:mm:ss"));
                        sysCodeType.setTypeLevel(2);
                        sysCodeType.setParentTypeCode("physical:types");
                        sysCodeTypeMapper.insertSelective(sysCodeType);

                        obj.setPhysicalType(type);
                    }
                    Example example = new Example(VocaPatientExtend.class);
                    example.createCriteria().andEqualTo("idPatient", vocaPatient.getIdPatient());
                    vocaPatientExtend.setPatientTypeName(obj.getPatientTypeName());
                    vocaPatientExtend.setPhysicalTypeName(obj.getPhysicalTypeName());
                    vocaPatientExtend.setPhysicalTypes(obj.getPhysicalType());
                    vocaPatientExtendMapper.updateByExampleSelective(vocaPatientExtend, example);
                }
            }
        }
    }

    @Override
    public void syncPhone() {
        List<VocaPatient> patientList = vocapatientMapper.listByPhysicalTypeNameIsNull();
        List<VocaPatient> failList = Lists.newArrayList();
        for (List<VocaPatient> vocaPatients : ListUtil.split(patientList, 500)) {
            // 尝试从最近体检视图查询
            List<String> patientCodes = vocaPatients.stream().map(VocaPatient::getPatientCode).collect(Collectors.toList());
            List<DemonstrationReportObject> hospitalCodeList = viewExamDataMapper.queryHospitalCode2(patientCodes);
            Map<String, DemonstrationReportObject> map = hospitalCodeList.stream().collect(Collectors.toMap(DemonstrationReportObject::getPatientCode, Function.identity(), (v1, v2) -> v1));
            VocaPatient vocaPatientNew = new VocaPatient();
            for (VocaPatient vocaPatient : vocaPatients) {
                DemonstrationReportObject obj = map.get(vocaPatient.getPatientCode());
                if (obj == null){
                    failList.add(vocaPatient);
                    continue;
                }
                Example example = new Example(VocaPatient.class);
                example.createCriteria().andEqualTo("idPatient", vocaPatient.getIdPatient());
                vocaPatientNew.setPatientCode(vocaPatient.getPatientCode());
                vocaPatientNew.setPhone(obj.getPatientPhone());
                vocaPatientNew.setFirstAssignmentTime(obj.getFirstAssignmentTime());
                vocaPatientNew.setFirstRegisterTime(obj.getFirstRegisterTime());
                vocapatientMapper.updateByExampleSelective(vocaPatientNew, example);
            }
        }

        if (failList.size() != 0){
            // 从历年视图查询
            for (List<VocaPatient> vocaPatients : ListUtil.split(failList, 500)) {
                List<String> patientCodes = vocaPatients.stream().map(VocaPatient::getPatientCode).collect(Collectors.toList());
                List<DemonstrationReportObject> hospitalCodeList = viewExamDataMapper.queryHospitalCode(patientCodes);
                Map<String, DemonstrationReportObject> map = hospitalCodeList.stream().collect(Collectors.toMap(DemonstrationReportObject::getPatientCode, Function.identity(), (v1, v2) -> v1));
                VocaPatient vocaPatientNew = new VocaPatient();
                for (VocaPatient vocaPatient : vocaPatients) {
                    DemonstrationReportObject obj = map.get(vocaPatient.getPatientCode());
                    if (obj == null){
                        continue;
                    }
                    Example example = new Example(VocaPatient.class);
                    example.createCriteria().andEqualTo("idPatient", vocaPatient.getIdPatient());
                    vocaPatientNew.setPatientCode(vocaPatient.getPatientCode());
                    vocaPatientNew.setPhone(obj.getPatientPhone());
                    vocaPatientNew.setFirstAssignmentTime(obj.getFirstAssignmentTime());
                    vocaPatientNew.setFirstRegisterTime(obj.getFirstRegisterTime());
                    vocapatientMapper.updateByExampleSelective(vocaPatientNew, example);
                }
            }
        }
    }

    @Override
    public void syncRejectStatus(int day) {
        // 最近20天已完成初检或者终检的报告
        Example example = new Example(VocaPatient.class);
        DateTime beforeDateTime = cn.hutool.core.date.DateUtil.offset(new Date(), DateField.DAY_OF_YEAR, -day);
        String beforeDate = cn.hutool.core.date.DateUtil.format(beforeDateTime, "yyyyMMdd");
        DateTime toDay = new DateTime();
        String toDayDate = cn.hutool.core.date.DateUtil.format(toDay, "yyyyMMdd");
        example.createCriteria()
                .andEqualTo("isCalendarData", 0)
                .andGreaterThanOrEqualTo("operateTime", beforeDate)
                .andLessThanOrEqualTo("operateTime", toDayDate)
                .andGreaterThanOrEqualTo("isState", "5");

        List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(example);

        for (VocaPatient vocaPatient : vocaPatients) {
            // 查询报告状态
            ReportStatusInfoVO reportStatusInfoVO = viewExamDataMapper.selectReportStatus(vocaPatient.getPatientCode());
            if (reportStatusInfoVO == null) {
                log.error("体检编号：{}，没有报告状态信息",vocaPatient.getPatientCode());
                continue;
            }
            if (!StrUtil.equals(reportStatusInfoVO.getDepartmentStatus(), "1")){
                // 取消到分科
                log.info("{}: 退回分科未完成", vocaPatient.getPatientCode());
                vocaPatient.setFinalJudgmentTime("");
                vocaPatient.setFinalJudgmentName("");
                vocaPatient.setFinalExamTime("");
                vocaPatient.setFinalExamName("");
                vocaPatient.setIsState("4");// 分科未完成
                vocapatientMapper.updateByPrimaryKey(vocaPatient);
                continue;
            }
            if (StrUtil.equals(vocaPatient.getIsState(), "6") &&
                    !StrUtil.equals(reportStatusInfoVO.getFirstCheckStatus(), "1")){
                // 取消到初检
                log.info("{}: 退回待初检", vocaPatient.getPatientCode());
                vocaPatient.setFinalJudgmentTime("");
                vocaPatient.setFinalJudgmentName("");
                vocaPatient.setFinalExamTime("");
                vocaPatient.setFinalExamName("");
                vocaPatient.setIsState("5");// 待初检
                vocapatientMapper.updateByPrimaryKey(vocaPatient);
                continue;
            }
            if (StrUtil.equals(vocaPatient.getIsState(), "8") &&
                    !StrUtil.equals(reportStatusInfoVO.getFinalCheckStatus(), "1")){
                // 取消到待终审
                log.info("{}: 退回待终审", vocaPatient.getPatientCode());
                vocaPatient.setFinalJudgmentTime("");
                vocaPatient.setFinalJudgmentName("");
                vocaPatient.setIsState("6");// 待终审
                vocapatientMapper.updateByPrimaryKey(vocaPatient);
                Example example1 = new Example(VocaPatientExtend.class);
                example1.createCriteria().andEqualTo("idPatient", vocaPatient.getIdPatient());
                List<VocaPatientExtend> vocaPatientExtends = vocaPatientExtendMapper.selectByExample(example1);
                if (CollectionUtil.isNotEmpty(vocaPatientExtends)){
                    List<DemonstrationReportObject> demonstrationReportObjects = viewExamDataMapper.selectPatientsByCodes(Lists.newArrayList(vocaPatient.getPatientCode()));
                    if (CollectionUtil.isEmpty(demonstrationReportObjects)){
                        continue;
                    }
                    DemonstrationReportObject demonstrationReportObject = demonstrationReportObjects.get(0);
                    VocaPatientExtend vocaPatientExtend = vocaPatientExtends.get(0);
                    vocaPatientExtend.setRefuseReason(demonstrationReportObject.getFinalRejectReason());
                    vocaPatientExtend.setNameRefuse(demonstrationReportObject.getFinalRejectDoctor());
                    vocaPatientExtendMapper.updateByPrimaryKeySelective(vocaPatientExtend);
                }
            }

        }
    }

    @Override
    public void syncCalendarDataPatientCode(String patientCode, String date) {
        // 准备体检人员数据
        // 查询体检人员数据
        int limit = 10;
        List<DemonstrationReportObject> demonstrationReportObjects = viewExamDataMapper.selectByFinalExamTime(date, patientCode);
        if (null == demonstrationReportObjects || demonstrationReportObjects.isEmpty()) {
            log.info("patientCode:{}，date：{}，无记录", patientCode, date);
            return ;
        }

        // 准备体检人员体检数据
        demonstrationReportObjects = preparePatientData(demonstrationReportObjects);
        log.info("patientCode:{}，date：{}，数量：{}", patientCode, date,demonstrationReportObjects.size());

        // 循环插入体检人员数据
        int syncedNum = 0;
        for (DemonstrationReportObject demonstrationReportObject : demonstrationReportObjects) {
            try {
                importHisPatientResult(demonstrationReportObject);
                syncedNum++;
            } catch (InterruptedException e) {
                e.printStackTrace();
            } finally {
//                writeFileToLocal(demonstrationReportObject);
            }
        }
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

    @Transactional(rollbackFor = Exception.class)
    public VocaPatient importPatientResult(PatientInfoRequest patientInfoRequest) throws InterruptedException {

        VocaPatient vocapatient = null;
        if (Objects.isNull(patientInfoRequest) || Strings.isBlank(patientInfoRequest.getPatientCode())) {
            return vocapatient;
        }

        long start = System.currentTimeMillis();
        // 查询体检人员是否已存在
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientThirdCode", patientInfoRequest.getPatientCode());
        VocaPatient vocapatientOld = vocapatientMapper.selectOneByExample(example);
        if (null != vocapatientOld) {
            try {
                //判断检查项的个数
                Example example1 = new Example(VocaPatientExamItem.class);
                example1.createCriteria().andEqualTo("idPatient", vocapatientOld.getIdPatient());
                List<VocaPatientExamItem> vocaPatientExamItems = vocaPatientExamItemMapper.selectByExample(example1);
                int oldCount = vocaPatientExamItems.size();
                log.info("体检编号【" + vocapatientOld.getPatientCode() + "】原检查项个数：" + oldCount);
                int newCount = 0;
                List<DeptInfoRequest> deptInfos = patientInfoRequest.getDeptInfos();
                for (DeptInfoRequest deptInfo : deptInfos) {
                    List<FeeItemInfoRequest> feeItemInfos = deptInfo.getFeeItemInfos();
                    for (FeeItemInfoRequest feeItemInfo : feeItemInfos) {
                        List<ExamItemInfoRequest> examItemInfos = feeItemInfo.getExamItemInfos();
                        if (CollectionUtils.isEmpty(examItemInfos)) {
                            continue;
                        }
                        newCount += examItemInfos.size();
                    }
                }
                log.info("体检编号【" + vocapatientOld.getPatientCode() + "】现检查项个数：" + newCount);
                if (newCount != oldCount && Integer.parseInt(vocapatientOld.getIsState()) <= 5 ) {
                    //删除老数据，重新插入
                    resetPatientConclusionInfo(vocapatientOld.getPatientCode());
                } else {
                    return vocapatientOld;
                }
            } catch (Exception e) {
                log.error("体检编号【" + vocapatientOld.getPatientCode() + "】校验异常：" + JSON.toJSONString(e));
                e.printStackTrace();
                return vocapatientOld;
            }
        }

        Operate operate = new Operate();
        operate.setIdOperate(operateId);
        operate.setOperateName(operateName);
        ThreadLocalUtil.setOperate(operate);

        // 身份信息入录
        vocapatient = savePatientInfo(patientInfoRequest);
        log.info("体检编号【" + vocapatient.getPatientCode() + "】人员信息：" + JSON.toJSONString(vocapatient));

        // 科室、检查项入录
        Set<Integer> departIds = saveDepartInfo(vocapatient.getIdPatient(), patientInfoRequest);
        log.info("科室数量：{}", departIds.size());

        //插入结论信息
        insertConclusions(vocapatient.getIdPatient(), patientInfoRequest);

        // 更新体检人报告状态
        VocaPatient newVocapatient = new VocaPatient();
        newVocapatient.setIdPatient(vocapatient.getIdPatient());
        newVocapatient.setCanPushReport(PushReportStatusEnum.ENTERED.getStatus());
        newVocapatient.setPatientCode(vocapatient.getPatientThirdCode());

        if (CollUtil.isNotEmpty(patientInfoRequest.getConclusionAndSuggest())) {
            newVocapatient.setIsState("5");
        }
        vocapatientMapper.updateByPrimaryKeySelective(newVocapatient);

        long end = System.currentTimeMillis();
        log.info("身份信息入录耗时：{}秒", (end - start) / 1000);
        try {
            redisUtil.hset(VERIFY_ITEM, patientInfoRequest.getPatientCode(), com.alibaba.fastjson.JSONObject.toJSONString(patientInfoRequest), EXPIRE_TIME);
        } catch (Exception e) {
            log.error("{}报告数据缓存失败", patientInfoRequest.getPatientCode());
        }

        return vocapatient;
    }


    @Transactional(rollbackFor = Exception.class)
    public VocaPatient savePatientInfo(PatientInfoRequest patientInfoRequest){
        if (Strings.isBlank(patientInfoRequest.getPatientName())) {
            throw new MyBusinessException(-1, "体检人姓名不能为空");
        }
        if (Strings.isBlank(patientInfoRequest.getPatientCode())) {
            throw new MyBusinessException(-1, "体检人编号不能为空");
        }
        if (Strings.isBlank(patientInfoRequest.getAge())) {
            throw new MyBusinessException(-1, "体检人年龄不能为空");
        }
        if (!NumberUtil.isNumber(patientInfoRequest.getAge())) {
            throw new MyBusinessException(-1, "体检人年龄不能为非数字");
        }
        if (StrUtil.isBlank(patientInfoRequest.getGender())) {
            throw new MyBusinessException(-1, "体检人性别不能为空");
        }
        DateTime birthDate = cn.hutool.core.date.DateUtil.offset(new Date(), DateField.YEAR, Integer.valueOf("-" + patientInfoRequest.getAge()));
        String birthDateStr = cn.hutool.core.date.DateUtil.format(birthDate, "yyyy-MM-dd");

        VocaPatient vocapatient = new VocaPatient();
        VocaPatientExtend vocaPatientExtend = new VocaPatientExtend();

        vocapatient.setPatientName(patientInfoRequest.getPatientName());
        vocapatient.setPatientCode(patientInfoRequest.getPatientCode());
        vocapatient.setSex(patientInfoRequest.getGender());
        vocapatient.setBirthday(birthDateStr);
        vocapatient.setMarriage(patientInfoRequest.getMarried());
        vocapatient.setPhone(patientInfoRequest.getPhone());
        vocapatient.setAge(Integer.valueOf(patientInfoRequest.getAge()));
        vocapatient.setCardType(patientInfoRequest.getCardType());
        vocapatient.setIdentityCard(Strings.isBlank(patientInfoRequest.getIdCard()) ? "铜仁人民xxx" : patientInfoRequest.getIdCard());
        vocapatient.setBriefCode(Py.codeOf(vocapatient.getPatientName()));
        vocapatient.setIsState("5");
        vocapatient.setCreateTime(DateUtil.dateToString4(new Date()));
        vocapatient.setIdOperate(operateId);
        vocapatient.setOperateName(operateName);
        vocapatient.setOperateTime(DateUtil.dateToString4(new Date()));
        vocapatient.setIsReset(0);
        vocapatient.setStandardizeStatus(1);
        vocapatient.setPatientThirdCode(patientInfoRequest.getPatientCode());
        vocapatient.setThirdUniquePatientNumber(patientInfoRequest.getThirdUniquePatientNumber());
        vocapatient.setRegisterTime(patientInfoRequest.getRegisterTime());
        vocapatient.setFinalExamTime(patientInfoRequest.getRegisterTime());
        vocapatient.setIdPatientLevel(1);
        vocapatient.setIsCalendarData(0);
        vocapatient.setGeneratePriority(0);
        vocapatient.setStartFinalExamTime(null);
        int insert = vocapatientMapper.insertWithId(vocapatient);
        if (insert <= 0) {
            log.error("身份信息入录失败，vocapatient:{}", vocapatient);
            throw new RuntimeException("身份信息入录失败");
        }
        vocaPatientExtend.setIdPatient(vocapatient.getIdPatient());
        vocaPatientExtend.setIdOperate(operateId);
        vocaPatientExtend.setOperateName(operateName);
        vocaPatientExtend.setOperateTime(DateUtil.dateToString4(new Date()));
        vocaPatientExtend.setPhysicalTypes(patientInfoRequest.getPhysicalTypes());
        String physicalType = null;
        String physicalTypeName = null;
        if (Strings.isNotBlank(patientInfoRequest.getPhysicalTypes())) {
            switch (patientInfoRequest.getPhysicalTypes()) {
                case "A":
                    physicalType = "physical:types:A";
                    physicalTypeName = "健康检";
                    break;
                case "B":
                    physicalType = "physical:types:B";
                    physicalTypeName = "入职检";
                    break;
                case "C":
                    physicalType = "physical:types:C";
                    physicalTypeName = "职业检";
                    break;
                case "D":
                    physicalType = "physical:types:D";
                    physicalTypeName = "婚期专项检";
                    break;
                case "E":
                    physicalType = "physical:types:E";
                    physicalTypeName = "孕前专项检";
                    break;
                default:
                    physicalType = "physical:types:A";
                    physicalTypeName = "健康检";
            }
        }
        vocaPatientExtend.setPhysicalTypes(physicalType);
        vocaPatientExtend.setPhysicalTypeName(physicalTypeName);
        int insertExtend = vocaPatientExtendMapper.insertSelective(vocaPatientExtend);
        if (insertExtend <= 0) {
            log.error("身份信息扩展入录失败，vocaPatientExtend:{}", vocaPatientExtend);
            throw new RuntimeException("身份信息扩展入录失败");
        }
        return vocapatient;
    }

    @Transactional(rollbackFor = Exception.class)
    public Set<Integer> saveDepartInfo(Integer idPatient, PatientInfoRequest patientInfoRequest) throws InterruptedException {
        Set<Integer> passDepart = new HashSet<>();
        List<DeptInfoRequest> deptInfos = patientInfoRequest.getDeptInfos();
        // 对重复科室进行收费项合并
//        hospitalDepartmentList = repeatDepartMerge(hospitalDepartmentList);

        CountDownLatch countDownLatch = new CountDownLatch(deptInfos.size());
        for (DeptInfoRequest deptInfoRequest : deptInfos) {
            if (StrUtil.isBlank(deptInfoRequest.getDeptId())) {
                throw new MyBusinessException(-1, "科室id不能为空");
            }
            if (StrUtil.isBlank(deptInfoRequest.getDeptName())) {
                throw new MyBusinessException(-1, "科室名称不能为空");
            }
            threadPoolTaskExecutor.submit(() -> {
                try{
                    String departmentName = deptInfoRequest.getDeptName();
                    String departmentSummary = deptInfoRequest.getSummary();
                    // 找到合适的科室
                    Example example = new Example(DictDepart.class);
                    example.createCriteria().andEqualTo("departName", departmentName);
                    DictDepart dictDepartOld = dictdepartMapper.selectOneByExample(example);

                    if (dictDepartOld == null) {
                        log.error("科室关联信息不存在: {},开始新增", departmentName);
                        // 新增科室
                        DictDepart dictdepart = new DictDepart();
                        dictdepart.setIsState("1");
                        dictdepart.setDepartType(deptInfoRequest.getDepartType());
                        dictdepart.setDepartName(departmentName);
                        dictdepart.setBriefCode(Py.codeOf(dictdepart.getDepartName()));
                        dictdepart.setIdOperate(operateId);
                        dictdepart.setOperateName(operateName);
                        dictdepart.setOperateTime(DateUtil8.getNowTime_EN());
                        dictdepart.setIsShow(1);
                        dictdepart.setThirdIdDepart(deptInfoRequest.getDeptCode());
                        dictdepart.setNote(deptInfoRequest.getNote());
                        dictdepartMapper.insertSelective(dictdepart);
                        log.info("科室新增成功: {}", departmentName);
                    } else if (dictDepartOld.getThirdIdDepart() == null){
                        log.error("科室关联第三方科室id信息不存在: {},开始更新", departmentName);
                        // 更新科室
                        DictDepart dictdepart = new DictDepart();
                        dictdepart.setIdDepart(dictDepartOld.getIdDepart());
                        dictdepart.setThirdIdDepart(deptInfoRequest.getDeptCode());
                        dictdepart.setNote(deptInfoRequest.getNote());
                        int i = dictdepartMapper.updateByPrimaryKeySelective(dictdepart);
                        log.info("结果：{}，科室关联第三方科室id更新成功: {}", i,departmentName);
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
                    vocapatientdepart.setSummary(departmentSummary);
                    vocapatientdepart.setSummaryTime(deptInfoRequest.getSummaryTime());
                    vocapatientdepart.setOperateTime(DateUtil8.getNowTime_EN());
                    vocapatientdepart.setIdOperate(operateId);
                    vocapatientdepart.setOperateName(operateName);
                    vocapatientdepart.setThirdIdDepart(deptInfoRequest.getDeptCode());
                    vocapatientdepart.setNote(deptInfoRequest.getNote());
                    int departInsert = vocaPatientDepartMapper.insertSelective(vocapatientdepart);
                    if (departInsert != 1) {
                        log.error("科室信息录入失败: {}", departmentName);
                        return;
                    }
                    //开始录入收费项
                    saveFeeItemInfo(idPatient, dictdepart.getIdDepart(), deptInfoRequest.getFeeItemInfos(), deptInfoRequest);
                }catch (Exception e) {
                    e.printStackTrace();
                    log.error("科室录入异常：{}",e.getMessage());
                } finally {
                    countDownLatch.countDown();
                }
            });
        }
        countDownLatch.await();
        return passDepart;
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveFeeItemInfo(Integer idPatient, Integer departId
            , List<FeeItemInfoRequest> feeItemInfoRequests
            , DeptInfoRequest deptInfoRequest) {
        Set<DictFeeItem> passDictFeeItem = new HashSet<>();
        if (CollUtil.isEmpty(feeItemInfoRequests)) {
            return;
        }
        for (FeeItemInfoRequest feeItemInfoRequest : feeItemInfoRequests) {
            if (StrUtil.isBlank(feeItemInfoRequest.getFeeItemId())) {
                throw new MyBusinessException(-1, "收费项id不能为空");
            }
            if (StrUtil.isBlank(feeItemInfoRequest.getFeeItemName())) {
                throw new MyBusinessException(-1, "收费项名称不能为空");
            }
            DictFeeItem dictfeeitem = null;
            // 查询字典收费项
            Example example = new Example(DictFeeItem.class);
            example.createCriteria().andEqualTo("idDepart",departId)
                    .andEqualTo("feeItemName", feeItemInfoRequest.getFeeItemName());
            DictFeeItem dictfeeitemOld = dictFeeItemMapper.selectOneByExample(example);
            if (dictfeeitemOld != null) {
                passDictFeeItem.add(dictfeeitemOld);
                dictfeeitem = dictfeeitemOld;
            } else {
                // 新增字典收费项
                dictfeeitem = new DictFeeItem();
                dictfeeitem.setIsState(feeItemInfoRequest.getIsState());
                dictfeeitem.setFeeItemName(feeItemInfoRequest.getFeeItemName());
                dictfeeitem.setBriefCode(Py.codeOf(feeItemInfoRequest.getFeeItemName()));
                dictfeeitem.setIdOperate(operateId);
                dictfeeitem.setOperateName(operateName);
                dictfeeitem.setIdDepart(departId);
                dictfeeitem.setOperateTime(DateUtil8.getNowTime_EN());
                dictfeeitem.setPrice(new BigDecimal(1.0));
                dictfeeitem.setLimitDiscount("0");
                dictfeeitem.setIsConsum("0");
                int i = dictFeeItemMapper.insertSelective(dictfeeitem);
                log.info("字典收费项:{},新增结果：{}",feeItemInfoRequest.getFeeItemName(), i);
                // 查询字典收费项
                Example example1 = new Example(DictFeeItem.class);
                example1.createCriteria().andEqualTo("idDepart",departId).andEqualTo("feeItemName", feeItemInfoRequest.getFeeItemName());
                DictFeeItem dictfeeitemNew = dictFeeItemMapper.selectOneByExample(example1);
                passDictFeeItem.add(dictfeeitemNew);
                dictfeeitem = dictfeeitemNew;
            }
            VocaPatientFeeItem vocapatientfeeitem = new VocaPatientFeeItem();
            vocapatientfeeitem.setIdPatient(idPatient);
            vocapatientfeeitem.setIdFeeItem(dictfeeitem.getIdFeeItem());
            vocapatientfeeitem.setFeeItemName(dictfeeitem.getFeeItemName());
            vocapatientfeeitem.setPrice(dictfeeitem.getPrice());
            vocapatientfeeitem.setFactprice(dictfeeitem.getPrice());
            vocapatientfeeitem.setIsSuitType("3");
            vocapatientfeeitem.setIsFeeType("0");
            vocapatientfeeitem.setIsDataFrom("0");
            vocapatientfeeitem.setIsRegister("1");
            vocapatientfeeitem.setIsFeeState("1");
            vocapatientfeeitem.setOperateTime(DateUtil8.getNowTime_EN());
            vocapatientfeeitem.setIsExamine("1");
            vocapatientfeeitem.setIsConsum("0");
            vocapatientfeeitem.setIdDepart(dictfeeitem.getIdDepart());

            Example example1 = new Example(VocaPatientFeeItem.class);
            example1.createCriteria().andEqualTo("idPatient", idPatient).andEqualTo("idFeeItem", dictfeeitem.getIdFeeItem());
            List<VocaPatientFeeItem> vocapatientfeeitems = vocaPatientFeeItemMapper.selectByExample(example1);
            if (vocapatientfeeitems.size() > 0) {
                continue;
            }
            int i = 0;
            try {
                i = vocaPatientFeeItemMapper.insertSelective(vocapatientfeeitem);
            } catch (Exception e) {
                log.error("异常：{} 收费项信息录入失败: {}",e.getMessage(), vocapatientfeeitem.getFeeItemName());
            }
            if (i != 1) {
                log.error("收费项信息录入失败: {}", vocapatientfeeitem.getFeeItemName());
            } else {
                log.info("收费项信息录入成功: {}", vocapatientfeeitem.getFeeItemName());
            }
            // 检查项录入
            saveExamItemInfo(idPatient,dictfeeitem, feeItemInfoRequest.getExamItemInfos(), deptInfoRequest);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveExamItemInfo(Integer idPatient, DictFeeItem dictfeeitem, List<ExamItemInfoRequest> examItemInfoRequestList, DeptInfoRequest deptInfoRequest) {
        if (CollUtil.isEmpty(examItemInfoRequestList)) {
            return;
        }
        for (ExamItemInfoRequest examItemInfoRequest : examItemInfoRequestList) {
            if (StrUtil.isBlank(examItemInfoRequest.getExamItemId())) {
                throw new MyBusinessException(-1, "检查项id不能为空");
            }
            if (StrUtil.isBlank(examItemInfoRequest.getExamItemName())) {
                throw new MyBusinessException(-1, "检查项名称不能为空");
            }
            // 保存检查项
            Example example = new Example(DictExamItem.class);
            example.createCriteria().andEqualTo("idDepart",dictfeeitem.getIdDepart())
                    .andEqualTo("examItemName", examItemInfoRequest.getExamItemName());
            List<DictExamItem> dictExamItemList = dictExamItemMapper.selectByExample(example);
            if (dictExamItemList.size() == 0) {
                log.error("检查项信息不存在: {}，尝试插入字典检查信息", examItemInfoRequest.getExamItemName());
                DictExamItem dictExamItem = new DictExamItem();
                dictExamItem.setExamItemName(examItemInfoRequest.getExamItemName());
                dictExamItem.setBriefCode(Py.codeOf(examItemInfoRequest.getExamItemName()));
                dictExamItem.setIsState("1");
                dictExamItem.setIdOperate(operateId);
                dictExamItem.setOperateName(operateName);
                dictExamItem.setOperateTime(DateUtil8.getNowTime_EN());
                dictExamItem.setIdDepart(dictfeeitem.getIdDepart());
                // 检查项类型判断 这里如果检查项的值为纯数字那么设置为计算型检查项，否则设置为录入型检查项
                // 1为录入型 2为计算型结果 3 为体征型结果
                if (NumberUtil.isNumber(examItemInfoRequest.getExamItemValue())) {
                    dictExamItem.setValuetype("2");
                } else {
                    dictExamItem.setValuetype("1");
                }
                int i = dictExamItemMapper.insertSelective(dictExamItem);
                if (i != 1) {
                    log.error("检查项信息录入失败: {}", examItemInfoRequest.getExamItemName());
                } else {
                    log.info("检查项信息录入成功: {}", examItemInfoRequest.getExamItemName());
                }
                if (i != 1 || dictExamItem.getIdExamItem() == null) {
                    throw new MyBusinessException(-1, "检查项字典新增失败或未返回主键：" + dictExamItem.getExamItemName());
                }
                // 使用本次插入返回的主键，避免同科室同名旧项抢占收费映射。
                dictExamItemList = Collections.singletonList(dictExamItem);

                // 插入检查项、收费项关联表
                DictFeeExam dictfeeExam = new DictFeeExam();
                dictfeeExam.setIdFeeItem(dictfeeitem.getIdFeeItem());
                dictfeeExam.setIdExamItem(dictExamItemList.get(0).getIdExamItem());
                dictfeeExam.setOperateTime(DateUtil8.getNowTime_EN());
                dictfeeExam.setIdOperate(operateId);
                dictfeeExam.setOperateName(operateName);

                Example example2 = new Example(DictFeeExam.class);
                example2.createCriteria().andEqualTo("idFeeItem", dictfeeitem.getIdFeeItem())
                        .andEqualTo("idExamItem", dictExamItemList.get(0).getIdExamItem());
                DictFeeExam dictfeeExam1 = dictFeeExamMapper.selectOneByExample(example2);
                if (dictfeeExam1 == null) {
                    int i1 = dictFeeExamMapper.insertSelective(dictfeeExam);
                    if (i1 != 1) {
                        log.error("检查项、收费项关联信息录入失败: {}", examItemInfoRequest.getExamItemName());
                    } else {
                        log.info("检查项、收费项关联信息录入成功: {}", examItemInfoRequest.getExamItemName());
                    }
                }

            } else {
                // 插入检查项、收费项关联表
                DictFeeExam dictfeeExam = new DictFeeExam();
                dictfeeExam.setIdFeeItem(dictfeeitem.getIdFeeItem());
                dictfeeExam.setIdExamItem(dictExamItemList.get(0).getIdExamItem());
                dictfeeExam.setOperateTime(DateUtil8.getNowTime_EN());
                dictfeeExam.setIdOperate(operateId);
                dictfeeExam.setOperateName(operateName);

                Example example1 = new Example(DictFeeExam.class);
                example1.createCriteria().andEqualTo("idFeeItem", dictfeeitem.getIdFeeItem())
                        .andEqualTo("idExamItem", dictExamItemList.get(0).getIdExamItem());
                DictFeeExam dictfeeExam1 = dictFeeExamMapper.selectOneByExample(example1);
                if (dictfeeExam1 == null) {
                    int i1 = dictFeeExamMapper.insertSelective(dictfeeExam);
                    if (i1 != 1) {
                        log.error("检查项、收费项关联信息录入失败: {}", examItemInfoRequest.getExamItemName());
                    } else {
                        log.info("检查项、收费项关联信息录入成功: {}", examItemInfoRequest.getExamItemName());
                    }
                }
            }
            DictExamItem dictexamitem = dictExamItemList.get(0);

            VocaPatientExamItem vocapatientexamitem = new VocaPatientExamItem();
            vocapatientexamitem.setIdPatient(idPatient);
            vocapatientexamitem.setIdExamItem(dictexamitem.getIdExamItem());
            vocapatientexamitem.setIdDepart(dictfeeitem.getIdDepart());
            vocapatientexamitem.setOperateTime(DateUtil8.getNowTime_EN());
            vocapatientexamitem.setExamItemName(examItemInfoRequest.getExamItemName());
            vocapatientexamitem.setExamItemValue(examItemInfoRequest.getExamItemValue());
            vocapatientexamitem.setFeeItemName(dictfeeitem.getFeeItemName());
            vocapatientexamitem.setRangeValue(examItemInfoRequest.getRangeValue());
            vocapatientexamitem.setUnit(examItemInfoRequest.getUnit());
            vocapatientexamitem.setLisTag(examItemInfoRequest.getExamItemLisTag());
            if (StrUtil.isNotBlank(examItemInfoRequest.getExamItemLisTag()) && (("↑").equals(examItemInfoRequest.getExamItemLisTag())
                    || ("↓").equals(examItemInfoRequest.getExamItemLisTag())
                    || examItemInfoRequest.getExamItemLisTag().contains("阳性"))) {
                vocapatientexamitem.setIdSevereLevel(3);
            }

            // 查询业务收费项id
            Example example1 = new Example(VocaPatientFeeItem.class);
            example1.createCriteria().andEqualTo("idPatient", idPatient).andEqualTo("feeItemName", dictfeeitem.getFeeItemName());
            List<VocaPatientFeeItem> vocapatientfeeitems = vocaPatientFeeItemMapper.selectByExample(example1);
            if (CollUtil.isNotEmpty(vocapatientfeeitems)) {
                vocapatientexamitem.setIdPatientFeeItem(vocapatientfeeitems.get(0).getIdPatientFeeItem());
            }
            int i = vocaPatientExamItemMapper.insertSelective(vocapatientexamitem);
            if (i != 1) {
                log.error("检查项信息录入失败: {}", examItemInfoRequest.getExamItemName());
            } else {
                log.info("检查项信息录入成功: {}", examItemInfoRequest.getExamItemName());
            }
            // 查询检查项id
            Integer idPatientExamItem = null;
            Example example2 = new Example(VocaPatientExamItem.class);
            example2.createCriteria().andEqualTo("idPatient", idPatient).andEqualTo("idExamItem", dictexamitem.getIdExamItem());
            List<VocaPatientExamItem> vocapatientexamitems = vocaPatientExamItemMapper.selectByExample(example2);
            if (CollUtil.isNotEmpty(vocapatientexamitems)) {
                idPatientExamItem = vocapatientexamitems.get(0).getIdPatientExamItem();
            }
            if (null == idPatientExamItem) {
                log.error("检查项信息录入失败: {}", examItemInfoRequest.getExamItemName());
                continue;
            }
            // 如果属于pacs科室
            if ("PACS".equalsIgnoreCase(deptInfoRequest.getDepartType())) {
                VocaPatientExamItemSign vocapatientexamitemsign = new VocaPatientExamItemSign();
                vocapatientexamitemsign.setIdPatient(idPatient);
                vocapatientexamitemsign.setIdPatientExamItem(idPatientExamItem);
                vocapatientexamitemsign.setExamItemSignName(examItemInfoRequest.getExamItemName());
                vocapatientexamitemsign.setSignValue(examItemInfoRequest.getExamItemValue());
                vocapatientexamitemsign.setIdSevereLevel(0);
                vocapatientexamitemsign.setOperateTime(DateUtil8.getNowTime_EN());
                vocaPatientExamItemSignMapper.insertSelective(vocapatientexamitemsign);
            }
            //遍历 uploadedFileList
            List<ExamItemCheckUrl> examItemCheckUrls = examItemInfoRequest.getExamItemCheckUrls();
            if (CollUtil.isEmpty(examItemCheckUrls)) {
                continue;
            }
            for (ExamItemCheckUrl checkUrlItem : examItemCheckUrls) {
                if (StrUtil.isBlank(checkUrlItem.getExamCheckFileUrl())) {
                    continue;
                }
                VocaPatientExamItemPicture examitemPicture = new VocaPatientExamItemPicture();
                examitemPicture.setIdPatient(vocapatientexamitem.getIdPatient());
                examitemPicture.setIdPatientExamItem(idPatientExamItem);
                examitemPicture.setIdDepart(vocapatientexamitem.getIdDepart());
                examitemPicture.setPictureUrl(checkUrlItem.getExamCheckFileUrl());
                examitemPicture.setCollectionTime(cn.hutool.core.date.DateUtil.now());
                examitemPicture.setFileFrom(1);
                examitemPicture.setIsState("1");
                examitemPicture.setFileType(Integer.valueOf(checkUrlItem.getExamCheckFileType()));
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


    @Transactional(rollbackFor = Exception.class)
    public void insertConclusions(Integer idPatient, PatientInfoRequest patientInfoRequest) {

        List<com.hjk.init.hems.hemsinterface.domain.bo.ConclusionAndSuggest> conclusionAndSuggestList = patientInfoRequest.getConclusionAndSuggest();
        List<com.hjk.init.hems.hemsinterface.domain.bo.HealthGuidance> healthGuidanceList = patientInfoRequest.getHealthGuidance();

        if (CollUtil.isEmpty(conclusionAndSuggestList)) {
            return;
        }
        log.info("conclusionAndSuggestList size:{}",conclusionAndSuggestList.size());


        Map<String, com.hjk.init.hems.hemsinterface.domain.bo.HealthGuidance> healthGuidanceMap = null;
        if (CollUtil.isNotEmpty(healthGuidanceList)) {
            healthGuidanceList.stream().collect(Collectors.toMap(com.hjk.init.hems.hemsinterface.domain.bo.HealthGuidance::getDiseaseName, e -> e));
        }

        List<Vocapatientconclusion> vocapatientconclusions = new ArrayList<>();

        for (com.hjk.init.hems.hemsinterface.domain.bo.ConclusionAndSuggest conclusionAndSuggest : conclusionAndSuggestList) {
            Vocapatientconclusion vocapatientconclusion = new Vocapatientconclusion();
            vocapatientconclusion.setIdPatient(idPatient);
            vocapatientconclusion.setConclusionName(conclusionAndSuggest.getConclusionName());
            vocapatientconclusion.setSuggest(conclusionAndSuggest.getSuggest());
            if (conclusionAndSuggest.getType() != null && NumberUtil.isNumber(conclusionAndSuggest.getType())) {
                vocapatientconclusion.setHealthProblemType(Integer.valueOf(conclusionAndSuggest.getType()));
            }
            vocapatientconclusion.setDisplayOrder(String.valueOf(conclusionAndSuggest.getConclusionOrder()));
            if (healthGuidanceMap != null) {
                com.hjk.init.hems.hemsinterface.domain.bo.HealthGuidance healthGuidance = healthGuidanceMap.get(conclusionAndSuggest.getConclusionName());
                if (healthGuidance != null) {
                    vocapatientconclusion.setAnalysis(healthGuidance.getGuidance());
                }
            }
            vocapatientconclusion.setIsMerge(0);
            vocapatientconclusion.setBasis("");
            vocapatientconclusion.setManualSplit(0);
            vocapatientconclusion.setSmartSplit(0);
            vocapatientconclusion.setTrySmartSplited(0);
            vocapatientconclusion.setCanSmartSplit(0);
            vocapatientconclusion.setRuleResultType(1);
            vocapatientconclusion.setDeleted(0);
            vocapatientconclusion.setIsState("1");
            vocapatientconclusion.setOperatetime(DateUtil8.getNowTime_EN());
            vocapatientconclusions.add(vocapatientconclusion);
        }
        for (List<Vocapatientconclusion> vocapatientconclusionList : Lists.partition(vocapatientconclusions, 10)) {
            int i = vocapatientconclusionMapper.insertList(vocapatientconclusionList);
            log.info("插入结论信息：{}", i);
        }
    }

    @Override
    public void exportTrReportDataExcel(HttpServletResponse response, List<String> patientCodes, String isCalendar) {
        List<ReportExcelDeptData> deptDataList = Lists.newArrayList();
        List<PatientConclusionExcelData> conclusionDataList = Lists.newArrayList();
        List<ReportExcelExamData> examDataList = Lists.newArrayList();
        for (List<String> tianRuiPatientCodes : ListUtil.split(patientCodes, 500)) {
            List<DemonstrationReportObject> patientList;
            if (StrUtil.equals(isCalendar, "1")){
                // 查历年视图
                patientList = viewExamDataMapper.selectCalendarPatientsByCodes(tianRuiPatientCodes);
            }else {
                // 非历年视图
                patientList = viewExamDataMapper.selectPatientsByCodes(tianRuiPatientCodes);
            }
            log.info("报告数：{}", patientList.size());
            // 科室数据
            List<DemonstrationHospitalDepartment> hospitalDepartmentList = viewExamDataMapper.selectDepartListByPatientCodes(tianRuiPatientCodes);

            // 查询收费项数据
            List<DemonstrationFeeItem> demonstrationFeeItemList = viewExamDataMapper.selectFeeItemByPatientCodes(tianRuiPatientCodes);

            // 查询检查项数据
            List<DemonstrationExaminationItem> demonstrationExaminationItems = viewExamDataMapper.selectExamItemByPatientCodes(tianRuiPatientCodes);
            // 查询结论建议数据
            List<ConclusionAndSuggest> conclusionAndSuggestList = viewExamDataMapper.selectConclusionAndSuggestByPatientCodes(tianRuiPatientCodes);
            // 查询健康指导
            List<HealthGuidance> healthGuidanceList = viewExamDataMapper.selectHealthGuidanceByPatientCodes(tianRuiPatientCodes);

            Map<String, List<DemonstrationHospitalDepartment>> departGroup = hospitalDepartmentList.stream().collect(Collectors.groupingBy(DemonstrationHospitalDepartment::getPatientCode));
            Map<String, List<DemonstrationFeeItem>> feeItemGroup = demonstrationFeeItemList.stream().collect(Collectors.groupingBy(t->t.getPatientCode() + t.getDepartmentCode()));
            Map<String, List<DemonstrationExaminationItem>> examItemGroup = demonstrationExaminationItems.stream().collect(Collectors.groupingBy(t->t.getPatientCode() + t.getDepartmentCode() + t.getFeeItemCode()));
            Map<String, List<ConclusionAndSuggest>> conclusionGroup = conclusionAndSuggestList.stream().collect(Collectors.groupingBy(ConclusionAndSuggest::getPatientCode));
            Map<String, HealthGuidance> healthGuidanceMap = healthGuidanceList.stream().collect(Collectors.toMap(t->t.getPatientCode() + t.getDiseaseName(), Function.identity(), (v1,v2)->v1));
            for (DemonstrationReportObject demonstrationReportObject : patientList) {
                List<DemonstrationHospitalDepartment> demonstrationHospitalDepartments = departGroup.getOrDefault(demonstrationReportObject.getPatientCode(), Lists.newArrayList());
                for (DemonstrationHospitalDepartment demonstrationHospitalDepartment : demonstrationHospitalDepartments) {
                    ReportExcelDeptData reportExcelDeptData = new ReportExcelDeptData();
                    reportExcelDeptData.setPatientCode(demonstrationReportObject.getPatientCode());
                    reportExcelDeptData.setDeptCode(demonstrationHospitalDepartment.getDepartmentCode());
                    reportExcelDeptData.setDeptName(demonstrationHospitalDepartment.getDepartmentName());
                    reportExcelDeptData.setDeptType(demonstrationHospitalDepartment.getDepartmentType());
                    reportExcelDeptData.setDeptSummary(demonstrationHospitalDepartment.getDepartmentSummary());
                    deptDataList.add(reportExcelDeptData);
                    List<DemonstrationFeeItem> feeItemList = feeItemGroup.getOrDefault(demonstrationReportObject.getPatientCode() + demonstrationHospitalDepartment.getDepartmentCode(), Lists.newArrayList());
                    for (DemonstrationFeeItem feeItem : feeItemList) {
                        List<DemonstrationExaminationItem> examItemList = examItemGroup.getOrDefault(demonstrationReportObject.getPatientCode() + demonstrationHospitalDepartment.getDepartmentCode() + feeItem.getFeeItemCode(), Lists.newArrayList());
                        for (DemonstrationExaminationItem demonstrationExaminationItem : examItemList) {
                            ReportExcelExamData reportExcelExamData = new ReportExcelExamData();
                            reportExcelExamData.setPatientCode(demonstrationReportObject.getPatientCode());
                            reportExcelExamData.setPatientName(demonstrationReportObject.getPatientName());
                            reportExcelExamData.setAge(demonstrationReportObject.getAge());
                            reportExcelExamData.setSex(demonstrationReportObject.getPatientGender());
                            reportExcelExamData.setDeptCode(demonstrationHospitalDepartment.getDepartmentCode());
                            reportExcelExamData.setDeptName(demonstrationHospitalDepartment.getDepartmentName());
                            reportExcelExamData.setDeptType(demonstrationHospitalDepartment.getDepartmentType());
                            reportExcelExamData.setFeeItemCode(feeItem.getFeeItemCode());
                            reportExcelExamData.setFeeItemName(feeItem.getFeeItemName());
                            reportExcelExamData.setExamItemCode(demonstrationExaminationItem.getItemCode());
                            reportExcelExamData.setExamItemName(demonstrationExaminationItem.getItemName());
                            reportExcelExamData.setExamItemValue(demonstrationExaminationItem.getExamItemValue());
                            reportExcelExamData.setUnit(demonstrationExaminationItem.getUnit());
                            reportExcelExamData.setRange(demonstrationExaminationItem.getRangeValue());
                            reportExcelExamData.setLisTag(demonstrationExaminationItem.getItemAbnormalFlag());
                            examDataList.add(reportExcelExamData);
                        }
                    }
                }

                List<ConclusionAndSuggest> conclusionList = conclusionGroup.getOrDefault(demonstrationReportObject.getPatientCode(), Lists.newArrayList());
                for (ConclusionAndSuggest conclusionAndSuggest : conclusionList) {
                    HealthGuidance healthGuidance = healthGuidanceMap.getOrDefault(demonstrationReportObject.getPatientCode() + conclusionAndSuggest.getConclusionName(), new HealthGuidance());
                    PatientConclusionExcelData patientConclusionExcelData = new PatientConclusionExcelData();
                    patientConclusionExcelData.setPatientCode(demonstrationReportObject.getPatientCode());
                    patientConclusionExcelData.setConclusionName(conclusionAndSuggest.getConclusionName());
                    patientConclusionExcelData.setConclusionOrder(conclusionAndSuggest.getConclusionOrder() != null ? conclusionAndSuggest.getConclusionOrder().toString() : "99");
                    patientConclusionExcelData.setDiseaseExplain(conclusionAndSuggest.getConclusionName());
                    patientConclusionExcelData.setConclusionSuggest(healthGuidance.getGuidance());
                    conclusionDataList.add(patientConclusionExcelData);
                }
            }
        }

        try(ExcelWriter writer = EasyExcel.write(response.getOutputStream()).build()) {
            WriteSheet writeSheet0 = EasyExcel.writerSheet(0, "体检人科室小结").head(ReportExcelDeptData.class).build();
            writer.write(deptDataList, writeSheet0);
            WriteSheet writeSheet1 = EasyExcel.writerSheet(1, "体检人检查结果").head(ReportExcelExamData.class).build();
            writer.write(examDataList, writeSheet1);
            WriteSheet writeSheet2 = EasyExcel.writerSheet(2, "体检人结论").head(PatientConclusionExcelData.class).build();
            writer.write(conclusionDataList, writeSheet2);
            writer.finish();
        } catch (Exception e) {
            log.error("导出结论及建议异常：" ,e);
        }
    }
}
