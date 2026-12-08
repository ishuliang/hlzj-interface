package com.hjk.init.hems.hemsinterface.service.common;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.util.MD5Util;
import com.hjk.init.hems.hemsinterface.util.Md5Exclude;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.PropertyFilter;
import com.google.common.collect.Lists;
import com.hjk.init.hems.hemsinterface.config.OccupationalSyncSwitch;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.dto.Operate;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewConclusionData;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamData;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamItemPicture;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewExamItemSign;
import com.hjk.init.hems.hemsinterface.domain.dto.view.ReportViewPatientPic;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.enums.PushReportStatusEnum;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import com.hjk.init.hems.hemsinterface.mapper.wj.common.SyncExamDataMapper;
import com.hjk.init.hems.hemsinterface.service.AbstractPatientExamResultDataEntry;
import com.hjk.init.hems.hemsinterface.service.SysConfigService;
import com.hjk.init.hems.hemsinterface.service.common.ocr.OcrExamResultEnhanceService;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import com.hjk.init.hems.hemsinterface.util.Py;
import com.hjk.init.hems.hemsinterface.util.RedisUtil;
import com.hjk.init.hems.hemsinterface.util.ThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.lang.reflect.Field;
import java.util.*;
import java.util.function.Consumer;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.stream.Collectors;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2025-01-06 10:36
 */
@Slf4j
@ConditionalOnProperty(name = "spring.datasource.wj.enabled", havingValue = "true", matchIfMissing = true)
@Component("commonPatientExamResultDataEntry")
public class PatientExamResultDataEntry extends AbstractPatientExamResultDataEntry {

    @Value("${hospital.api.url}")
    private String hospitalApiUrl;
    @Value("${spring.profiles.active}")
    private String env;
    @Value("${hospital.thirdIdColumn:hisPatientId}")
    private String thirdIdColumn;
    @Value("${hospital.examItem.isAbnormalColumn:isAbnormal}")
    private String isAbnormalColumn;
    @Resource
    private VocapatientconclusionMapper vocapatientconclusionMapper;
    @Resource
    private VocapatientMapper vocapatientMapper;
    @Resource
    private VocaPatientDepartMapper vocaPatientDepartMapper;
    @Resource
    private VocaPatientExamItemMapper vocaPatientExamItemMapper;
    @Resource
    private VocaPatientFeeItemMapper vocaPatientFeeItemMapper;
    @Resource
    private VocaPatientExtendMapper vocaPatientExtendMapper;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private DictDepartMapper dictdepartMapper;
    @Resource
    private DictConclusionMapper dictConclusionMapper;
    @Resource
    private DictFeeItemMapper dictFeeItemMapper;
    @Resource
    private DictFeeExamMapper dictFeeExamMapper;
    @Resource
    private DictExamItemMapper dictExamItemMapper;
    @Resource
    private VocaPatientExamItemPictureMapper vocaPatientExamItemPictureMapper;
    @Resource
    private VocaPatientExamItemSignMapper vocaPatientExamItemSignMapper;
    @Resource
    private VocaPatientExamItemPictureConvertMapper vocaPatientExamItemPictureConvertMapper;
    @Resource
    private RedisUtil redisUtil;
    @Resource
    private SyncExamDataMapper syncExamDataMapper;
    /**
     * F08 职业检数据同步：本类不新增定时任务，而是在既有分科同步流程中调用，受 occupational.enabled 开关控制
     */
    @Resource(name = "commonOccupationalPatientSync")
    private OccupationalPatientSyncService occupationalPatientSyncService;
    @Resource
    private OccupationalSyncSwitch occupationalSyncSwitch;
    @Resource
    private SysConfigService sysConfigService;
    @Resource
    private DictUserMapper dictUserMapper;
    @Resource(name = "commonPatientDisplayInfoSync")
    private PatientDisplayInfoSync patientDisplayInfoSync;
    @Resource
    private OcrExamResultEnhanceService ocrExamResultEnhanceService;
    @Resource(name = "trTransactionManager")
    private PlatformTransactionManager trTransactionManager;
    @Resource
    private CalendarDataSyncRecordMapper calendarDataSyncRecordMapper;

    @Resource
    private TrHmYwJkwjjgMapper trHmYwJkwjjgMapper;
    @Resource
    private SsmProblemDao ssmProblemDao;
    @Resource
    private SsmProSubjectDao ssmProSubjectDao;
    @Resource
    private SsmSubChoiceDao ssmSubChoiceDao;
    @Resource
    private TrVocaPatientSSMMapper trVocaPatientSSMMapper;
    @Resource
    private TrVocaPatientSSMDetailMapper trVocaPatientSSMDetailMapper;

    @Resource
    private Map<String, QuestionnaireQueryStrategy> questionnaireQueryStrategyMap;

    @Value("${hospital.questionnaire.strategy:defaultQuestionnaireQueryStrategy}")
    private String questionnaireStrategyName;

    // 操作人信息
    Integer operateId = -2;
    String operateName = "系统";
    // 缓存报告信息
    String reportCacheKey = "hems:demonstration:common:report";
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
     * 批量查询患者编码的上限，避免SQL Server 2100参数限制
     */
    private static final int PATIENT_CODE_BATCH_SIZE = 50;

    /** 待总检报告拉取的查询窗口（月），按体软登记时间或预总检时间过滤 */
    private static final int PULL_REPORT_RANGE_MONTHS = 3;

    /**
     * 单次 execute 最多实际导入的报告数。
     * 只统计真正发起导入的报告（MD5 无变化被跳过的不占名额），避免候选里排在前面的已同步报告把后面的挤掉；
     * 未导入完的报告留给下一分钟的任务继续处理。
     */
    private static final int PULL_REPORT_MAX_PER_RUN = 50;

    /** 单份报告连续导入失败达到该次数后，进入导入错误列表，不再重试 */
    private static final int PULL_REPORT_MAX_FAIL_TIMES = 3;

    /**
     * 待总检导入失败计数：体检号 -> 连续失败次数，导入成功后移除。
     * 失败次数达到 {@link #PULL_REPORT_MAX_FAIL_TIMES} 的体检号即为“导入错误列表”：
     * 每次任务只打印、不再导入、不占单次导入名额，避免坏数据每分钟重复报错并挤占名额。
     * 仅保存在内存，服务重启后清空，会重新尝试一轮。
     */
    private final Map<String, Integer> pullReportFailCounts = new ConcurrentHashMap<>();

    @Override
    public void execute(Integer state) {
        // 查询窗口：近 PULL_REPORT_RANGE_MONTHS 个月 0 点到当天 23:59:59。
        // 窗口过短时，登记/预总检时间早于窗口、但体软里仍是 4/5 的报告会永远查不到，造成漏拉。
        String startDate = DateUtil.beginOfDay(DateUtil.offsetMonth(new Date(), -PULL_REPORT_RANGE_MONTHS)).toString();
        String endDate = DateUtil.endOfDay(DateUtil.date()).toString();

        QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
        queryPatientCodeRequest.setStartTime(startDate);
        queryPatientCodeRequest.setEndTime(endDate);
        queryPatientCodeRequest.setState(state);
        List<String> canPullPatientCodes = findCanPullPatientCodes(queryPatientCodeRequest);
        if (CollUtil.isEmpty(canPullPatientCodes)) {
            return;
        }
        log.info("待总检同步开始，state={}，时间范围=[{}, {}]，候选报告数={}",
                state, startDate, endDate, canPullPatientCodes.size());

        // 清理已不在候选范围内的失败记录（如超出窗口、被删除），避免计数表无限增长
        pullReportFailCounts.keySet().retainAll(canPullPatientCodes);
        // 导入错误列表：连续失败达到上限的体检号，每次任务都打印，并从待处理候选中剔除
        List<String> errorPatientCodes = pullReportFailCounts.entrySet().stream()
                .filter(e -> e.getValue() >= PULL_REPORT_MAX_FAIL_TIMES)
                .map(Map.Entry::getKey)
                .sorted()
                .collect(Collectors.toList());
        if (!errorPatientCodes.isEmpty()) {
            log.warn("待总检导入错误列表（连续失败>={}次，已跳过且不占导入名额），共{}份：{}",
                    PULL_REPORT_MAX_FAIL_TIMES, errorPatientCodes.size(), errorPatientCodes);
            canPullPatientCodes = canPullPatientCodes.stream()
                    .filter(code -> !errorPatientCodes.contains(code))
                    .collect(Collectors.toList());
        }

        // 分批查询，避免SQL Server 2100参数限制
        int importedCount = 0;
        batchLoop:
        for (List<String> batch : Lists.partition(canPullPatientCodes, PATIENT_CODE_BATCH_SIZE)) {
            if (Thread.currentThread().isInterrupted()) {
                log.error("同步已被中断，终止后续批次");
                break;
            }
            if (importedCount >= PULL_REPORT_MAX_PER_RUN) {
                break;
            }
            //查询体检人检查结果
            List<ReportViewExamData> examDataList = syncExamDataMapper.queryExamResultDataByPatientCodes(batch, thirdIdColumn, isAbnormalColumn);
            //查询体检人结论
            List<ReportViewConclusionData> conclusionDataList = syncExamDataMapper.queryExamConclusionDataByPatientCodes(batch);

            List<PatientInfoRequest> patientInfoRequests = handleResultExamDataByFeeItem(examDataList, conclusionDataList);
            for (PatientInfoRequest patientInfoRequest : patientInfoRequests) {
                if (!shouldSyncPatientResult(patientInfoRequest)) {
                    continue;
                }
                try {
                    long start = System.currentTimeMillis();
                    importPatientResult(patientInfoRequest);
                    long end = System.currentTimeMillis();
                    importedCount++;
                    pullReportFailCounts.remove(patientInfoRequest.getPatientCode());
                    log.info("体检编号【{}】同步完成，耗时={}秒",
                            patientInfoRequest.getPatientCode(), (end - start) / 1000);
                    if (importedCount >= PULL_REPORT_MAX_PER_RUN) {
                        log.info("本次已导入{}份报告，达到单次上限，剩余留给下一次任务", importedCount);
                        break batchLoop;
                    }
                } catch (InterruptedException e) {
                    // 恢复中断标记，避免把中断吞成普通失败；break 仅终止当前批次，后续批次由中断标记感知
                    Thread.currentThread().interrupt();
                    log.error("体检编号【{}】同步被中断，终止当前批次", patientInfoRequest.getPatientCode(), e);
                    break;
                } catch (Exception e) {
                    // 单条患者异常（如源库基础资料缺失）只跳过该患者，不能中断整批
                    int failTimes = pullReportFailCounts.merge(patientInfoRequest.getPatientCode(), 1, Integer::sum);
                    log.error("体检编号【{}】同步失败（连续第{}次），跳过该患者继续处理{}", patientInfoRequest.getPatientCode(),
                            failTimes, failTimes >= PULL_REPORT_MAX_FAIL_TIMES ? "，已加入导入错误列表，后续不再重试" : "", e);
                }
            }
        }
    }

    /**
     * F08-I02/I03 职业检数据同步入口：嵌入现有分科数据同步流程调用。
     *
     * <p>先判断总开关；职业检数据同步失败不影响分科同步主流程。</p>
     */
    private void syncOccupationalPatientData(List<String> patientCodes) {
        if (occupationalSyncSwitch.isDisabled("体检人职业检数据同步")) {
            return;
        }
        try {
            occupationalPatientSyncService.syncByPatientCodes(patientCodes);
        } catch (Exception e) {
            log.error("体检人职业检数据同步异常，已忽略以保证分科同步主流程", e);
        }
    }

    public static void main(String[] args) {
        Date beginDate = DateUtil.offsetDay(new Date(),-2);
        System.out.println(beginDate);
    }

    private List<PatientInfoRequest> enhancePatientRequests(List<PatientInfoRequest> patientInfoRequests) {
        try {
            // OCR只增强已拉取到的BO，不参与第三方拉取和主流程写库；异常时必须保留原始报告继续入库。
            return ocrExamResultEnhanceService.enhance(patientInfoRequests);
        } catch (Exception e) {
            log.error("OCR增强失败，继续使用原始体检结果数据，reason={}", e.getClass().getSimpleName());
            return patientInfoRequests;
        }
    }

    /** 拉取体软状态6/8/9报告时每批处理的体检号个数 */
    private static final int FINAL_REPORT_BATCH_SIZE = 200;

    public void executeFinalReport() {
        executeFinalReport(null, null, null);
    }

    /**
     * 拉取体软状态为6、8、9的报告（定时任务与手动触发共用）。
     *
     * @param states       需要拉取的体软状态，为空时默认 6、8、9
     * @param patientCodes 指定体检号：不为空时只处理这些体检号；为空时与定时任务行为一致（查询范围内的全部报告，分批拉取）
     * @param days         按登记时间向前查询的天数，为空时默认 60 天（与定时任务一致）
     */
    public void executeFinalReport(List<Integer> states, List<String> patientCodes, Integer days) {
        if (CollUtil.isEmpty(states)) {
            states = Arrays.asList(6, 8, 9);
        }
        int queryDays = (days == null || days <= 0) ? 60 : days;
        boolean specified = CollUtil.isNotEmpty(patientCodes);
        for (Integer state : states) {
            if (Thread.currentThread().isInterrupted()) {
                log.error("同步已被中断，终止后续state的拉取");
                break;
            }
            log.info("开始拉取state={}的报告", state);
            //默认起始时间为某天天0点0分0秒
            Date beginDate = DateUtil.beginOfDay(DateUtil.offsetDay(new Date(),-2));
            //默认结束时间为当天23点59分59
            String startDate = DateUtil.beginOfDay(DateUtil.offsetDay(beginDate, -queryDays)).toString();
            String endDate = DateUtil.endOfDay(DateUtil.date()).toString();

            QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
            queryPatientCodeRequest.setStartTime(startDate);
            queryPatientCodeRequest.setEndTime(endDate);
            queryPatientCodeRequest.setState(state);
            log.info("可拉取结果体检编号入参：" + JSON.toJSONString(queryPatientCodeRequest));
            List<String> canPullPatientCodes = findCanPullPatientCodes(queryPatientCodeRequest);
            if (CollUtil.isEmpty(canPullPatientCodes)) {
                log.info("没有可拉取的state={}报告", state);
                continue;
            }
            log.info("可拉取结果体检编号个数：{}：详细：{}", canPullPatientCodes.size(), canPullPatientCodes);

            if (specified) {
                // 手动指定体检号：只保留体软中当前处于该状态的体检号
                canPullPatientCodes = canPullPatientCodes.stream()
                        .filter(patientCodes::contains)
                        .collect(Collectors.toList());
                if (CollUtil.isEmpty(canPullPatientCodes)) {
                    log.info("指定体检号中没有体软状态为{}的报告（查询范围近{}天）", state, queryDays);
                    continue;
                }
            }

            // 分批拉取：不再截断前200条，而是按每批200个体检号分页处理，直到全部处理完，保证拉取完整。
            // 分批的目的只是控制单次 IN 查询和内存占用，不会丢弃任何体检号。
            List<List<String>> batches = Lists.partition(canPullPatientCodes, FINAL_REPORT_BATCH_SIZE);
            int total = canPullPatientCodes.size();
            int successCount = 0;
            int failCount = 0;
            int missingCount = 0;
            boolean interrupted = false;
            for (int i = 0; i < batches.size() && !interrupted; i++) {
                List<String> batchCodes = batches.get(i);
                log.info("state={} 第{}/{}批，本批{}个，共{}个", state, i + 1, batches.size(), batchCodes.size(), total);
                List<PatientInfoRequest> patientInfoRequests;
                try {
                    //查询体检人检查结果
                    List<ReportViewExamData> examDataList = syncExamDataMapper.queryExamResultDataByPatientCodes(batchCodes, thirdIdColumn, isAbnormalColumn);
                    //查询体检人结论
                    List<ReportViewConclusionData> conclusionDataList = syncExamDataMapper.queryExamConclusionDataByPatientCodes(batchCodes);
                    patientInfoRequests = handleResultExamDataByFeeItem(examDataList, conclusionDataList);
                } catch (Exception e) {
                    // 某一批查询或组装失败，只影响本批，不能让后面的批次都拉不到
                    failCount += batchCodes.size();
                    log.error("state=" + state + " 第" + (i + 1) + "批查询失败，跳过本批继续下一批，体检号：" + batchCodes, e);
                    continue;
                }
                // 体软里有该体检号，但检查项/结论数据缺失（被过滤）而没组装出报告的，单独记录便于排查
                missingCount += Math.max(0, batchCodes.size() - patientInfoRequests.size());
                if (patientInfoRequests.size() < batchCodes.size()) {
                    Set<String> built = patientInfoRequests.stream().map(PatientInfoRequest::getPatientCode).collect(Collectors.toSet());
                    List<String> notBuilt = batchCodes.stream().filter(code -> !built.contains(code)).collect(Collectors.toList());
                    log.warn("state={} 第{}批有{}个体检号未组装出报告（检查项数据缺失或被过滤）：{}", state, i + 1, notBuilt.size(), notBuilt);
                }

                for (PatientInfoRequest patientInfoRequest : patientInfoRequests) {
                    try {
                        long start = System.currentTimeMillis();
                        importPatientResultWithState(patientInfoRequest, state);
                        long end = System.currentTimeMillis();
                        successCount++;
                        log.info("体检编号【" + patientInfoRequest.getPatientCode() + "】同步数据花费：" + (end - start)/1000 + "秒");
                    } catch (InterruptedException e) {
                        // 恢复中断标记，避免把中断吞成普通失败；终止当前state的后续批次
                        Thread.currentThread().interrupt();
                        log.error("体检编号【" + patientInfoRequest.getPatientCode() + "】同步被中断，终止当前state的拉取", e);
                        interrupted = true;
                        break;
                    } catch (Exception e) {
                        // 单条患者异常（如源库基础资料缺失）只跳过该患者，不能中断整批
                        failCount++;
                        log.error("体检编号【" + patientInfoRequest.getPatientCode() + "】同步失败，跳过该患者继续处理", e);
                    }
                }
            }
            log.info("完成拉取state={}的报告，共{}个，处理成功{}个，失败{}个，未组装出报告{}个{}",
                    state, total, successCount, failCount, missingCount, interrupted ? "（被中断，未处理完）" : "");
        }
    }

    /**
     * 带状态的体检结果导入
     */
    @Transactional(rollbackFor = Exception.class)
    public VocaPatient importPatientResultWithState(PatientInfoRequest patientInfoRequest, int newState) throws InterruptedException {
        VocaPatient vocapatient = null;

        long start = System.currentTimeMillis();
        // 查询体检人员是否已存在
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientThirdCode", patientInfoRequest.getPatientCode());
        VocaPatient vocapatientOld = vocapatientMapper.selectOneByExample(example);

        // 报告正在重跑或已在重跑队列（canPushReport=1 / isRunning=1），跳过同步
        if (isRerunningOrQueued(vocapatientOld)) {
            log.info("体检编号[{}]正在重跑或已在重跑队列，跳过同步", vocapatientOld.getPatientCode());
            return vocapatientOld;
        }

        if (null != vocapatientOld) {
            try {
                syncPatientDisplayInfo(vocapatientOld, patientInfoRequest);
                // 获取当前患者状态
                int currentState = Integer.parseInt(vocapatientOld.getIsState());
                // 判断是否需要更新
                if (currentState < newState) {
                    log.info("体检编号【" + vocapatientOld.getPatientCode() + "】当前状态：{}，新状态：{}，需要更新", currentState, newState);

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
                            newCount += examItemInfos.size();
                        }
                    }
                    log.info("体检编号【" + vocapatientOld.getPatientCode() + "】现检查项个数：" + newCount);
                    if (newCount != oldCount ) {
                        //删除老数据，重新插入
                        resetPatientConclusionInfo(vocapatientOld.getPatientCode());
                    }else {
                        if (Objects.equals(vocapatientOld.getDeptRejectFlag(), "1")) {
                            // 更新分科数据
                            log.info("{}: 打回过分科，更新分科数据", patientInfoRequest.getPatientCode());
                            updateDepart(vocapatientOld.getIdPatient(), patientInfoRequest);
                            vocapatientOld.setDeptRejectFlag("0");
                        }

                        // 删除老结论数据
                        Example conclusionExample = new Example(Vocapatientconclusion.class);
                        conclusionExample.createCriteria().andEqualTo("idPatient", vocapatientOld.getIdPatient());
                        vocapatientconclusionMapper.deleteByExample(conclusionExample);
                        log.info("体检编号【" + vocapatientOld.getPatientCode() + "】已删除旧结论数据");

                        // 插入新结论信息
                        log.info("开始插入新结论信息");
                        insertConclusions(vocapatientOld.getIdPatient(), patientInfoRequest);

                        // 更新患者信息和状态
                        vocapatientOld.setIsState(String.valueOf(newState)); // 使用传入的新状态
                        vocapatientOld.setOperateTime(DateUtil8.getNowTime_EN());
                        vocapatientOld.setIdOperate(operateId);
                        vocapatientOld.setOperateName(operateName);
                        vocapatientOld.setCanPushReport(PushReportStatusEnum.CAN_PUSH.getStatus());
                        if (newState > 5) {
                            vocapatientOld.setFinalExamTime(patientInfoRequest.getFirstInspectionTime());
                            vocapatientOld.setFinalExamName(patientInfoRequest.getFirstInspectionDoctorName());
                        }
                        if (NumberUtil.isNumber(patientInfoRequest.getFirstInspectionDoctorId())) {
                            // 查询用户id
                            Example userExample = new Example(DictUser.class);
                            userExample.createCriteria().andEqualTo("thirdIdUser", patientInfoRequest.getFirstInspectionDoctorId());
                            DictUser dictUser = dictUserMapper.selectOneByExample(userExample);
                            if (dictUser != null) {
                                vocapatientOld.setIdFinalExam(dictUser.getIdUser());
                            }
                        }
                        vocapatientOld.setFinalJudgmentName(patientInfoRequest.getFinalInspectionDoctorName());
                        vocapatientOld.setFinalJudgmentTime(patientInfoRequest.getFinalInspectionTime());
                        if (patientInfoRequest.getPic() != null) {
                            vocapatientOld.setPic(patientInfoRequest.getPic());
                        }
                        if(NumberUtil.isNumber(patientInfoRequest.getFinalInspectionDoctorId())){
                            // 查询用户id
                            Example userExample = new Example(DictUser.class);
                            userExample.createCriteria().andEqualTo("thirdIdUser", patientInfoRequest.getFinalInspectionDoctorId());
                            DictUser dictUser = dictUserMapper.selectOneByExample(userExample);
                            if (dictUser != null) {
                                vocapatientOld.setIdFinalJudgment(dictUser.getIdUser());
                            }
                        }
                        vocapatientMapper.updateByPrimaryKeySelective(vocapatientOld);
                        log.info("体检编号【" + vocapatientOld.getPatientCode() + "】已更新人员信息和状态");

                        return vocapatientOld;
                    }
                } else {
                    log.info("体检编号【" + vocapatientOld.getPatientCode() + "】当前状态：{}，新状态：{}，不需要更新", currentState, newState);
                    syncPatientPicIfChanged(vocapatientOld, patientInfoRequest);
                    return vocapatientOld;
                }
            } catch (Exception e) {
                log.error("体检编号【" + vocapatientOld.getPatientCode() + "】校验异常：" + JSON.toJSONString(e));
                return vocapatientOld;
            }
        }
        // 新患者，使用带状态的保存方法
        Operate operate = new Operate();
        operate.setIdOperate(operateId);
        operate.setOperateName(operateName);
        ThreadLocalUtil.setOperate(operate);

        // 身份信息入录，使用传入的新状态
        vocapatient = savePatientInfoWithState(patientInfoRequest, newState);
        log.info("体检编号【" + vocapatient.getPatientCode() + "】人员信息：" + JSON.toJSONString(vocapatient));

        // 科室、检查项入录
        Set<Integer> departIds = saveDepartInfo(vocapatient.getIdPatient(), patientInfoRequest);
        log.info("科室数量：{}", departIds.size());

        //插入结论信息
        insertConclusions(vocapatient.getIdPatient(), patientInfoRequest);

        // 更新体检人报告状态
        VocaPatient newVocapatient = new VocaPatient();
        newVocapatient.setIdPatient(vocapatient.getIdPatient());
        newVocapatient.setCanPushReport(PushReportStatusEnum.CAN_PUSH.getStatus());
        newVocapatient.setPatientCode(vocapatient.getPatientThirdCode());
        newVocapatient.setIsState(String.valueOf(newState)); // 使用传入的新状态
        vocapatientMapper.updateByPrimaryKeySelective(newVocapatient);

        long end = System.currentTimeMillis();
        log.info("身份信息入录耗时：{}秒", (end - start) / 1000);
        try {
            redisUtil.set(reportCacheKey + ":" + patientInfoRequest.getPatientCode(), JSONObject.toJSONString(patientInfoRequest), EXPIRE_TIME);
        } catch (Exception e) {
            log.error("{}报告数据缓存失败", patientInfoRequest.getPatientCode());
        }

        return vocapatient;
    }

    /**
     * 保存患者信息（带state参数）
     */
    @Transactional(rollbackFor = Exception.class)
    public VocaPatient savePatientInfoWithState(PatientInfoRequest patientInfoRequest, int state){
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
        DateTime birthDate = DateUtil.offset(new Date(), DateField.YEAR, Integer.valueOf("-" + patientInfoRequest.getAge()));
        String birthDateStr = DateUtil.format(birthDate, "yyyy-MM-dd");

        VocaPatient vocapatient = new VocaPatient();
        VocaPatientExtend vocaPatientExtend = new VocaPatientExtend();
        if (Boolean.TRUE.equals(patientInfoRequest.getPatientDisplayInfoFromWj())) {
            patientDisplayInfoSync.applyToNewPatient(vocapatient, patientInfoRequest);
        }

        vocapatient.setPatientName(patientInfoRequest.getPatientName());
        vocapatient.setPatientCode(patientInfoRequest.getPatientCode());
        vocapatient.setSex(patientInfoRequest.getGender());
        vocapatient.setBirthday(birthDateStr);
        vocapatient.setMarriage(patientInfoRequest.getMarried());
        vocapatient.setPhone(patientInfoRequest.getPhone());
        vocapatient.setAge(Integer.valueOf(patientInfoRequest.getAge()));
        vocapatient.setCardType(patientInfoRequest.getCardType());
        vocapatient.setIdentityCard(Strings.isBlank(patientInfoRequest.getIdCard()) ? "系统xxx" : patientInfoRequest.getIdCard());
        vocapatient.setPic(patientInfoRequest.getPic());
        vocapatient.setBriefCode(Py.codeOf(vocapatient.getPatientName()));
        vocapatient.setIsState(String.valueOf(state)); // 使用传入的state值
        vocapatient.setCreateTime(com.hjk.init.hems.hemsinterface.util.DateUtil.dateToString4(new Date()));
        vocapatient.setIdOperate(operateId);
        vocapatient.setOperateName(operateName);
        vocapatient.setOperateTime(com.hjk.init.hems.hemsinterface.util.DateUtil.dateToString4(new Date()));
        vocapatient.setIsReset(0);
        vocapatient.setStandardizeStatus(1);
        vocapatient.setPatientThirdCode(patientInfoRequest.getPatientCode());
        vocapatient.setThirdUniquePatientNumber(patientInfoRequest.getThirdUniquePatientNumber());
        vocapatient.setRegisterTime(patientInfoRequest.getRegisterTime());
        vocapatient.setIdPatientLevel(patientInfoRequest.getPatientLevel());
        vocapatient.setIsCalendarData(0);
        vocapatient.setGeneratePriority(2);
        vocapatient.setStartExamTime(patientInfoRequest.getStartExamTime());
        vocapatient.setOrgName(patientInfoRequest.getOrgName());
        // 院区：体软 VocaPatient.District → 主检 vocapatient.HospitalCode
        vocapatient.setHospitalCode(patientInfoRequest.getHospitalCode());
        if (state > 5) {
            vocapatient.setFinalExamTime(patientInfoRequest.getFirstInspectionTime());
            vocapatient.setFinalExamName(patientInfoRequest.getFirstInspectionDoctorName());
        }
        if (NumberUtil.isNumber(patientInfoRequest.getFirstInspectionDoctorId())) {
            // 查询用户id
            Example userExample = new Example(DictUser.class);
            userExample.createCriteria().andEqualTo("thirdIdUser", patientInfoRequest.getFirstInspectionDoctorId());
            DictUser dictUser = dictUserMapper.selectOneByExample(userExample);
            if (dictUser != null) {
                vocapatient.setIdFinalExam(dictUser.getIdUser());
            }
        }
        vocapatient.setFinalJudgmentName(patientInfoRequest.getFinalInspectionDoctorName());
        vocapatient.setFinalJudgmentTime(patientInfoRequest.getFinalInspectionTime());
        if(NumberUtil.isNumber(patientInfoRequest.getFinalInspectionDoctorId())){
            // 获取用户id
            Example userExample = new Example(DictUser.class);
            userExample.createCriteria().andEqualTo("thirdIdUser", patientInfoRequest.getFinalInspectionDoctorId());
            DictUser dictUser = dictUserMapper.selectOneByExample(userExample);
            if (dictUser != null) {
                vocapatient.setIdFinalJudgment(dictUser.getIdUser());
            }
        }

        int insert = vocapatientMapper.insertWithId(vocapatient);
        if (insert <= 0) {
            log.error("身份信息入录失败，vocapatient:{}", vocapatient);
            throw new RuntimeException("身份信息入录失败");
        }
        vocaPatientExtend.setIdPatient(vocapatient.getIdPatient());
        vocaPatientExtend.setIdOperate(operateId);
        vocaPatientExtend.setOperateName(operateName);
        vocaPatientExtend.setOperateTime(com.hjk.init.hems.hemsinterface.util.DateUtil.dateToString4(new Date()));
        vocaPatientExtend.setPhysicalTypes(patientInfoRequest.getPhysicalTypes());
        vocaPatientExtend.setPhysicalTypeName(patientInfoRequest.getPhysicalTypesName());
        vocaPatientExtend.setReExamState(patientInfoRequest.getIsReExamSign() != null ?
                Integer.valueOf(patientInfoRequest.getIsReExamSign()) : null);
        vocaPatientExtend.setPositionStatus(patientInfoRequest.getPositionStatus());
        int insertExtend = vocaPatientExtendMapper.insertSelective(vocaPatientExtend);
        if (insertExtend <= 0) {
            log.error("身份信息扩展入录失败，vocaPatientExtend:{}", vocaPatientExtend);
            throw new RuntimeException("身份信息扩展入录失败");
        }
        return vocapatient;
    }

    private List<PatientInfoRequest> handleResultExamDataByFeeItemOld(List<ReportViewExamData> examDataList, List<ReportViewConclusionData> conclusionDataList) {

        List<PatientInfoRequest> patientInfoRequests = new ArrayList<>();

        //过滤掉检查项ID为空的
        Map<String, List<ReportViewExamData>> examDataMap = examDataList.stream().filter(e -> StrUtil.isNotBlank(e.getExamItemCode()))
                .collect(Collectors.groupingBy(ReportViewExamData::getPatientCode));

        examDataMap.forEach((patientCode, subExamDataList) -> {
            log.info("体检编号：{}", patientCode);
            PatientInfoRequest patientInfoRequest = new PatientInfoRequest();
            patientInfoRequest.setPatientId(subExamDataList.get(0).getPatientCode());
            patientInfoRequest.setPatientCode(subExamDataList.get(0).getPatientCode());
            patientInfoRequest.setPatientName(subExamDataList.get(0).getPatientName());
            patientInfoRequest.setAge(subExamDataList.get(0).getAge());
            patientInfoRequest.setGender(subExamDataList.get(0).getSex());
            patientInfoRequest.setPhone(subExamDataList.get(0).getPhone());
            patientInfoRequest.setMarried(subExamDataList.get(0).getMarried());
            patientInfoRequest.setIdCard(subExamDataList.get(0).getIdCard());
            patientInfoRequest.setCardType(subExamDataList.get(0).getCardType());
            patientInfoRequest.setPhysicalTypes(subExamDataList.get(0).getPhysicalTypes());
            patientInfoRequest.setRegisterUserId(subExamDataList.get(0).getRegisterUserId());
            patientInfoRequest.setRegisterName(subExamDataList.get(0).getRegisterName());
            patientInfoRequest.setRegisterTime(subExamDataList.get(0).getRegisterTime());
            patientInfoRequest.setStatus("5");
            patientInfoRequest.setThirdUniquePatientNumber(StrUtil.isBlank(subExamDataList.get(0).getIdCard())
                    ? subExamDataList.get(0).getPatientCode() : subExamDataList.get(0).getIdCard());
            List<DeptInfoRequest> deptInfoRequests = new ArrayList<>();

            Map<String, List<ReportViewExamData>> deptDataList = subExamDataList.stream()
                    .collect(Collectors.groupingBy(ReportViewExamData::getDeptCode));

            deptDataList.forEach((deptCode, subExamDataList2) -> {
                log.info("科室编码：{}", deptCode);
                DeptInfoRequest deptInfoRequest = new DeptInfoRequest();
                deptInfoRequest.setDeptCode(subExamDataList2.get(0).getDeptCode());
                deptInfoRequest.setDeptId(subExamDataList2.get(0).getDeptCode());
                deptInfoRequest.setDeptName(subExamDataList2.get(0).getDeptName());
                deptInfoRequest.setDepartType(subExamDataList2.get(0).getDeptType());
                deptInfoRequest.setSummary(subExamDataList2.get(0).getDeptSummary());
                deptInfoRequest.setSummaryTime(subExamDataList2.get(0).getDeptSummaryTime());
                deptInfoRequest.setDeptOperatorName(subExamDataList2.get(0).getDeptOperatorName());
                deptInfoRequest.setDeptOperatorId(subExamDataList2.get(0).getDeptOperatorId());
                if (subExamDataList2.get(0).getDeptDisplayOrder() != null) {
                    deptInfoRequest.setSortNo(String.valueOf(subExamDataList2.get(0).getDeptDisplayOrder()));
                }
                Map<String, List<ReportViewExamData>> feeItemDataMap = subExamDataList2.stream()
                        .collect(Collectors.groupingBy(ReportViewExamData::getFeeItemCode));

                List<FeeItemInfoRequest> feeItemInfoRequests = new ArrayList<>();
                //收费项
                feeItemDataMap.forEach((feeItemCode, subExamDataList3) -> {

                    FeeItemInfoRequest feeItemInfoRequest = new FeeItemInfoRequest();
                    feeItemInfoRequest.setFeeItemCode(subExamDataList3.get(0).getFeeItemCode());
                    feeItemInfoRequest.setFeeItemId(subExamDataList3.get(0).getFeeItemCode());
                    feeItemInfoRequest.setFeeItemName(subExamDataList3.get(0).getFeeItemName());
                    if (subExamDataList3.get(0).getFeeItemDisplayOrder() != null) {
                        feeItemInfoRequest.setSortNo(String.valueOf(subExamDataList3.get(0).getFeeItemDisplayOrder()));
                    }

                    Map<String, List<ReportViewExamData>> examItemDataMap = subExamDataList3.stream()
                            .collect(Collectors.groupingBy(ReportViewExamData::getExamItemCode));
                    List<ExamItemInfoRequest> examItemInfoRequests = new ArrayList<>();
                    // 检查项
                    for (ReportViewExamData reportViewExamData : subExamDataList3) {
                        log.info("体检编码：{}，\n科室名：{}，科室类型：{}，\n收费项名：{}\n检查项名：{}，检查结果：{}，\nDisplayOrder：科室-{}-收费项-{}-检查项-{}",
                                reportViewExamData.getPatientCode(),
                                reportViewExamData.getDeptName(),
                                reportViewExamData.getDeptType(),
                                reportViewExamData.getFeeItemName(),
                                reportViewExamData.getExamItemName(),
                                reportViewExamData.getExamItemValue(),
                                reportViewExamData.getDeptDisplayOrder(),
                                reportViewExamData.getFeeItemDisplayOrder(),
                                reportViewExamData.getExamItemDisplayOrder());

                        ExamItemInfoRequest examItemInfoRequest = new ExamItemInfoRequest();
                        examItemInfoRequest.setExamItemId(reportViewExamData.getExamItemCode());
                        examItemInfoRequest.setExamItemName(reportViewExamData.getExamItemName());
                        examItemInfoRequest.setUnit(reportViewExamData.getUnit());
                        examItemInfoRequest.setExamItemValue(reportViewExamData.getExamItemValue());
                        examItemInfoRequest.setRangeValue(reportViewExamData.getRange());
                        examItemInfoRequest.setExamItemLisTag(reportViewExamData.getLisTag());
                        examItemInfoRequest.setExamItemNote(reportViewExamData.getExceptionFlag());
                        if (reportViewExamData.getExamItemDisplayOrder() != null) {
                            examItemInfoRequest.setSortNo(String.valueOf(reportViewExamData.getExamItemDisplayOrder()));
                        }
                        //影像结果信息
                        List<ExamItemCheckUrl> examItemCheckUrls = new ArrayList<>();
                        Integer patientId = Integer.valueOf(subExamDataList.get(0).getPatientId());
                        Integer departId = Integer.valueOf(subExamDataList2.get(0).getDeptCode());
                        Integer examItemId = Integer.valueOf(subExamDataList3.get(0).getExamItemCode());
                        // 查询pacs检查结果
                        List<String> reportViewExamItemSigns = syncExamDataMapper.queryPatientExamItemSign(patientId, examItemId);
                        String examItemSign = reportViewExamItemSigns.stream().filter(Strings::isNotBlank).collect(Collectors.joining("\n"));
                        if (Strings.isNotBlank(examItemSign)) {
                            examItemInfoRequest.setExamItemView(examItemSign);
                        }
                        // 查询体检人检查图片
                        List<ReportViewExamItemPicture> reportViewExamItemPictures = syncExamDataMapper.queryPatientExamItemPicture(patientId, departId, examItemId);
                        for (ReportViewExamItemPicture reportViewExamItemPicture : reportViewExamItemPictures) {
                            ExamItemCheckUrl examItemCheckUrl = new ExamItemCheckUrl();
                            examItemCheckUrl.setExamCheckFileUrl(reportViewExamItemPicture.getExamCheckFile());
                            examItemCheckUrl.setExamCheckFileType(reportViewExamItemPicture.getExamCheckFileType());
                            examItemCheckUrls.add(examItemCheckUrl);
                        }
                        examItemInfoRequest.setExamItemCheckUrls(examItemCheckUrls);
                        examItemInfoRequests.add(examItemInfoRequest);
                    }
                    feeItemInfoRequest.setExamItemInfos(examItemInfoRequests);
                    feeItemInfoRequests.add(feeItemInfoRequest);
                });
                deptInfoRequest.setFeeItemInfos(feeItemInfoRequests);
                deptInfoRequests.add(deptInfoRequest);
            });

            Map<String, List<ReportViewConclusionData>> conclusionDataMap = conclusionDataList.stream()
                    .collect(Collectors.groupingBy(ReportViewConclusionData::getPatientCode));
            //处理个人结论数据
            List<ReportViewConclusionData> viewConclusionData = conclusionDataMap.get(patientCode);
            List<ConclusionAndSuggest> conclusionAndSuggestList = new ArrayList<>();
            if (CollectionUtil.isNotEmpty(viewConclusionData)) {
                for (ReportViewConclusionData item : viewConclusionData) {
                    ConclusionAndSuggest conclusionAndSuggest = new ConclusionAndSuggest();
                    conclusionAndSuggest.setConclusionName(item.getConclusionName());
                    conclusionAndSuggest.setSuggest(item.getConclusionSuggest());
                    if (item.getConclusionOrder() != null) {
                        conclusionAndSuggest.setConclusionOrder(Integer.parseInt(item.getConclusionOrder()));
                    }
                    conclusionAndSuggest.setType(item.getConclusionType());
                    conclusionAndSuggestList.add(conclusionAndSuggest);
                }
            }
            patientInfoRequest.setConclusionAndSuggest(conclusionAndSuggestList);
            patientInfoRequest.setDeptInfos(deptInfoRequests);
            patientInfoRequests.add(patientInfoRequest);
        });
        return patientInfoRequests;
    }


    private List<PatientInfoRequest> handleResultExamDataByFeeItem(List<ReportViewExamData> examDataList, List<ReportViewConclusionData> conclusionDataList) {

        // 优 1: 在所有循环开始前，一次性处理完结论数据
        Map<String, List<ReportViewConclusionData>> conclusionDataMap = conclusionDataList.stream()
                .collect(Collectors.groupingBy(ReportViewConclusionData::getPatientCode));

        // 优 2: 使用一次 Stream 操作，完成三级嵌套分组 (Patient -> Dept -> FeeItem)
        Map<String, Map<String, Map<String, List<ReportViewExamData>>>> patientDataMap = examDataList.stream()
                .filter(e -> StrUtil.isNotBlank(e.getExamItemCode()))
                .filter(e -> e.getPatientCode() != null && e.getDeptCode() != null && e.getFeeItemCode() != null)
                .collect(Collectors.groupingBy(
                        ReportViewExamData::getPatientCode,      // 一级：按患者分组
                        Collectors.groupingBy(
                                ReportViewExamData::getDeptCode, // 二级：按科室分组
                                Collectors.groupingBy(
                                        ReportViewExamData::getFeeItemCode // 三级：按收费项分组
                                )
                        )
                ));

        // 收集所有 PatientID
        Set<Integer> allPatientIds = examDataList.stream()
                .map(e -> Integer.valueOf(e.getPatientId()))
                .collect(Collectors.toSet());

        // ExamItemSignValue 是业务检查项最终影像描述；仅在单个检查项为空时回退旧明细表。
        List<ReportViewExamItemSign> fallbackExamItemSigns = Collections.emptyList();
        if (examDataList.stream().anyMatch(e -> StrUtil.isBlank(e.getExamItemView()))) {
            fallbackExamItemSigns = syncExamDataMapper.queryPatientExamItemSigns(allPatientIds);
        }
        List<ReportViewExamItemSign> reportViewExamItemSigns =
                mergeExamItemSigns(examDataList, fallbackExamItemSigns);


        // 查询所有检查图片
        List<ReportViewExamItemPicture> reportViewExamItemPictures = syncExamDataMapper.queryPatientExamItemPictures(allPatientIds);

        // 分组
        Map<Integer, List<ReportViewExamItemSign>> examItemSignMap = new HashMap<>();
        if (CollUtil.isNotEmpty(reportViewExamItemSigns)) {
            examItemSignMap = reportViewExamItemSigns.stream()
                    .collect(Collectors.groupingBy(ReportViewExamItemSign::getIdPatientExamItem));
        }
        Map<Integer, List<ReportViewExamItemSign>> finalExamItemSignMap = examItemSignMap;
        Map<String, List<ReportViewExamItemPicture>> examItemPictureMap = new HashMap<>();
        if (CollUtil.isNotEmpty(reportViewExamItemPictures)) {
            examItemPictureMap = reportViewExamItemPictures.stream()
                    .collect(Collectors.groupingBy(picture -> picture.getIdPatient() + "-" + picture.getIdDepart() + "-" + picture.getIdExamItem()));
        }
        Map<String, List<ReportViewExamItemPicture>> finalExamItemPictureMap = examItemPictureMap;

        List<PatientInfoRequest> patientInfoRequests = new ArrayList<>();

        // --- 患者循环 ---
        patientDataMap.forEach((patientCode, deptMap) -> {
            // 从嵌套 Map 中获取第一个元素来设置患者信息
            // (这种结构保证了 deptMap 和 feeItemMap 不会为空)
            ReportViewExamData firstData = deptMap.values().iterator().next().values().iterator().next().get(0);

            PatientInfoRequest patientInfoRequest = buildPatientInfoRequest(firstData);
            List<DeptInfoRequest> deptInfoRequests = new ArrayList<>();


            // --- 科室循环 ---
            deptMap.forEach((deptCode, feeItemMap) -> {
                ReportViewExamData firstDeptData = feeItemMap.values().iterator().next().get(0);
                DeptInfoRequest deptInfoRequest = buildDeptInfoRequest(firstDeptData);
                List<FeeItemInfoRequest> feeItemInfoRequests = new ArrayList<>();

                // --- 收费项循环 ---
                feeItemMap.forEach((feeItemCode, feeItemExamDataList) -> { // feeItemExamDataList 对应原 subExamDataList3
                    ReportViewExamData firstFeeItemData = feeItemExamDataList.get(0);
                    FeeItemInfoRequest feeItemInfoRequest = buildFeeItemInfoRequest(firstFeeItemData);

                    // 优 3 (修正): 正确地按 ExamItemCode 分组
                    Map<String, List<ReportViewExamData>> examItemDataMap = feeItemExamDataList.stream()
                            .collect(Collectors.groupingBy(ReportViewExamData::getExamItemCode));

                    List<ExamItemInfoRequest> examItemInfoRequests = new ArrayList<>();

                    // 优 3 (修正): 遍历分组后的 examItemDataMap，而不是原始 list
                    examItemDataMap.forEach((examItemCode, examItemList) -> {
                        ReportViewExamData reportViewExamData = examItemList.get(0); // 取该检查项的第一条数据作为基础信息

                        ExamItemInfoRequest examItemInfoRequest = buildExamItemInfoRequest(reportViewExamData);

                        // 优 3 (修正): 使用当前检查项的 ID (examItemCode) 和正确的 patientId/departId
                        Integer patientId = Integer.valueOf(reportViewExamData.getPatientId());
                        Integer departId = Integer.valueOf(deptInfoRequest.getDeptId());
                        Integer examItemId = Integer.valueOf(reportViewExamData.getExamItemCode()); // 使用正确的 examItemId

                        // !!! 性能警告：以下是 N+1 查询，应在下一步中解决 !!!
                        // 查询 pacs 检查结果
                        List<ReportViewExamItemSign> reportViewExamItemSignList = finalExamItemSignMap.getOrDefault(
                                reportViewExamData.getIdPatientExamItem(), Collections.emptyList());
                        if (CollUtil.isNotEmpty(reportViewExamItemSignList)) {
                            String examItemSign = reportViewExamItemSignList.stream()
                                    .map(ReportViewExamItemSign::getSignValue)
                                    .filter(Strings::isNotBlank).collect(Collectors.joining("\n"));
                            if (Strings.isNotBlank(examItemSign)) {
                                examItemInfoRequest.setExamItemView(examItemSign);
                            }
                        }


                        // 查询体检人检查图片
                        List<ReportViewExamItemPicture> reportViewExamItemPictureList = finalExamItemPictureMap.getOrDefault(
                                patientId + "-" + departId + "-" + examItemId, Collections.emptyList());
                        List<ExamItemCheckUrl> examItemCheckUrls = reportViewExamItemPictureList.stream()
                                .map(picture -> {
                                    ExamItemCheckUrl url = new ExamItemCheckUrl();
                                    url.setExamCheckFileUrl(picture.getExamCheckFile());
                                    url.setExamCheckFileName(extractExamCheckFileName(picture.getExamCheckFile()));
                                    url.setExamCheckFileType(picture.getExamCheckFileType());
                                    return url;
                                }).collect(Collectors.toList());

                        examItemInfoRequest.setExamItemCheckUrls(examItemCheckUrls);
                        examItemInfoRequests.add(examItemInfoRequest);
                    }); // --- 检查项循环结束 ---

                    feeItemInfoRequest.setExamItemInfos(examItemInfoRequests);
                    feeItemInfoRequests.add(feeItemInfoRequest);
                }); // --- 收费项循环结束 ---

                deptInfoRequest.setFeeItemInfos(feeItemInfoRequests);
                deptInfoRequests.add(deptInfoRequest);
            }); // --- 科室循环结束 ---

            // 处理个人结论数据
            List<ReportViewConclusionData> viewConclusionData = conclusionDataMap.getOrDefault(patientCode, Collections.emptyList());
            List<ConclusionAndSuggest> conclusionAndSuggestList = viewConclusionData.stream()
                    .map(item -> {
                        ConclusionAndSuggest conclusionAndSuggest = new ConclusionAndSuggest();
                        conclusionAndSuggest.setConclusionName(item.getConclusionName());
                        conclusionAndSuggest.setSuggest(item.getConclusionSuggest());
                        if (item.getConclusionOrder() != null) {
                            conclusionAndSuggest.setConclusionOrder(Integer.parseInt(item.getConclusionOrder()));
                        }
                        conclusionAndSuggest.setType(item.getConclusionType());
                        return conclusionAndSuggest;
                    }).collect(Collectors.toList());

            patientInfoRequest.setConclusionAndSuggest(conclusionAndSuggestList);
            patientInfoRequest.setDeptInfos(deptInfoRequests);
            patientInfoRequests.add(patientInfoRequest);
        }); // --- 患者循环结束 ---

        attachPatientPics(patientInfoRequests);
        return patientInfoRequests;
    }

    static List<ReportViewExamItemSign> mergeExamItemSigns(List<ReportViewExamData> examDataList,
                                                           List<ReportViewExamItemSign> fallbackExamItemSigns) {
        List<ReportViewExamItemSign> preferredSigns = examDataList.stream()
                .filter(e -> StrUtil.isNotBlank(e.getExamItemView()))
                .map(e -> {
                    ReportViewExamItemSign sign = new ReportViewExamItemSign();
                    sign.setIdPatient(e.getPatientId());
                    sign.setIdExamItem(e.getExamItemCode());
                    sign.setIdPatientExamItem(e.getIdPatientExamItem());
                    sign.setSignValue(e.getExamItemView());
                    return sign;
                })
                .distinct()
                .collect(Collectors.toList());

        Set<Integer> preferredPatientExamItemIds = preferredSigns.stream()
                .map(ReportViewExamItemSign::getIdPatientExamItem)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<ReportViewExamItemSign> mergedSigns = new ArrayList<>(preferredSigns);
        if (CollUtil.isNotEmpty(fallbackExamItemSigns)) {
            fallbackExamItemSigns.stream()
                    .filter(sign -> sign.getIdPatientExamItem() != null)
                    .filter(sign -> !preferredPatientExamItemIds.contains(sign.getIdPatientExamItem()))
                    .forEach(mergedSigns::add);
        }
        return mergedSigns;
    }

    private void attachPatientPics(List<PatientInfoRequest> patientInfoRequests) {
        if (CollUtil.isEmpty(patientInfoRequests)) {
            return;
        }

        List<String> patientCodes = patientInfoRequests.stream()
                .map(PatientInfoRequest::getPatientCode)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(patientCodes)) {
            return;
        }

        List<ReportViewPatientPic> patientPics = syncExamDataMapper.queryPatientPicsByPatientCodes(patientCodes);
        if (CollUtil.isEmpty(patientPics)) {
            return;
        }

        Map<String, byte[]> picByPatientCode = new HashMap<>();
        for (ReportViewPatientPic patientPic : patientPics) {
            if (patientPic != null && StrUtil.isNotBlank(patientPic.getPatientCode())) {
                picByPatientCode.put(patientPic.getPatientCode(), patientPic.getPic());
            }
        }
        for (PatientInfoRequest patientInfoRequest : patientInfoRequests) {
            if (picByPatientCode.containsKey(patientInfoRequest.getPatientCode())) {
                patientInfoRequest.setPic(picByPatientCode.get(patientInfoRequest.getPatientCode()));
            }
        }
    }


    private PatientInfoRequest buildPatientInfoRequest(ReportViewExamData data) {
        PatientInfoRequest patientInfoRequest = new PatientInfoRequest();
        patientInfoRequest.setPatientDisplayInfoFromWj(true);
        patientInfoRequest.setPhysicalInfoPresent(data.getPhysicalInfoPresent());
        patientInfoRequest.setTaskName(data.getTaskName());
        patientInfoRequest.setPatientId(data.getPatientCode());
        patientInfoRequest.setPatientCode(data.getPatientCode());
        patientInfoRequest.setPatientName(data.getPatientName());
        patientInfoRequest.setAge(data.getAge());
        patientInfoRequest.setGender(data.getSex());
        patientInfoRequest.setPhone(data.getPhone());
        patientInfoRequest.setMarried(data.getMarried());
        patientInfoRequest.setIdCard(data.getIdCard());
        patientInfoRequest.setCardType(data.getCardType());
        patientInfoRequest.setPhysicalTypes(data.getPhysicalTypes());
        patientInfoRequest.setRegisterUserId(data.getRegisterUserId());
        patientInfoRequest.setRegisterName(data.getRegisterName());
        patientInfoRequest.setRegisterTime(data.getRegisterTime());
        patientInfoRequest.setStatus("5");
        patientInfoRequest.setThirdUniquePatientNumber(data.getHisPatientId());
        patientInfoRequest.setStartExamTime(data.getStartExamTime());
        patientInfoRequest.setOrgName(data.getOrgName());
        patientInfoRequest.setPositionStatus(data.getPositionStatus());
        patientInfoRequest.setIsReExamSign(data.getIsReExamSign());
        patientInfoRequest.setPhysicalTypesName(data.getPhysicalTypeName());
        patientInfoRequest.setFirstInspectionDoctorId(data.getIdFinalExam() == null ? null : String.valueOf(data.getIdFinalExam()));
        patientInfoRequest.setFirstInspectionDoctorName(data.getFinalExamName() == null ? null : data.getFinalExamName());
        patientInfoRequest.setFirstInspectionTime(data.getFinalExamTime() == null ? null : data.getFinalExamTime());
        patientInfoRequest.setFinalInspectionDoctorId(data.getIdFinalJudgment() == null ? null : String.valueOf(data.getIdFinalJudgment()));
        patientInfoRequest.setFinalInspectionDoctorName(data.getFinalJudgmentName() == null ? null : data.getFinalJudgmentName());
        patientInfoRequest.setFinalInspectionTime(data.getFinalJudgmentTime() == null ? null : data.getFinalJudgmentTime());
        patientInfoRequest.setPatientLevel(data.getIdPatientLevel() == null ? null : data.getIdPatientLevel());
        patientInfoRequest.setGroupName(data.getGroupName() == null ? null : data.getGroupName());
        patientInfoRequest.setCheckFinishTime(data.getCheckFinishTime() == null ? null : data.getCheckFinishTime());
        // 院区：体软 VocaPatient.District → 主检 vocapatient.HospitalCode
        patientInfoRequest.setHospitalCode(data.getPatientDistrict());
        return patientInfoRequest;
    }

    private String extractExamCheckFileName(String fileUrl) {
        if (StrUtil.isBlank(fileUrl)) {
            return null;
        }
        String withoutQuery = fileUrl;
        int queryIndex = withoutQuery.indexOf('?');
        if (queryIndex >= 0) {
            withoutQuery = withoutQuery.substring(0, queryIndex);
        }
        int slashIndex = withoutQuery.lastIndexOf('/');
        return slashIndex >= 0 ? withoutQuery.substring(slashIndex + 1) : withoutQuery;
    }

    private DeptInfoRequest buildDeptInfoRequest(ReportViewExamData data) {
        DeptInfoRequest deptInfoRequest = new DeptInfoRequest();
        deptInfoRequest.setDeptCode(data.getDeptCode());
        deptInfoRequest.setDeptId(data.getDeptCode());
        deptInfoRequest.setDeptName(data.getDeptName());
        deptInfoRequest.setDepartType(data.getDeptType());
        deptInfoRequest.setNote(data.getDeptNote());
        deptInfoRequest.setSummary(data.getDeptSummary());
        deptInfoRequest.setSummaryTime(data.getDeptSummaryTime());
        deptInfoRequest.setDeptOperatorName(data.getDeptOperatorName());
        deptInfoRequest.setDeptOperatorId(data.getDeptOperatorId());
        if (data.getDeptDisplayOrder() != null) {
            deptInfoRequest.setSortNo(String.valueOf(data.getDeptDisplayOrder()));
        }
        return deptInfoRequest;
    }

    private FeeItemInfoRequest buildFeeItemInfoRequest(ReportViewExamData data) {
        FeeItemInfoRequest feeItemInfoRequest = new FeeItemInfoRequest();
        feeItemInfoRequest.setFeeItemCode(data.getFeeItemCode());
        feeItemInfoRequest.setFeeItemId(data.getFeeItemCode());
        feeItemInfoRequest.setFeeItemName(data.getFeeItemName());
        feeItemInfoRequest.setIsExamine(data.getIsExamine());
        feeItemInfoRequest.setExamineReason(data.getExamineReason());
        // 院区：体软 DictFeeItem.District → 主检 DictFeeItem.HospitalCode
        feeItemInfoRequest.setDistrict(data.getFeeItemDistrict());
        if (data.getFeeItemDisplayOrder() != null) {
            feeItemInfoRequest.setSortNo(String.valueOf(data.getFeeItemDisplayOrder()));
        }
        return feeItemInfoRequest;
    }

    private ExamItemInfoRequest buildExamItemInfoRequest(ReportViewExamData data) {
        ExamItemInfoRequest examItemInfoRequest = new ExamItemInfoRequest();
        examItemInfoRequest.setExamItemId(data.getExamItemCode());
        examItemInfoRequest.setExamItemName(data.getExamItemName());
        examItemInfoRequest.setUnit(data.getUnit());
        examItemInfoRequest.setExamItemValue(data.getExamItemValue());
        examItemInfoRequest.setRangeValue(data.getRange());
        examItemInfoRequest.setExamItemLisTag(data.getLisTag());
        examItemInfoRequest.setExamItemNote(data.getExceptionFlag());
        examItemInfoRequest.setExamItemView(data.getExamItemView());
        examItemInfoRequest.setIdPatientExamItem(data.getIdPatientExamItem());
        if (data.getExamItemDisplayOrder() != null) {
            examItemInfoRequest.setSortNo(String.valueOf(data.getExamItemDisplayOrder()));
        }
        return examItemInfoRequest;
    }


    @Transactional(rollbackFor = Exception.class)
    public VocaPatient importPatientResult(PatientInfoRequest patientInfoRequest) throws InterruptedException {

        VocaPatient vocapatient = null;

        long start = System.currentTimeMillis();

        // 1. 计算新分科数据的MD5
        List<DeptInfoRequest> deptInfos = patientInfoRequest.getDeptInfos();
        String newMd5 = buildStableDeptInfoMd5(deptInfos);

        // 2. 查询体检人员是否已存在
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientThirdCode", patientInfoRequest.getPatientCode());
        VocaPatient vocapatientOld = vocapatientMapper.selectOneByExample(example);

        // 报告正在重跑或已在重跑队列（canPushReport=1 / isRunning=1），跳过同步
        if (isRerunningOrQueued(vocapatientOld)) {
            log.info("体检编号[{}]正在重跑或已在重跑队列，跳过同步", vocapatientOld.getPatientCode());
            return vocapatientOld;
        }

        // 3. 判断IsRejectSave标志（简化原三重条件）
        if (vocapatientOld != null) {
            syncPatientDisplayInfo(vocapatientOld, patientInfoRequest);
        }
        boolean isRejectSave = vocapatientOld != null && "1".equals(vocapatientOld.getIsRejectSave());

        // 4. 已存在体检人的处理
        if (null != vocapatientOld) {
            String oldMd5 = vocapatientOld.getThirdReportMd5();
            Md5SyncAction action;
            if (StrUtil.isNotBlank(oldMd5) && !isPrefixedStoredMd5(oldMd5)) {
                // 存量是历史旧算法MD5：用旧算法对本次入参重算一次，做一次性升级判定（不影响历史数据）
                action = classifyMd5Action(oldMd5, newMd5, buildLegacyDeptInfoMd5(deptInfos));
            } else {
                action = classifyMd5Action(oldMd5, newMd5, null);
            }

            if (action == Md5SyncAction.NO_CHANGE) {
                // 4a. MD5一致（新格式带前缀）→ 分科数据无变化，直接返回
                syncPatientPicIfChanged(vocapatientOld, patientInfoRequest);
                return vocapatientOld;
            }

            if (action == Md5SyncAction.BACKFILL) {
                // 4b. 历史数据无MD5 → 仅补录MD5（新格式），不触发重新导入
                log.info("体检编号【{}】历史数据无MD5，补录MD5：{}", patientInfoRequest.getPatientCode(), prefixedMd5(newMd5));
                updateStoredReportMd5(vocapatientOld, newMd5, patientInfoRequest.getPic());
                return vocapatientOld;
            }

            if (action == Md5SyncAction.UPGRADE_ONLY) {
                // 4b'. 存量是历史旧算法MD5且本次业务数据未变化 → 仅升级为新格式MD5，不清理分科、不触发重跑
                log.info("体检编号【{}】历史MD5升级为业务白名单算法，旧MD5：{}，新MD5：{}",
                        patientInfoRequest.getPatientCode(), oldMd5, prefixedMd5(newMd5));
                updateStoredReportMd5(vocapatientOld, newMd5, patientInfoRequest.getPic());
                return vocapatientOld;
            }

            // 4c. MD5不一致，清理旧分科数据（不删除体检人基本信息）
            log.info("体检编号【{}】分科数据MD5不一致，旧MD5：{}，新MD5：{}", patientInfoRequest.getPatientCode(), oldMd5, prefixedMd5(newMd5));
            clearPatientDeptData(vocapatientOld.getIdPatient(), isRejectSave);
        }

        // 5. 设置操作人
        Operate operate = new Operate();
        operate.setIdOperate(operateId);
        operate.setOperateName(operateName);
        ThreadLocalUtil.setOperate(operate);

        // 6. 身份信息处理
        if (vocapatientOld == null) {
            // 全新体检人 → 新建
            vocapatient = savePatientInfo(patientInfoRequest);
        } else {
            // 已存在体检人 → 更新身份信息
            updatePatientInfo(vocapatientOld, patientInfoRequest);
            vocapatient = vocapatientOld;
        }
        log.info("体检编号【{}】人员信息：{}", vocapatient.getPatientCode(), JSON.toJSONString(vocapatient));

        // 7. 科室、检查项入录
        Set<Integer> departIds = saveDepartInfo(vocapatient.getIdPatient(), patientInfoRequest);
        log.info("科室数量：{}，分科数据：{}", departIds.size(), JSON.toJSONString(patientInfoRequest.getDeptInfos()));

        // 8. 同步问卷数据（不参与MD5计算，失败不阻断主流程）
        syncQuestionnaireFromWj(vocapatient);

        // F08-I02：职业检数据（人员职业资料、电测听）。跟随分科数据同步流程，在 step9 状态更新之前触发 ——
        // step9 会把 canPushReport 置为 1（已录入），而职业检同步将 canPushReport=1 判定为“重跑中”而跳过，
        // 放在 step9 之后会整批被跳过。失败不阻断主流程（helper 内部已捕获异常）。
        syncOccupationalPatientData(Collections.singletonList(patientInfoRequest.getPatientCode()));


        VocaPatient newVocapatient = new VocaPatient();
        if (Objects.equals(patientInfoRequest.getIsCalendarData(), 1)){
            // 插入结论
            insertConclusions(vocapatient.getIdPatient(), patientInfoRequest);
            // 插入主检、终审信息
            setFinalExam(newVocapatient, patientInfoRequest);
            newVocapatient.setIdPatient(vocapatient.getIdPatient());
            newVocapatient.setCanPushReport(PushReportStatusEnum.ENTERED.getStatus());
            newVocapatient.setPatientCode(vocapatient.getPatientThirdCode());
            newVocapatient.setIsState("8");
            newVocapatient.setIsCalendarData(1);
            newVocapatient.setThirdReportMd5(prefixedMd5(newMd5));
            vocapatientMapper.updateByPrimaryKeySelective(newVocapatient);
            long end = System.currentTimeMillis();
            log.info("身份信息入录耗时：{}秒", (end - start) / 1000);
            // 历年数据处理后直接返回
            return vocapatient;
        }
        // 9. 更新体检人报告状态 + MD5持久化
        newVocapatient.setIdPatient(vocapatient.getIdPatient());
        // 根据是否保留数据，设置是否重跑报告
        newVocapatient.setCanPushReport(isRejectSave ? PushReportStatusEnum.CAN_PUSH.getStatus() : PushReportStatusEnum.ENTERED.getStatus());
        newVocapatient.setPatientCode(vocapatient.getPatientThirdCode());
        newVocapatient.setThirdReportMd5(prefixedMd5(newMd5));
        newVocapatient.setIsState("5");
        // 如果之前打回过分科，重置打回标志
        if (vocapatientOld != null && "1".equals(vocapatientOld.getDeptRejectFlag())) {
            newVocapatient.setDeptRejectFlag("0");
        }
        vocapatientMapper.updateByPrimaryKeySelective(newVocapatient);

        long end = System.currentTimeMillis();
        log.info("身份信息入录耗时：{}秒", (end - start) / 1000);
        try {
            redisUtil.set(reportCacheKey + ":" + patientInfoRequest.getPatientCode(), JSONObject.toJSONString(patientInfoRequest), EXPIRE_TIME);
        } catch (Exception e) {
            log.error("{}报告数据缓存失败", patientInfoRequest.getPatientCode());
        }

        return vocapatient;
    }

    private void setFinalExam(VocaPatient newVocapatient, PatientInfoRequest patientInfoRequest) {
        newVocapatient.setFinalExamTime(patientInfoRequest.getFirstInspectionTime());
        newVocapatient.setFinalExamName(patientInfoRequest.getFirstInspectionDoctorName());
        if (NumberUtil.isNumber(patientInfoRequest.getFirstInspectionDoctorId())) {
            // 查询用户id
            Example userExample = new Example(DictUser.class);
            userExample.createCriteria().andEqualTo("thirdIdUser", patientInfoRequest.getFirstInspectionDoctorId());
            List<DictUser> dictUsers = dictUserMapper.selectByExample(userExample);
            if (CollUtil.isNotEmpty(dictUsers)) {
                DictUser dictUser = dictUsers.get(0);
                newVocapatient.setIdFinalExam(dictUser.getIdUser());
                newVocapatient.setFinalExamName(dictUser.getUsername());
            }
        }
        newVocapatient.setFinalJudgmentName(patientInfoRequest.getFinalInspectionDoctorName());
        newVocapatient.setFinalJudgmentTime(patientInfoRequest.getFinalInspectionTime());
        if(NumberUtil.isNumber(patientInfoRequest.getFinalInspectionDoctorId())){
            // 查询用户id
            Example userExample = new Example(DictUser.class);
            userExample.createCriteria().andEqualTo("thirdIdUser", patientInfoRequest.getFinalInspectionDoctorId());
            List<DictUser> dictUsers = dictUserMapper.selectByExample(userExample);
            if (CollUtil.isNotEmpty(dictUsers)) {
                DictUser dictUser = dictUsers.get(0);
                newVocapatient.setIdFinalJudgment(dictUser.getIdUser());
                newVocapatient.setFinalJudgmentName(dictUser.getUsername());
            }
        }
    }

    /**
     * 分科数据MD5（业务白名单算法，新格式）。
     *
     * <p>仅计算入录时会写入 Voca 业务表（VocaPatientDepart/FeeItem/ExamItem 及其图片、签名表）的业务字段；
     * 字典/展示类字段通过 {@link Md5Exclude} 标注后自动排除，字典变更不会导致存量报告批量清分科、批量重跑。</p>
     *
     * <p>序列化复用 fastjson bean 序列化（与历史旧算法同源），通过 {@link PropertyFilter} 在输出时剔除
     * {@link Md5Exclude} 标注字段；各层列表先按关联ID/附件URL稳定排序，保证查询/返回顺序变化时 MD5 不变。
     * 注意：bean 字段输出顺序由 fastjson 内部决定，升级 fastjson/JDK 若导致序列化顺序变化会使新算法MD5整体
     * 变化一次（届时存量已带 v2: 前缀，会按业务变更触发一次全量重算，需评估后再升级依赖）。</p>
     */
    public static String buildStableDeptInfoMd5(List<DeptInfoRequest> deptInfos) {
        return MD5Util.getMD5(buildBusinessDeptInfoJson(deptInfos));
    }

    static String buildBusinessDeptInfoJson(List<DeptInfoRequest> deptInfos) {
        List<DeptInfoRequest> stableDeptInfos = cloneDeptInfos(deptInfos);

        stableDeptInfos.sort(Comparator.comparing(dept -> stableId(dept.getDeptId())));
        for (DeptInfoRequest deptInfo : stableDeptInfos) {
            sortFeeItemInfos(deptInfo.getFeeItemInfos());
        }

        return JSON.toJSONString(stableDeptInfos, MD5_BUSINESS_FILTER);
    }

    /**
     * 分科MD5输出过滤器：剔除被 {@link Md5Exclude} 标注的字段。
     *
     * <p>fastjson 回调时 name 为序列化属性名（当前各标注字段均使用 Lombok 默认 getter，属性名与字段名一致），
     * 因此按"类 → 被标注字段名集合"匹配即可。</p>
     */
    private static final PropertyFilter MD5_BUSINESS_FILTER = (source, name, value) ->
            source == null || !md5ExcludedFieldNames(source.getClass()).contains(name);

    /**
     * 按类缓存 {@link Md5Exclude} 标注字段名集合，注解判定仅在该类型首次出现时反射一次。
     */
    private static final Map<Class<?>, Set<String>> MD5_EXCLUDED_FIELD_NAMES_CACHE = new ConcurrentHashMap<>();

    private static Set<String> md5ExcludedFieldNames(Class<?> type) {
        Set<String> cached = MD5_EXCLUDED_FIELD_NAMES_CACHE.get(type);
        if (cached == null) {
            cached = Collections.unmodifiableSet(Arrays.stream(type.getDeclaredFields())
                    .filter(field -> field.isAnnotationPresent(Md5Exclude.class))
                    .map(Field::getName)
                    .collect(Collectors.toSet()));
            MD5_EXCLUDED_FIELD_NAMES_CACHE.put(type, cached);
        }
        return cached;
    }

    /**
     * 历史分科数据MD5（完整序列化 DeptInfoRequest，仅做排序稳定化）。
     *
     * <p>仅供存量旧算法MD5的一次性升级判定使用：存量值不带版本前缀时，用本方法对本次入参重算并与存量比对，
     * 一致则业务数据未变、仅把存量升级为新格式值；升级后存量带前缀，不再进入本逻辑。</p>
     */
    static String buildLegacyDeptInfoMd5(List<DeptInfoRequest> deptInfos) {
        return MD5Util.getMD5(buildLegacyDeptInfoJson(deptInfos));
    }

    static String buildLegacyDeptInfoJson(List<DeptInfoRequest> deptInfos) {
        List<DeptInfoRequest> stableDeptInfos = cloneDeptInfos(deptInfos);

        stableDeptInfos.sort(Comparator.comparing(dept -> stableId(dept.getDeptId())));
        for (DeptInfoRequest deptInfo : stableDeptInfos) {
            sortFeeItemInfos(deptInfo.getFeeItemInfos());
        }

        return JSON.toJSONString(stableDeptInfos);
    }

    private static List<DeptInfoRequest> cloneDeptInfos(List<DeptInfoRequest> deptInfos) {
        return JSON.parseArray(
                JSON.toJSONString(deptInfos != null ? deptInfos : new ArrayList<>()),
                DeptInfoRequest.class);
    }

    /**
     * 存量分科MD5判定动作。
     */
    enum Md5SyncAction {
        /** 存量MD5（新格式）与本次一致，无需处理 */
        NO_CHANGE,
        /** 存量无MD5，仅补录 */
        BACKFILL,
        /** 存量是历史旧算法MD5且本次业务数据未变化，仅升级存量MD5，不清理分科 */
        UPGRADE_ONLY,
        /** 业务数据确有变化，按现状清理并重新导入 */
        NEED_REIMPORT
    }

    /**
     * 新格式MD5统一前缀，用于与历史旧算法MD5区分并实现一次性升级。
     */
    static final String MD5_PREFIX = "v2:";

    static String prefixedMd5(String md5) {
        return MD5_PREFIX + md5;
    }

    private static boolean isPrefixedStoredMd5(String storedMd5) {
        return storedMd5 != null && storedMd5.startsWith(MD5_PREFIX);
    }

    /**
     * 分科MD5变更判定（纯函数，便于单测）。
     *
     * @param storedMd5 存量MD5（可能为 null/空、新格式带前缀、或历史旧算法值）
     * @param newMd5    本次入参按新算法（业务白名单）计算的MD5
     * @param legacyMd5 本次入参按历史旧算法计算的MD5（仅当存量是历史旧算法值时有意义）
     */
    static Md5SyncAction classifyMd5Action(String storedMd5, String newMd5, String legacyMd5) {
        if (StrUtil.isBlank(storedMd5)) {
            return Md5SyncAction.BACKFILL;
        }
        if (isPrefixedStoredMd5(storedMd5)) {
            return StrUtil.equals(storedMd5.substring(MD5_PREFIX.length()), newMd5)
                    ? Md5SyncAction.NO_CHANGE : Md5SyncAction.NEED_REIMPORT;
        }
        // 兼容曾被普通同步路径错误保存为无前缀新算法值的数据：只补前缀，不清理分科。
        if (StrUtil.equals(storedMd5, newMd5)) {
            return Md5SyncAction.UPGRADE_ONLY;
        }
        // 历史旧算法值：与本次旧算法重算一致 → 业务数据未变，仅升级；否则视为业务变化
        return StrUtil.equals(storedMd5, legacyMd5)
                ? Md5SyncAction.UPGRADE_ONLY : Md5SyncAction.NEED_REIMPORT;
    }

    private void updateStoredReportMd5(VocaPatient vocaPatient, String newMd5, byte[] newPic) {
        VocaPatient updateMd5 = new VocaPatient();
        updateMd5.setIdPatient(vocaPatient.getIdPatient());
        updateMd5.setThirdReportMd5(prefixedMd5(newMd5));
        if (isPicChanged(vocaPatient.getPic(), newPic)) {
            updateMd5.setPic(newPic);
        }
        vocapatientMapper.updateByPrimaryKeySelective(updateMd5);
    }

    private static void sortFeeItemInfos(List<FeeItemInfoRequest> feeItemInfos) {
        if (feeItemInfos == null) {
            return;
        }

        feeItemInfos.sort(Comparator.comparing(feeItem -> stableId(feeItem.getFeeItemId())));
        for (FeeItemInfoRequest feeItemInfo : feeItemInfos) {
            List<ExamItemInfoRequest> examItemInfos = feeItemInfo.getExamItemInfos();
            if (examItemInfos != null) {
                examItemInfos.sort(Comparator.comparing(examItem -> stableId(examItem.getExamItemId())));
                for (ExamItemInfoRequest examItemInfo : examItemInfos) {
                    if (examItemInfo.getExamItemCheckUrls() != null) {
                        examItemInfo.getExamItemCheckUrls().sort(Comparator
                                .comparing((ExamItemCheckUrl url) -> stableId(url.getExamCheckFileUrl()))
                                .thenComparing(url -> stableId(url.getExamCheckFileType()))
                                .thenComparing(url -> stableId(url.getExamCheckFileName())));
                    }
                }
            }
        }
    }

    private static String stableId(String id) {
        return id == null ? "" : id;
    }

    private void syncPatientPicIfChanged(VocaPatient vocapatientOld, PatientInfoRequest patientInfoRequest) {
        if (!isPicChanged(vocapatientOld.getPic(), patientInfoRequest.getPic())) {
            return;
        }
        VocaPatient updatePic = new VocaPatient();
        updatePic.setIdPatient(vocapatientOld.getIdPatient());
        updatePic.setPic(patientInfoRequest.getPic());
        vocapatientMapper.updateByPrimaryKeySelective(updatePic);
        vocapatientOld.setPic(patientInfoRequest.getPic());
    }

    private boolean isPicChanged(byte[] oldPic, byte[] newPic) {
        return newPic != null && !Arrays.equals(oldPic, newPic);
    }

    /**
     * 报告是否正在重跑或已在重跑队列：canPushReport=1 在重跑队列，isRunning=1 正在重跑
     */
    private boolean isRerunningOrQueued(VocaPatient vocaPatient) {
        return vocaPatient != null
                && (Objects.equals(vocaPatient.getCanPushReport(), 1)
                || Objects.equals(vocaPatient.getIsRunning(), 1));
    }

    private void syncPatientDisplayInfo(VocaPatient patient, PatientInfoRequest source) {
        if (Boolean.TRUE.equals(source.getPatientDisplayInfoFromWj())) {
            patientDisplayInfoSync.syncExisting(patient, source);
        }
    }

    private boolean shouldSyncPatientResult(PatientInfoRequest patientInfoRequest) {
        // 这里复用正式导入时同一套稳定 MD5 算法，确保“预判结果”和“真实导入判断”一致。
        String newMd5 = buildStableDeptInfoMd5(patientInfoRequest.getDeptInfos());
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientThirdCode", patientInfoRequest.getPatientCode());
        VocaPatient existingPatient = vocapatientMapper.selectOneByExample(example);
        if (existingPatient == null) {
            return true;
        }

        // 报告正在重跑或已在重跑队列（canPushReport=1 / isRunning=1），跳过同步
        if (isRerunningOrQueued(existingPatient)) {
            log.info("体检编号[{}]正在重跑或已在重跑队列，跳过同步", existingPatient.getPatientCode());
            return false;
        }

        String oldMd5 = existingPatient.getThirdReportMd5();
        if (StrUtil.isBlank(oldMd5) || !isPrefixedStoredMd5(oldMd5)) {
            // 无MD5（需补录）或为历史旧算法MD5（需一次性升级判定）→ 均进入正式导入处理
            return true;
        }
        // 新格式（带前缀）：直接比较业务MD5；图片变化仍视为需同步
        return !StrUtil.equals(oldMd5.substring(MD5_PREFIX.length()), newMd5)
                || isPicChanged(existingPatient.getPic(), patientInfoRequest.getPic())
                || (Boolean.TRUE.equals(patientInfoRequest.getPatientDisplayInfoFromWj())
                    && patientDisplayInfoSync.hasChanges(existingPatient, patientInfoRequest));
    }


    /**
     * 直接检查体软字典链路，补齐主检缺失的科室、收费项、检查项和收费项检查项映射。
     *
     * <p>数据来源是 wj 体软库 DictDepart、DictFeeItem、DictFee_Exam、DictExamItem，
     * 只处理已经存在收费项-检查项关联的完整字典链路；不再依赖报告拉取、报告明细组装或
     * VocaPatient* 业务明细。</p>
     *
     * <p>这里只补齐 tr 库 DictDepart、DictFeeItem、DictExamItem、DictFee_Exam 字典相关数据，
     * 不写入 VocaPatientDepart、VocaPatientFeeItem、VocaPatientExamItem 等体检人业务明细。</p>
     *
     * <p>检查项查漏按“科室-收费项-检查项”组合判断：同科室同名检查项若已关联当前收费项则复用；
     * 若未关联当前收费项，则新增当前收费项对应的检查项并补 DictFee_Exam 关系。这样允许不同收费项
     * 下存在同名检查项。</p>
     *
     * <p>注意：收费项当前仍按“科室-收费项名称”定位；如果同一科室下存在业务含义不同但名称相同的
     * 收费项，需要先清理字典或后续改为按第三方收费项编码定位。</p>
     */
    public Map<String, Integer> completeMissingDictByWjDictData() {
        Map<String, Integer> result = createDictCompleteResult();
        List<ReportViewExamData> examDataList = syncExamDataMapper.selectDictCompleteSourceFromWjDictData();
        if (CollUtil.isEmpty(examDataList)) {
            log.info("体软字典链路未查询到需要补齐的字典数据");
            return result;
        }
        result.put("examDataCount", examDataList.size());
        log.info("体软字典链路补齐字典开始，待处理字典组合数：{}", examDataList.size());

        TransactionTemplate transactionTemplate = new TransactionTemplate(trTransactionManager);
        for (List<ReportViewExamData> batch : Lists.partition(examDataList, PATIENT_CODE_BATCH_SIZE)) {
            Map<String, Integer> batchResult = createDictCompleteResult();
            transactionTemplate.execute(status -> {
                for (ReportViewExamData examData : batch) {
                    completeDictByPatientExamData(examData, batchResult);
                }
                return null;
            });
            mergeDictCompleteResult(result, batchResult);
        }
        log.info("体软字典链路补齐字典完成：{}", result);
        return result;
    }

    private void completeDictByPatientExamData(ReportViewExamData examData, Map<String, Integer> result) {
        if (examData == null) {
            return;
        }
        if (!isEnabledExamItem(examData)) {
            incrementDictCompleteResult(result, "skipInvalidExamItem");
            log.info("体软检查项已失效，跳过字典补齐：examItemCode={}, examItemName={}, state={}",
                    examData.getExamItemCode(), examData.getExamItemName(), examData.getExamItemState());
            return;
        }
        DeptInfoRequest deptInfoRequest = buildDeptInfoRequest(examData);
        if (StrUtil.isBlank(deptInfoRequest.getDepartType()) && isLikelyLisExamData(examData)) {
            deptInfoRequest.setDepartType("LIS");
        }
        DictDepart dictDepart = completeDepartDict(deptInfoRequest, result);
        if (dictDepart == null) {
            return;
        }
        FeeItemInfoRequest feeItemInfoRequest = buildFeeItemInfoRequest(examData);
        DictFeeItem dictFeeItem = completeSingleFeeItemDict(dictDepart.getIdDepart(), feeItemInfoRequest, result);
        if (dictFeeItem == null) {
            return;
        }
        ExamItemInfoRequest examItemInfoRequest = buildExamItemInfoRequest(examData);
        completeSingleExamItemDict(dictFeeItem, examItemInfoRequest, deptInfoRequest, result);
    }

    private boolean isEnabledExamItem(ReportViewExamData examData) {
        String examItemState = StrUtil.trim(examData.getExamItemState());
        return StrUtil.isBlank(examItemState) || "1".equals(examItemState);
    }

    private boolean isLikelyLisExamData(ReportViewExamData examData) {
        return StrUtil.isNotBlank(examData.getUnit())
                || StrUtil.isNotBlank(examData.getRange())
                || StrUtil.isNotBlank(examData.getLisTag());
    }

    /**
     * 判断是否需要更新智能主检科室关联的体软科室ID。
     *
     * <p>体软切换新项目后，可能沿用原科室名称，但重新生成 ID_Depart。
     * 智能主检按科室名称复用已有 DictDepart 时，如果只在 ThirdIdDepart 为空时补值，
     * 会一直保留旧项目的科室ID，导致打回分科、科室小结回传等功能仍请求旧科室。
     * 因此，同名科室传入的最新ID非空且与原值不一致时，需要覆盖 ThirdIdDepart。</p>
     *
     * <p>新ID为空时不更新，避免用无效数据覆盖已有的有效关联。</p>
     */
    static boolean shouldUpdateThirdIdDepart(String oldThirdIdDepart, String newThirdIdDepart) {
        return StrUtil.isNotBlank(newThirdIdDepart)
                && !StrUtil.equals(oldThirdIdDepart, newThirdIdDepart);
    }

    private DictDepart completeDepartDict(DeptInfoRequest deptInfoRequest, Map<String, Integer> result) {
        if (StrUtil.isBlank(deptInfoRequest.getDeptId())) {
            throw new MyBusinessException(-1, "科室id不能为空");
        }
        if (StrUtil.isBlank(deptInfoRequest.getDeptName())) {
            throw new MyBusinessException(-1, "科室名称不能为空");
        }
        Example example = new Example(DictDepart.class);
        example.createCriteria().andEqualTo("departName", deptInfoRequest.getDeptName());
        DictDepart dictDepartOld = dictdepartMapper.selectOneByExample(example);
        if (dictDepartOld == null) {
            DictDepart dictdepart = new DictDepart();
            dictdepart.setIsState("1");
            dictdepart.setDepartType(deptInfoRequest.getDepartType());
            dictdepart.setDepartName(deptInfoRequest.getDeptName());
            dictdepart.setBriefCode(Py.codeOf(dictdepart.getDepartName()));
            dictdepart.setIdOperate(operateId);
            dictdepart.setOperateName(operateName);
            dictdepart.setOperateTime(DateUtil8.getNowTime_EN());
            dictdepart.setIsShow(1);
            dictdepart.setThirdIdDepart(deptInfoRequest.getDeptCode());
            dictdepart.setNote(deptInfoRequest.getNote());
            dictdepartMapper.insertSelective(dictdepart);
            incrementDictCompleteResult(result, "insertDepart");
            log.info("字典科室新增成功: {}", deptInfoRequest.getDeptName());
        // 字典同步：体软更换新项目后，同名科室的ID可能变化，需同步最新ThirdIdDepart。
        } else if (shouldUpdateThirdIdDepart(dictDepartOld.getThirdIdDepart(), deptInfoRequest.getDeptCode())) {
            DictDepart dictdepart = new DictDepart();
            dictdepart.setIdDepart(dictDepartOld.getIdDepart());
            dictdepart.setThirdIdDepart(deptInfoRequest.getDeptCode());
            dictdepart.setNote(deptInfoRequest.getNote());
            dictdepartMapper.updateByPrimaryKeySelective(dictdepart);
            incrementDictCompleteResult(result, "updateDepart");
            log.info("科室关联第三方科室id更新成功: {}, 原id: {}, 新id: {}",
                    deptInfoRequest.getDeptName(), dictDepartOld.getThirdIdDepart(), deptInfoRequest.getDeptCode());
        }

        DictDepart dictdepart = dictdepartMapper.selectOneByExample(example);
        if (StrUtil.isNotBlank(deptInfoRequest.getSortNo())) {
            String sortNo = deptInfoRequest.getSortNo();
            if (sortNo.matches("\\d+")) {
                if (!StrUtil.equals(dictdepart.getDisplayOrder(), sortNo)) {
                    dictdepart.setDisplayOrder(sortNo);
                    dictdepartMapper.updateByPrimaryKeySelective(dictdepart);
                    incrementDictCompleteResult(result, "updateDepart");
                    log.info("科室顺序更新成功: {},顺序：{}", deptInfoRequest.getDeptName(), sortNo);
                }
            } else {
                log.info("科室顺序非法，不为纯数字: {}，已跳过更新", sortNo);
            }
        }
        return dictdepart;
    }

    private DictFeeItem completeSingleFeeItemDict(Integer departId, FeeItemInfoRequest feeItemInfoRequest,
                                                  Map<String, Integer> result) {
        if (feeItemInfoRequest == null) {
            return null;
        }
        if (StrUtil.isBlank(feeItemInfoRequest.getFeeItemId())) {
            throw new MyBusinessException(-1, "收费项id不能为空");
        }
        if (StrUtil.isBlank(feeItemInfoRequest.getFeeItemName())) {
            throw new MyBusinessException(-1, "收费项名称不能为空");
        }
        Example example = new Example(DictFeeItem.class);
        example.createCriteria().andEqualTo("idDepart", departId)
                .andEqualTo("feeItemName", feeItemInfoRequest.getFeeItemName());
        DictFeeItem dictfeeitem = dictFeeItemMapper.selectOneByExample(example);
        if (dictfeeitem == null) {
            dictfeeitem = new DictFeeItem();
            dictfeeitem.setFeeItemName(feeItemInfoRequest.getFeeItemName());
            dictfeeitem.setBriefCode(Py.codeOf(feeItemInfoRequest.getFeeItemName()));
            dictfeeitem.setIdOperate(operateId);
            dictfeeitem.setOperateName(operateName);
            dictfeeitem.setIdDepart(departId);
            dictfeeitem.setOperateTime(DateUtil8.getNowTime_EN());
            dictfeeitem.setPrice(new BigDecimal(1.0));
            dictfeeitem.setLimitDiscount("0");
            dictfeeitem.setIsConsum("0");
            dictfeeitem.setIsState("1");
            fillThirdCodeIfBlank(dictfeeitem.getInterfaceCode1(), feeItemInfoRequest.getFeeItemCode(), dictfeeitem::setInterfaceCode1);
            // 院区：体软 DictFeeItem.District → 主检 DictFeeItem.HospitalCode
            applyHospitalCode(null, feeItemInfoRequest.getDistrict(), dictfeeitem::setHospitalCode);
            dictFeeItemMapper.insertSelective(dictfeeitem);
            incrementDictCompleteResult(result, "insertFeeItem");
            log.info("字典收费项:{} 新增成功", feeItemInfoRequest.getFeeItemName());
            dictfeeitem = dictFeeItemMapper.selectOneByExample(example);
        }
        // 外部编码为空时回填（不覆盖已有值）
        if (fillThirdCodeIfBlank(dictfeeitem.getInterfaceCode1(), feeItemInfoRequest.getFeeItemCode(), dictfeeitem::setInterfaceCode1)) {
            dictFeeItemMapper.updateByPrimaryKeySelective(dictfeeitem);
            log.info("字典收费项外部编码回填: {},外码：{}", dictfeeitem.getFeeItemName(), feeItemInfoRequest.getFeeItemCode());
        }
        // 院区：源有值时以三方值覆盖（与外部编码的"仅空值回填"策略不同，院区以三方为准）
        if (applyHospitalCode(dictfeeitem.getHospitalCode(), feeItemInfoRequest.getDistrict(), dictfeeitem::setHospitalCode)) {
            dictFeeItemMapper.updateByPrimaryKeySelective(dictfeeitem);
            log.info("字典收费项院区同步: {},院区：{}", dictfeeitem.getFeeItemName(), dictfeeitem.getHospitalCode());
        }
        if (StrUtil.isNotBlank(feeItemInfoRequest.getSortNo())) {
            String sortNo = feeItemInfoRequest.getSortNo();
            if (sortNo.matches("\\d+")) {
                if (!StrUtil.equals(dictfeeitem.getDisplayOrder(), sortNo)) {
                    dictfeeitem.setDisplayOrder(sortNo);
                    dictFeeItemMapper.updateByPrimaryKeySelective(dictfeeitem);
                    incrementDictCompleteResult(result, "updateFeeItem");
                    log.info("收费项顺序更新成功: {},顺序：{}", dictfeeitem.getFeeItemName(), sortNo);
                }
            } else {
                log.info("收费项顺序非法，不为纯数字: {}，已跳过更新", sortNo);
            }
        }
        return dictfeeitem;
    }

    /**
     * 外部编码（三方项目编码）回填：仅当目标为空、且源编码非空时写入，<b>不覆盖目标已有值</b>。
     *
     * <p>与其它医院包一致，把外码写在 DictFeeItem.InterfaceCode1 / VocaPatientFeeItem.thirdFeeCode /
     * DictExamItem.InterfaceCode1 / VocaPatientExamItem.InterfaceCode1 上；
     * 体软链路里的三方编码即体软项目 id（ID_FeeItem / ID_ExamItem）。</p>
     *
     * @param currentCode 目标当前值
     * @param thirdCode   源（体软）编码
     * @param setter      赋值动作
     * @return true 表示本次设置了值；insert 天然落库，update 需调用方显式落库
     */
    private static boolean fillThirdCodeIfBlank(String currentCode, String thirdCode, Consumer<String> setter) {
        if (StrUtil.isBlank(currentCode) && StrUtil.isNotBlank(thirdCode)) {
            setter.accept(thirdCode);
            return true;
        }
        return false;
    }

    /**
     * 院区同步辅助：体软 {@code District} → 主检 {@code HospitalCode}。
     *
     * <p>策略（与 {@link #fillThirdCodeIfBlank} 的"仅空值回填"不同）：源有值时**以三方值覆盖**目标既有值；
     * 源为空时返回 false、保持目标原值，避免把已维护好的院区擦成 NULL。</p>
     *
     * @return 是否需要持久化（true = 已把新值写入 setter，调用方需 update）
     */
    private static boolean applyHospitalCode(String currentCode, String thirdDistrict, Consumer<String> setter) {
        String district = StrUtil.trimToNull(thirdDistrict);
        if (district == null) {
            return false;
        }
        if (StrUtil.equals(StrUtil.trimToNull(currentCode), district)) {
            return false;
        }
        setter.accept(district);
        return true;
    }

    private void completeSingleExamItemDict(DictFeeItem dictfeeitem, ExamItemInfoRequest examItemInfoRequest,
                                            DeptInfoRequest deptInfoRequest, Map<String, Integer> result) {
        if (examItemInfoRequest == null) {
            return;
        }
        if (StrUtil.isBlank(examItemInfoRequest.getExamItemId())) {
            throw new MyBusinessException(-1, "检查项id不能为空");
        }
        if (StrUtil.isBlank(examItemInfoRequest.getExamItemName())) {
            log.error("检查项录入失败！examItemId:{}检查项名称不能为空", examItemInfoRequest.getExamItemId());
            return;
        }

        Example example = new Example(DictExamItem.class);
        example.createCriteria().andEqualTo("idDepart", dictfeeitem.getIdDepart())
                .andEqualTo("examItemName", examItemInfoRequest.getExamItemName());
        example.setOrderByClause("ID_ExamItem ASC");
        DictExamItem dictExamItem = selectExamItemForFeeItem(example, dictfeeitem, examItemInfoRequest);
        if (dictExamItem == null) {
            dictExamItem = new DictExamItem();
            dictExamItem.setExamItemName(examItemInfoRequest.getExamItemName());
            dictExamItem.setBriefCode(Py.codeOf(examItemInfoRequest.getExamItemName()));
            dictExamItem.setIsState("1");
            dictExamItem.setIdOperate(operateId);
            dictExamItem.setOperateName(operateName);
            dictExamItem.setOperateTime(DateUtil8.getNowTime_EN());
            dictExamItem.setIdDepart(dictfeeitem.getIdDepart());
            String departType = deptInfoRequest.getDepartType();
            if ("LIS".equalsIgnoreCase(departType)) {
                String lisBasisTemplate = sysConfigService.getConfigValue("lisBasisTemplate");
                dictExamItem.setBasisTemplate(Strings.isBlank(lisBasisTemplate)
                        ? "${itemName}：${itemValue}${(unit)}${listag}${(正常值：range)}"
                        : lisBasisTemplate);
            } else {
                String pacsBasisTemplate = sysConfigService.getConfigValue("pacsBasisTemplate");
                dictExamItem.setBasisTemplate(Strings.isBlank(pacsBasisTemplate) ? "${checkView}" : pacsBasisTemplate);
            }
            dictExamItem.setValuetype(NumberUtil.isNumber(examItemInfoRequest.getExamItemValue()) ? "2" : "1");
            fillThirdCodeIfBlank(dictExamItem.getInterfaceCode1(), examItemInfoRequest.getExamItemId(), dictExamItem::setInterfaceCode1);
            dictExamItemMapper.insertSelective(dictExamItem);
            incrementDictCompleteResult(result, "insertExamItem");
            log.info("检查项信息录入成功: {}", examItemInfoRequest.getExamItemName());
        }
        // 外部编码为空时回填（不覆盖已有值）
        if (fillThirdCodeIfBlank(dictExamItem.getInterfaceCode1(), examItemInfoRequest.getExamItemId(), dictExamItem::setInterfaceCode1)) {
            dictExamItemMapper.updateByPrimaryKeySelective(dictExamItem);
            log.info("字典检查项外部编码回填: {},外码：{}", dictExamItem.getExamItemName(), examItemInfoRequest.getExamItemId());
        }

        DictFeeExam dictfeeExam = new DictFeeExam();
        dictfeeExam.setIdFeeItem(dictfeeitem.getIdFeeItem());
        dictfeeExam.setIdExamItem(dictExamItem.getIdExamItem());
        dictfeeExam.setOperateTime(DateUtil8.getNowTime_EN());
        dictfeeExam.setIdOperate(operateId);
        dictfeeExam.setOperateName(operateName);
        insertDictFeeExamIfAbsent(dictfeeExam, result, examItemInfoRequest.getExamItemName());

        if (StrUtil.isNotBlank(examItemInfoRequest.getSortNo())) {
            String sortNo = examItemInfoRequest.getSortNo();
            if (sortNo.matches("\\d+")) {
                if (!StrUtil.equals(dictExamItem.getDisplayOrder(), sortNo)) {
                    dictExamItem.setDisplayOrder(sortNo);
                    dictExamItemMapper.updateByPrimaryKeySelective(dictExamItem);
                    incrementDictCompleteResult(result, "updateExamItem");
                    log.info("检查项顺序更新成功: {},顺序：{}", dictExamItem.getExamItemName(), sortNo);
                }
            } else {
                log.info("检查项顺序非法，不为纯数字: {}，已跳过更新", sortNo);
            }
        }
    }

    private DictExamItem selectExamItemForFeeItem(Example example, DictFeeItem dictfeeitem,
                                                  ExamItemInfoRequest examItemInfoRequest) {
        List<DictExamItem> dictExamItems = dictExamItemMapper.selectByExample(example);
        if (CollUtil.isEmpty(dictExamItems)) {
            return null;
        }

        List<Integer> examItemIds = dictExamItems.stream()
                .map(DictExamItem::getIdExamItem)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(examItemIds)) {
            return null;
        }

        Example feeExamExample = new Example(DictFeeExam.class);
        feeExamExample.createCriteria().andEqualTo("idFeeItem", dictfeeitem.getIdFeeItem())
                .andIn("idExamItem", examItemIds);
        feeExamExample.setOrderByClause("ID_Fee_Exam ASC");
        List<DictFeeExam> linkedFeeExams = dictFeeExamMapper.selectByExample(feeExamExample);
        if (CollUtil.isNotEmpty(linkedFeeExams)) {
            Integer linkedExamItemId = linkedFeeExams.get(0).getIdExamItem();
            DictExamItem linkedExamItem = dictExamItems.stream()
                    .filter(item -> Objects.equals(item.getIdExamItem(), linkedExamItemId))
                    .findFirst()
                    .orElse(dictExamItems.get(0));
            log.warn("检查项字典按科室和名称命中已有记录，已使用当前收费项关联的检查项：idDepart={}, idFeeItem={}, examItemName={}, idExamItem={}, sameNameCount={}",
                    dictfeeitem.getIdDepart(), dictfeeitem.getIdFeeItem(), examItemInfoRequest.getExamItemName(),
                    linkedExamItem.getIdExamItem(), dictExamItems.size());
            return linkedExamItem;
        }

        log.warn("检查项字典按科室和名称命中已有记录，但当前收费项未关联，将按科室-收费项-检查项三元组新增检查项：idDepart={}, idFeeItem={}, examItemName={}, sameNameCount={}",
                dictfeeitem.getIdDepart(), dictfeeitem.getIdFeeItem(), examItemInfoRequest.getExamItemName(),
                dictExamItems.size());
        return null;
    }

    private void insertDictFeeExamIfAbsent(DictFeeExam dictfeeExam, Map<String, Integer> result, String examItemName) {
        Example example = new Example(DictFeeExam.class);
        example.createCriteria().andEqualTo("idFeeItem", dictfeeExam.getIdFeeItem())
                .andEqualTo("idExamItem", dictfeeExam.getIdExamItem());
        List<DictFeeExam> oldList = dictFeeExamMapper.selectByExample(example);
        if (CollUtil.isEmpty(oldList)) {
            dictFeeExamMapper.insertSelective(dictfeeExam);
            incrementDictCompleteResult(result, "insertFeeExam");
            log.info("检查项、收费项关联信息录入成功: {}", examItemName);
        } else if (oldList.size() > 1) {
            log.warn("检查项、收费项关联已存在多条，跳过新增：idFeeItem={}, idExamItem={}, examItemName={}, count={}",
                    dictfeeExam.getIdFeeItem(), dictfeeExam.getIdExamItem(), examItemName, oldList.size());
        }
    }

    private void incrementDictCompleteResult(Map<String, Integer> result, String key) {
        result.put(key, result.get(key) + 1);
    }

    private Map<String, Integer> createDictCompleteResult() {
        Map<String, Integer> result = new LinkedHashMap<>();
        result.put("examDataCount", 0);
        result.put("insertDepart", 0);
        result.put("updateDepart", 0);
        result.put("insertFeeItem", 0);
        result.put("updateFeeItem", 0);
        result.put("insertExamItem", 0);
        result.put("updateExamItem", 0);
        result.put("insertFeeExam", 0);
        result.put("skipInvalidExamItem", 0);
        return result;
    }

    private void mergeDictCompleteResult(Map<String, Integer> result, Map<String, Integer> batchResult) {
        batchResult.forEach((key, value) -> {
            if (!"examDataCount".equals(key)) {
                result.put(key, result.get(key) + value);
            }
        });
    }
    public void updateDepartAndFeeAndItemInfos(List<String> patientCodes) throws InterruptedException {

        //查询体检人检查结果
        List<ReportViewExamData> examDataList = syncExamDataMapper.queryExamResultDataByPatientCodes(patientCodes,thirdIdColumn,isAbnormalColumn);

        List<PatientInfoRequest> patientInfoRequests = handleResultExamDataByFeeItem(examDataList, new ArrayList<>());

        for (PatientInfoRequest patientInfoRequest : patientInfoRequests) {
            log.info("开始同步体检编号:{},体检信息：{}" , patientInfoRequest.getPatientCode(), JSON.toJSONString(patientInfoRequest));
            try {
                long start = System.currentTimeMillis();
                Example example = new Example(VocaPatient.class);
                example.createCriteria().andEqualTo("patientCode", patientInfoRequest.getPatientCode());
                VocaPatient vocapatientOld = vocapatientMapper.selectOneByExample(example);
                if (null == vocapatientOld) {
                    log.info("体检编号【" + patientInfoRequest.getPatientCode() + "】未找到");
                    continue;
                }
                // 报告正在重跑或已在重跑队列（canPushReport=1 / isRunning=1），跳过同步
                if (isRerunningOrQueued(vocapatientOld)) {
                    log.info("体检编号[{}]正在重跑或已在重跑队列，跳过同步", vocapatientOld.getPatientCode());
                    continue;
                }
                // 科室、检查项入录
                saveDepartInfo(vocapatientOld.getIdPatient(), patientInfoRequest);
                long end = System.currentTimeMillis();
                log.info("体检编号【" + patientInfoRequest.getPatientCode() + "】同步数据花费：" + (end - start)/1000 + "秒");

                syncOccupationalPatientData(Lists.newArrayList(patientInfoRequest.getPatientCode()));
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }

        // F08-I03：本方法不经过 importPatientResult（直接调 saveDepartInfo），拿不到 importPatientResult
        // 内的统一触发点，因此这处调用必须保留，否则主检页手动同步将不同步职业检数据。
        // 受 occupational.enabled 开关控制；失败不阻断主流程（helper 内部已捕获异常）。
    }

    private void updateDepart(Integer idPatient, PatientInfoRequest patientInfoRequest) {
        List<DeptInfoRequest> deptInfos = patientInfoRequest.getDeptInfos();
        Example example = new Example(VocaPatientDepart.class);
        example.createCriteria().andEqualTo("idPatient", idPatient);
        List<VocaPatientDepart> vocaPatientDeparts = vocaPatientDepartMapper.selectByExample(example);
        example.clear();


        for (DeptInfoRequest deptInfoRequest : deptInfos) {
            try {
                if (StrUtil.isBlank(deptInfoRequest.getDeptId())) {
                    log.error("科室id不能为空");
                    throw new MyBusinessException(-1, "科室id不能为空");
                }
                if (StrUtil.isBlank(deptInfoRequest.getDeptName())) {
                    log.error("科室名称不能为空");
                    throw new MyBusinessException(-1, "科室名称不能为空");
                }
                String departmentName = deptInfoRequest.getDeptName();
                String departmentSummary = deptInfoRequest.getSummary();
                // 找到合适的科室
                VocaPatientDepart vocaPatientDepart = vocaPatientDeparts.stream().filter(v -> Objects.equals(v.getDepartName(), departmentName)).findAny().orElse(null);
                if (vocaPatientDepart == null) {
                    log.error("未找到科室【{}】", departmentName);
                    throw new MyBusinessException(-1, "未找到科室【" + departmentName + "】");
                }
                vocaPatientDepart.setIsState("1");
                vocaPatientDepart.setSummary(com.hjk.init.hems.hemsinterface.util.SummaryCleanUtil.clean(departmentSummary));
                vocaPatientDepart.setSummaryTime(deptInfoRequest.getSummaryTime());
                vocaPatientDepart.setOperateTime(DateUtil8.getNowTime_EN());
                vocaPatientDepart.setIdOperate(operateId);
                vocaPatientDepart.setOperateName(operateName);
                vocaPatientDepart.setNote(deptInfoRequest.getNote());
                int departUpdate = vocaPatientDepartMapper.updateByPrimaryKey(vocaPatientDepart);
                if (departUpdate != 1) {
                    log.error("科室信息更新失败: {}", departmentName);
                    return;
                }
            } catch (Exception e) {
                e.printStackTrace();
                log.error("科室更新异常：{}", e.getMessage());
            }
        }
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
        DateTime birthDate = DateUtil.offset(new Date(), DateField.YEAR, Integer.valueOf("-" + patientInfoRequest.getAge()));
        String birthDateStr = DateUtil.format(birthDate, "yyyy-MM-dd");

        VocaPatient vocapatient = new VocaPatient();
        VocaPatientExtend vocaPatientExtend = new VocaPatientExtend();
        if (Boolean.TRUE.equals(patientInfoRequest.getPatientDisplayInfoFromWj())) {
            patientDisplayInfoSync.applyToNewPatient(vocapatient, patientInfoRequest);
        }

        vocapatient.setPatientName(patientInfoRequest.getPatientName());
        vocapatient.setPatientCode(patientInfoRequest.getPatientCode());
        vocapatient.setSex(patientInfoRequest.getGender());
        vocapatient.setBirthday(birthDateStr);
        vocapatient.setMarriage(patientInfoRequest.getMarried());
        vocapatient.setPhone(patientInfoRequest.getPhone());
        vocapatient.setAge(Integer.valueOf(patientInfoRequest.getAge()));
        vocapatient.setCardType(patientInfoRequest.getCardType());
        vocapatient.setIdentityCard(Strings.isBlank(patientInfoRequest.getIdCard()) ? "系统xxx" : patientInfoRequest.getIdCard());
        vocapatient.setPic(patientInfoRequest.getPic());
        vocapatient.setBriefCode(Py.codeOf(vocapatient.getPatientName()));
        vocapatient.setIsState("5");
        vocapatient.setCreateTime(com.hjk.init.hems.hemsinterface.util.DateUtil.dateToString4(new Date()));
        vocapatient.setIdOperate(operateId);
        vocapatient.setOperateName(operateName);
        vocapatient.setOperateTime(com.hjk.init.hems.hemsinterface.util.DateUtil.dateToString4(new Date()));
        vocapatient.setIsReset(0);
        vocapatient.setStandardizeStatus(1);
        vocapatient.setPatientThirdCode(patientInfoRequest.getPatientCode());
        vocapatient.setThirdUniquePatientNumber(patientInfoRequest.getThirdUniquePatientNumber());
        vocapatient.setRegisterTime(patientInfoRequest.getRegisterTime());
        vocapatient.setIsCalendarData(0);
        vocapatient.setGeneratePriority(2);
        vocapatient.setStartExamTime(patientInfoRequest.getStartExamTime());
        vocapatient.setOrgName(patientInfoRequest.getOrgName());
        vocapatient.setIdPatientLevel(patientInfoRequest.getPatientLevel());
        vocapatient.setIsDisplayTrend(0);
        vocapatient.setCheckFinishTime(patientInfoRequest.getCheckFinishTime());
        vocapatient.setGroupName(patientInfoRequest.getGroupName());

        if (StrUtil.isNotBlank(patientInfoRequest.getFinalExamTime())) {
            vocapatient.setFinalExamTime(patientInfoRequest.getFinalExamTime());
        }

        if (NumberUtil.isNumber(patientInfoRequest.getFirstInspectionDoctorId())) {
            // 查询用户id
            Example userExample = new Example(DictUser.class);
            userExample.createCriteria().andEqualTo("thirdIdUser", patientInfoRequest.getFirstInspectionDoctorId());
            DictUser dictUser = dictUserMapper.selectOneByExample(userExample);
            if (dictUser != null) {
                vocapatient.setIdFinalExam(dictUser.getIdUser());
            }
        }
        vocapatient.setFinalJudgmentName(patientInfoRequest.getFinalInspectionDoctorName());
        vocapatient.setFinalJudgmentTime(patientInfoRequest.getFinalInspectionTime());
        if(NumberUtil.isNumber(patientInfoRequest.getFinalInspectionDoctorId())){
            // 获取用户id
            Example userExample = new Example(DictUser.class);
            userExample.createCriteria().andEqualTo("thirdIdUser", patientInfoRequest.getFinalInspectionDoctorId());
            DictUser dictUser = dictUserMapper.selectOneByExample(userExample);
            if (dictUser != null) {
                vocapatient.setIdFinalJudgment(dictUser.getIdUser());
            }
        }

        int insert = vocapatientMapper.insertWithId(vocapatient);
        if (insert <= 0) {
            log.error("身份信息入录失败，vocapatient:{}", vocapatient);
            throw new RuntimeException("身份信息入录失败");
        }
        vocaPatientExtend.setIdPatient(vocapatient.getIdPatient());
        vocaPatientExtend.setIdOperate(operateId);
        vocaPatientExtend.setOperateName(operateName);
        vocaPatientExtend.setOperateTime(com.hjk.init.hems.hemsinterface.util.DateUtil.dateToString4(new Date()));
        vocaPatientExtend.setPhysicalTypes(patientInfoRequest.getPhysicalTypes());
        vocaPatientExtend.setPhysicalTypeName(patientInfoRequest.getPhysicalTypesName());
        vocaPatientExtend.setReExamState(patientInfoRequest.getIsReExamSign() != null ?
                Integer.valueOf(patientInfoRequest.getIsReExamSign()) : null);
        vocaPatientExtend.setPositionStatus(patientInfoRequest.getPositionStatus());
        int insertExtend = vocaPatientExtendMapper.insertSelective(vocaPatientExtend);
        if (insertExtend <= 0) {
            log.error("身份信息扩展入录失败，vocaPatientExtend:{}", vocaPatientExtend);
            throw new RuntimeException("身份信息扩展入录失败");
        }
        return vocapatient;
    }

    @Transactional(rollbackFor = Exception.class)
    public Set<Integer> saveDepartInfo(Integer idPatient, PatientInfoRequest patientInfoRequest) throws InterruptedException {
        Set<Integer> passDepart = ConcurrentHashMap.newKeySet();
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
                    // 报告分科同步：体软更换新项目后，同名科室的ID可能变化，需同步最新ThirdIdDepart。
                    } else if (shouldUpdateThirdIdDepart(dictDepartOld.getThirdIdDepart(), deptInfoRequest.getDeptCode())) {
                        DictDepart dictdepart = new DictDepart();
                        dictdepart.setIdDepart(dictDepartOld.getIdDepart());
                        dictdepart.setThirdIdDepart(deptInfoRequest.getDeptCode());
                        dictdepart.setNote(deptInfoRequest.getNote());
                        int i = dictdepartMapper.updateByPrimaryKeySelective(dictdepart);
                        log.info("结果：{}，科室关联第三方科室id更新成功: {}，原id: {}，新id: {}",
                                i, departmentName, dictDepartOld.getThirdIdDepart(), deptInfoRequest.getDeptCode());
                    }
                    // 系统科室信息
                    Example example1 = new Example(DictDepart.class);
                    example1.createCriteria().andEqualTo("departName", departmentName);
                    DictDepart dictdepart = dictdepartMapper.selectOneByExample(example1);
                    passDepart.add(dictdepart.getIdDepart());
                    // 如果科室的顺序为空则更新顺序（仅当为纯数字字符串）
                    if (StrUtil.isNotBlank(deptInfoRequest.getSortNo())) {
                        String sortNo = deptInfoRequest.getSortNo();
                        if (sortNo.matches("\\d+")) {
                            dictdepart.setDisplayOrder(sortNo);
                            int i = dictdepartMapper.updateByPrimaryKeySelective(dictdepart);
                            log.info("科室顺序更新成功: {},顺序：{}", i, sortNo);
                        } else {
                            log.info("科室顺序非法，不为纯数字: {}，已跳过更新", sortNo);
                        }
                    }

                    // 查询科室是否存在
                    Example exampleDepart = new Example(VocaPatientDepart.class);
                    exampleDepart.createCriteria().andEqualTo("idPatient", idPatient)
                            .andEqualTo("idDepart", dictdepart.getIdDepart());
                    List<VocaPatientDepart> vocaPatientDeparts = vocaPatientDepartMapper.selectByExample(exampleDepart);
                    if (CollUtil.isEmpty(vocaPatientDeparts)) {
                        // 保存业务科室信息
                        VocaPatientDepart vocapatientdepart = new VocaPatientDepart();
                        vocapatientdepart.setIdPatient(idPatient);
                        vocapatientdepart.setIdDepart(dictdepart.getIdDepart());
                        vocapatientdepart.setIsState("1");
                        vocapatientdepart.setDepartName(dictdepart.getDepartName());
                        vocapatientdepart.setSummary(com.hjk.init.hems.hemsinterface.util.SummaryCleanUtil.clean(departmentSummary));
                        vocapatientdepart.setSummaryTime(deptInfoRequest.getSummaryTime());
                        vocapatientdepart.setOperateTime(DateUtil8.getNowTime_EN());
                        vocapatientdepart.setIdOperate(operateId);
                        vocapatientdepart.setOperateName(deptInfoRequest.getDeptOperatorName());
                        vocapatientdepart.setThirdIdDepart(deptInfoRequest.getDeptCode());
                        vocapatientdepart.setNote(deptInfoRequest.getNote());
                        int departInsert = vocaPatientDepartMapper.insertSelective(vocapatientdepart);
                        if (departInsert != 1) {
                            log.error("科室信息录入失败: {}", departmentName);
                            return;
                        }
                    } else {
                        // 判断小结是否有更改，如果有则更新，没有则返回
                        if (StrUtil.isBlank(vocaPatientDeparts.get(0).getSummary()) ||
                        (StrUtil.isNotBlank(vocaPatientDeparts.get(0).getSummary()) && !vocaPatientDeparts.get(0).getSummary().equals(departmentSummary))
                        ) {
                            // 更新业务科室信息
                            VocaPatientDepart vocaPatientDepart = vocaPatientDeparts.get(0);
                            vocaPatientDepart.setSummary(com.hjk.init.hems.hemsinterface.util.SummaryCleanUtil.clean(departmentSummary));
                            vocaPatientDepart.setSummaryTime(deptInfoRequest.getSummaryTime());
                            int i = vocaPatientDepartMapper.updateByPrimaryKeySelective(vocaPatientDepart);
                            log.info("结果：{}，科室小结更新成功: {}", i,departmentName);
                        }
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
                // 外部编码为空时回填（不覆盖已有值）
                if (fillThirdCodeIfBlank(dictfeeitem.getInterfaceCode1(), feeItemInfoRequest.getFeeItemCode(), dictfeeitem::setInterfaceCode1)) {
                    dictFeeItemMapper.updateByPrimaryKeySelective(dictfeeitem);
                    log.info("字典收费项外部编码回填: {},外码：{}", dictfeeitem.getFeeItemName(), feeItemInfoRequest.getFeeItemCode());
                }
                // 院区：体软 DictFeeItem.District → 主检 DictFeeItem.HospitalCode，源有值时以三方值覆盖
                if (applyHospitalCode(dictfeeitem.getHospitalCode(), feeItemInfoRequest.getDistrict(), dictfeeitem::setHospitalCode)) {
                    dictFeeItemMapper.updateByPrimaryKeySelective(dictfeeitem);
                    log.info("字典收费项院区同步: {},院区：{}", dictfeeitem.getFeeItemName(), dictfeeitem.getHospitalCode());
                }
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
                dictfeeitem.setIsState("1");
                fillThirdCodeIfBlank(dictfeeitem.getInterfaceCode1(), feeItemInfoRequest.getFeeItemCode(), dictfeeitem::setInterfaceCode1);
                // 院区：体软 DictFeeItem.District → 主检 DictFeeItem.HospitalCode
                applyHospitalCode(null, feeItemInfoRequest.getDistrict(), dictfeeitem::setHospitalCode);
                int i = dictFeeItemMapper.insertSelective(dictfeeitem);
                log.info("字典收费项:{},新增结果：{}",feeItemInfoRequest.getFeeItemName(), i);
                // 查询字典收费项
                Example example1 = new Example(DictFeeItem.class);
                example1.createCriteria().andEqualTo("idDepart",departId).andEqualTo("feeItemName", feeItemInfoRequest.getFeeItemName());
                DictFeeItem dictfeeitemNew = dictFeeItemMapper.selectOneByExample(example1);
                passDictFeeItem.add(dictfeeitemNew);
                dictfeeitem = dictfeeitemNew;
            }
            // 如果收费项的顺序为空则更新顺序（仅当为纯数字字符串）
            if (StrUtil.isNotBlank(feeItemInfoRequest.getSortNo())) {
                String sortNo = feeItemInfoRequest.getSortNo();
                if (sortNo.matches("\\d+")) {
                    dictfeeitem.setDisplayOrder(sortNo);
                    int i = dictFeeItemMapper.updateByPrimaryKeySelective(dictfeeitem);
                    log.info("收费项顺序更新成功: {},顺序：{}", i, sortNo);
                } else {
                    log.info("收费项顺序非法，不为纯数字: {}，已跳过更新", sortNo);
                }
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
            vocapatientfeeitem.setIsExamine(feeItemInfoRequest.getIsExamine());
            vocapatientfeeitem.setExamineReason(feeItemInfoRequest.getExamineReason());
            // 外部编码（三方收费项编码）
            fillThirdCodeIfBlank(vocapatientfeeitem.getThirdFeeCode(), feeItemInfoRequest.getFeeItemCode(), vocapatientfeeitem::setThirdFeeCode);

            Example example1 = new Example(VocaPatientFeeItem.class);
            example1.createCriteria().andEqualTo("idPatient", idPatient).andEqualTo("idFeeItem", dictfeeitem.getIdFeeItem());
            List<VocaPatientFeeItem> vocapatientfeeitems = vocaPatientFeeItemMapper.selectByExample(example1);
            if (vocapatientfeeitems.size() > 0) {
                vocapatientfeeitem = vocapatientfeeitems.get(0);
                vocapatientfeeitem.setIsExamine(feeItemInfoRequest.getIsExamine());
                vocapatientfeeitem.setExamineReason(feeItemInfoRequest.getExamineReason());
                // 外部编码为空时回填（不覆盖已有值）
                fillThirdCodeIfBlank(vocapatientfeeitem.getThirdFeeCode(), feeItemInfoRequest.getFeeItemCode(), vocapatientfeeitem::setThirdFeeCode);
                int i = vocaPatientFeeItemMapper.updateByPrimaryKeySelective(vocapatientfeeitem);
                log.info("收费项信息更新成功: {},更新结果：{}", vocapatientfeeitem.getFeeItemName(), i);
            } else {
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

        // 检查检查项是否等于肝纤维化无创诊断，如果有则进行拆分
        splitExamItemInfoRequest(examItemInfoRequestList);


        for (ExamItemInfoRequest examItemInfoRequest : examItemInfoRequestList) {
            if (StrUtil.isBlank(examItemInfoRequest.getExamItemId())) {
                throw new MyBusinessException(-1, "检查项id不能为空");
            }
            if (StrUtil.isBlank(examItemInfoRequest.getExamItemName())) {
                log.error("检查项录入失败！idPatient:{},examItemId:{}检查项名称不能为空",idPatient,examItemInfoRequest.getExamItemId());
                return;
            }
            // 保存检查项
            // 根据科室-收费项-检查项 作为唯一性 判断检查项是否存在
             List<DictExamItem> dictExamItemList = dictExamItemMapper.selectByDeptAndFeeAndExam(dictfeeitem.getIdDepart(), dictfeeitem.getIdFeeItem(), examItemInfoRequest.getExamItemName());
            if (CollUtil.isEmpty(dictExamItemList)) {
                log.error("检查项信息不存在: {}，尝试插入字典检查信息", examItemInfoRequest.getExamItemName());
                DictExamItem dictExamItem = new DictExamItem();
                dictExamItem.setExamItemName(examItemInfoRequest.getExamItemName());
                dictExamItem.setBriefCode(Py.codeOf(examItemInfoRequest.getExamItemName()));
                dictExamItem.setIsState("1");
                dictExamItem.setIdOperate(operateId);
                dictExamItem.setOperateName(operateName);
                dictExamItem.setOperateTime(DateUtil8.getNowTime_EN());
                dictExamItem.setIdDepart(dictfeeitem.getIdDepart());
                String departType = deptInfoRequest.getDepartType();
                if ("LIS".equalsIgnoreCase(departType)) {
                    String lisBasisTemplate = sysConfigService.getConfigValue("lisBasisTemplate");
                    if (Strings.isBlank(lisBasisTemplate)) {
                        dictExamItem.setBasisTemplate("${itemName}：${itemValue}${(unit)}${listag}${(正常值：range)}");
                    } else {
                        dictExamItem.setBasisTemplate(lisBasisTemplate);
                    }
                } else {
                    String pacsBasisTemplate = sysConfigService.getConfigValue("pacsBasisTemplate");
                    if (Strings.isBlank(pacsBasisTemplate)) {
                        dictExamItem.setBasisTemplate("${checkView}");
                    } else {
                        dictExamItem.setBasisTemplate(pacsBasisTemplate);
                    }
                }

                // 检查项类型判断 这里如果检查项的值为纯数字那么设置为计算型检查项，否则设置为录入型检查项
                // 1为录入型 2为计算型结果 3 为体征型结果
                if (NumberUtil.isNumber(examItemInfoRequest.getExamItemValue())) {
                    dictExamItem.setValuetype("2");
                } else {
                    dictExamItem.setValuetype("1");
                }
                fillThirdCodeIfBlank(dictExamItem.getInterfaceCode1(), examItemInfoRequest.getExamItemId(), dictExamItem::setInterfaceCode1);
                int i = dictExamItemMapper.insertSelective(dictExamItem);
                if (i != 1) {
                    log.error("检查项信息录入失败: {}", examItemInfoRequest.getExamItemName());
                } else {
                    log.info("检查项信息录入成功: {}", examItemInfoRequest.getExamItemName());
                }

                // 插入检查项、收费项关联表
                DictFeeExam dictfeeExam = new DictFeeExam();
                dictfeeExam.setIdFeeItem(dictfeeitem.getIdFeeItem());
                dictfeeExam.setIdExamItem(dictExamItem.getIdExamItem());
                dictfeeExam.setOperateTime(DateUtil8.getNowTime_EN());
                dictfeeExam.setIdOperate(operateId);
                dictfeeExam.setOperateName(operateName);

                Example example2 = new Example(DictFeeExam.class);
                example2.createCriteria().andEqualTo("idFeeItem", dictfeeitem.getIdFeeItem())
                        .andEqualTo("idExamItem", dictExamItem.getIdExamItem());
                DictFeeExam dictfeeExam1 = dictFeeExamMapper.selectOneByExample(example2);
                if (dictfeeExam1 == null) {
                    int i1 = dictFeeExamMapper.insertSelective(dictfeeExam);
                    if (i1 != 1) {
                        log.error("检查项、收费项关联信息录入失败: {}", examItemInfoRequest.getExamItemName());
                    } else {
                        log.info("检查项、收费项关联信息录入成功: {}", examItemInfoRequest.getExamItemName());
                    }
                }
                dictExamItemList.add(dictExamItem);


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
            // 外部编码为空时回填（不覆盖已有值）
            if (fillThirdCodeIfBlank(dictexamitem.getInterfaceCode1(), examItemInfoRequest.getExamItemId(), dictexamitem::setInterfaceCode1)) {
                dictExamItemMapper.updateByPrimaryKeySelective(dictexamitem);
                log.info("字典检查项外部编码回填: {},外码：{}", dictexamitem.getExamItemName(), examItemInfoRequest.getExamItemId());
            }

            // 如果检查项的顺序为空则更新顺序（仅当为纯数字字符串）
            if (StrUtil.isNotBlank(examItemInfoRequest.getSortNo())) {
                String sortNo = examItemInfoRequest.getSortNo();
                if (sortNo.matches("\\d+")) {
                    dictexamitem.setDisplayOrder(sortNo);
                    int i = dictExamItemMapper.updateByPrimaryKeySelective(dictexamitem);
                    log.info("检查项顺序更新成功: {},顺序：{}", i, sortNo);
                } else {
                    log.info("检查项顺序非法，不为纯数字: {}，已跳过更新", sortNo);
                }
            }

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
            vocapatientexamitem.setThirdItemCode(examItemInfoRequest.getExamItemId());
            vocapatientexamitem.setThirdVocaItemCode(examItemInfoRequest.getIdPatientExamItem());
            // 外部编码（三方检查项编码）
            fillThirdCodeIfBlank(vocapatientexamitem.getInterfaceCode1(), examItemInfoRequest.getExamItemId(), vocapatientexamitem::setInterfaceCode1);
            if (StrUtil.isNotBlank(examItemInfoRequest.getExamItemLisTag()) && (("↑").equals(examItemInfoRequest.getExamItemLisTag())
                    || ("↓").equals(examItemInfoRequest.getExamItemLisTag())
                    || examItemInfoRequest.getExamItemLisTag().contains("阳性"))) {
                vocapatientexamitem.setIdSevereLevel(3);
            }

            // 查询业务检查项是否存在
            Example example1 = new Example(VocaPatientFeeItem.class);
            example1.createCriteria().andEqualTo("idPatient", idPatient).andEqualTo("feeItemName", dictfeeitem.getFeeItemName());
            List<VocaPatientFeeItem> vocapatientfeeitems = vocaPatientFeeItemMapper.selectByExample(example1);
            if (CollUtil.isNotEmpty(vocapatientfeeitems)) {
                vocapatientexamitem.setIdPatientFeeItem(vocapatientfeeitems.get(0).getIdPatientFeeItem());
            }

            // 二次去重，修过一批数据，防止重复插入
            Example example = new Example(VocaPatientExamItem.class);
            example.createCriteria().andEqualTo("idPatient", idPatient)
                    .andEqualTo("examItemName", vocapatientexamitem.getExamItemName())
                    .andEqualTo("idPatientFeeItem", vocapatientexamitem.getIdPatientFeeItem());

            List<VocaPatientExamItem> vocapatientexamitems = vocaPatientExamItemMapper.selectByExample(example);


            if (CollUtil.isNotEmpty(vocapatientexamitems)) {
                // 更新
                updateVocapatientExamItem(idPatient, dictfeeitem, deptInfoRequest, examItemInfoRequest, vocapatientexamitems.get(0), dictexamitem);
            } else {
                // 新增
                insertVocapatientExamItem(idPatient, dictfeeitem, deptInfoRequest, examItemInfoRequest, vocapatientexamitem, dictexamitem);
            }


        }
    }

    private void updateVocapatientExamItem(Integer idPatient, DictFeeItem dictfeeitem, DeptInfoRequest deptInfoRequest, ExamItemInfoRequest examItemInfoRequest, VocaPatientExamItem vocaPatientExamItem, DictExamItem dictexamitem) {


        // 如果下面的值没有不同则不更新
        if (StrUtil.isNotBlank(vocaPatientExamItem.getExamItemName()) && vocaPatientExamItem.getExamItemName().equals(examItemInfoRequest.getExamItemName()) &&
            StrUtil.isNotBlank(vocaPatientExamItem.getExamItemValue()) && vocaPatientExamItem.getExamItemValue().equals(examItemInfoRequest.getExamItemValue()) &&
            StrUtil.isNotBlank(vocaPatientExamItem.getLisTag()) && vocaPatientExamItem.getLisTag().equals(examItemInfoRequest.getExamItemLisTag()) &&
            StrUtil.isNotBlank(vocaPatientExamItem.getRangeValue()) && vocaPatientExamItem.getRangeValue().equals(examItemInfoRequest.getRangeValue()) && StrUtil.isNotBlank(vocaPatientExamItem.getUnit()) && vocaPatientExamItem.getUnit().equals(examItemInfoRequest.getUnit()) &&
            StrUtil.isNotBlank(vocaPatientExamItem.getCheckDoctorName()) && vocaPatientExamItem.getCheckDoctorName().equals(examItemInfoRequest.getCheckDoctorName()) &&
            StrUtil.isNotBlank(vocaPatientExamItem.getThirdItemCode()) && vocaPatientExamItem.getThirdItemCode().equals(examItemInfoRequest.getExamItemId()) &&
            StrUtil.isNotBlank(vocaPatientExamItem.getInterfaceCode1()) && vocaPatientExamItem.getInterfaceCode1().equals(examItemInfoRequest.getExamItemId()) &&
            null != vocaPatientExamItem.getThirdVocaItemCode() && vocaPatientExamItem.getThirdVocaItemCode().equals(examItemInfoRequest.getIdPatientExamItem())
        ) {
            log.info("检查项信息无更新: {}", examItemInfoRequest.getExamItemName());
            return;
        }

        vocaPatientExamItem.setExamItemValue(examItemInfoRequest.getExamItemValue());
        vocaPatientExamItem.setLisTag(examItemInfoRequest.getExamItemLisTag());
        vocaPatientExamItem.setCheckDoctorName(examItemInfoRequest.getCheckDoctorName());
        vocaPatientExamItem.setThirdItemCode(examItemInfoRequest.getExamItemId());
        vocaPatientExamItem.setThirdVocaItemCode(examItemInfoRequest.getIdPatientExamItem());
        // 外部编码为空时回填（不覆盖已有值）
        fillThirdCodeIfBlank(vocaPatientExamItem.getInterfaceCode1(), examItemInfoRequest.getExamItemId(), vocaPatientExamItem::setInterfaceCode1);
        vocaPatientExamItem.setRangeValue(examItemInfoRequest.getRangeValue());
        vocaPatientExamItem.setUnit(examItemInfoRequest.getUnit());
        int i = vocaPatientExamItemMapper.updateByPrimaryKeySelective(vocaPatientExamItem);
        if (i != 1) {
            log.error("检查项信息更新失败: {}", examItemInfoRequest.getExamItemName());
            return;
        } else {
            log.info("检查项信息更新成功: {}", examItemInfoRequest.getExamItemName());
        }

        // 如果属于pacs科室
        if ("PACS".equalsIgnoreCase(deptInfoRequest.getDepartType())) {

            Example example = new Example(VocaPatientExamItemSign.class);
            example.createCriteria().andEqualTo("idPatient", idPatient)
                    .andEqualTo("idPatientExamItem", vocaPatientExamItem.getIdPatientExamItem());
            int i1 = vocaPatientExamItemSignMapper.deleteByExample(example);
            log.info("检查项标记信息删除成功: {}", i1);

            VocaPatientExamItemSign vocapatientexamitemsign = new VocaPatientExamItemSign();
            vocapatientexamitemsign.setIdPatient(idPatient);
            vocapatientexamitemsign.setIdPatientExamItem(vocaPatientExamItem.getIdPatientExamItem());
            vocapatientexamitemsign.setExamItemSignName(examItemInfoRequest.getExamItemName());
            vocapatientexamitemsign.setSignValue(examItemInfoRequest.getExamItemView());
            vocapatientexamitemsign.setIdSevereLevel(0);
            vocapatientexamitemsign.setOperateTime(DateUtil8.getNowTime_EN());
            vocaPatientExamItemSignMapper.insertSelective(vocapatientexamitemsign);
        }
        //遍历 uploadedFileList
        List<ExamItemCheckUrl> examItemCheckUrls = examItemInfoRequest.getExamItemCheckUrls();
        if (CollUtil.isEmpty(examItemCheckUrls)) {
            return;
        }

//        // 删除旧图片
//        Example examplePic = new Example(VocaPatientExamItemPicture.class);
//        examplePic.createCriteria().andEqualTo("idPatient", idPatient)
//                .andEqualTo("idPatientExamItem", vocaPatientExamItem.getIdPatientExamItem());
//        int deletePics = vocaPatientExamItemPictureMapper.deleteByExample(examplePic);
//        log.info("检查项图片删除成功: {}", deletePics);
//        Example examplePicConvert = new Example(VocaPatientExamItemPictureConvert.class);
//        examplePicConvert.createCriteria().andEqualTo("idPatientExamItem", vocaPatientExamItem.getIdPatientExamItem());
//        int deletePicsConvert = vocaPatientExamItemPictureConvertMapper.deleteByExample(examplePicConvert);
//        log.info("检查项图片转换删除成功: {}", deletePicsConvert);
//
//
//        // 批量收集数据,最后统一插入
//        List<VocaPatientExamItemPicture> pictureList = new ArrayList<>();
//        List<VocaPatientExamItemPictureConvert> convertList = new ArrayList<>();
//        String collectionTime = DateUtil.now();
//        Operate operate = new Operate();
//        operate.setIdOperate(operateId);
//        operate.setOperateName(operateName);
//
//        for (ExamItemCheckUrl checkUrlItem : examItemCheckUrls) {
//            if (StrUtil.isBlank(checkUrlItem.getExamCheckFileUrl())) {
//                continue;
//            }
//            VocaPatientExamItemPicture examitemPicture = new VocaPatientExamItemPicture();
//            examitemPicture.setIdPatient(vocaPatientExamItem.getIdPatient());
//            examitemPicture.setIdPatientExamItem(vocaPatientExamItem.getIdPatientExamItem());
//            examitemPicture.setIdDepart(vocaPatientExamItem.getIdDepart());
//            examitemPicture.setPictureUrl(checkUrlItem.getExamCheckFileUrl());
//            examitemPicture.setCollectionTime(collectionTime);
//            examitemPicture.setFileFrom(1);
//            examitemPicture.setIsState("1");
//            examitemPicture.setFileType(Integer.valueOf(checkUrlItem.getExamCheckFileType()));
//            pictureList.add(examitemPicture);
//
//            VocaPatientExamItemPictureConvert vocaPatientExamItemPictureConvert = new VocaPatientExamItemPictureConvert();
//            vocaPatientExamItemPictureConvert.setPictureCode(checkUrlItem.getExamCheckFileUrl());
//            vocaPatientExamItemPictureConvert.setPictureUrl(checkUrlItem.getExamCheckFileUrl());
//            convertList.add(form(vocaPatientExamItemPictureConvert, examitemPicture, operate));
//        }
//
//        // 批量插入图片记录
//        if (CollUtil.isNotEmpty(pictureList)) {
//            vocaPatientExamItemPictureMapper.batchInsert(pictureList);
//            log.info("检查项图片批量插入成功: {} 条", pictureList.size());
//        }
//        // 批量插入图片转换记录
//        if (CollUtil.isNotEmpty(convertList)) {
//            vocaPatientExamItemPictureConvertMapper.batchInsert(convertList);
//            log.info("检查项图片转换批量插入成功: {} 条", convertList.size());
//        }


    }

    private void insertVocapatientExamItem(Integer idPatient, DictFeeItem dictfeeitem, DeptInfoRequest deptInfoRequest, ExamItemInfoRequest examItemInfoRequest, VocaPatientExamItem vocapatientexamitem, DictExamItem dictexamitem) {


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
            return;
        }
        // 如果属于pacs科室
        if ("PACS".equalsIgnoreCase(deptInfoRequest.getDepartType())) {
            VocaPatientExamItemSign vocapatientexamitemsign = new VocaPatientExamItemSign();
            vocapatientexamitemsign.setIdPatient(idPatient);
            vocapatientexamitemsign.setIdPatientExamItem(idPatientExamItem);
            vocapatientexamitemsign.setExamItemSignName(examItemInfoRequest.getExamItemName());
            vocapatientexamitemsign.setSignValue(examItemInfoRequest.getExamItemView());
            vocapatientexamitemsign.setIdSevereLevel(0);
            vocapatientexamitemsign.setOperateTime(DateUtil8.getNowTime_EN());
            vocaPatientExamItemSignMapper.insertSelective(vocapatientexamitemsign);
        }
        //遍历 uploadedFileList
        List<ExamItemCheckUrl> examItemCheckUrls = examItemInfoRequest.getExamItemCheckUrls();
        if (CollUtil.isEmpty(examItemCheckUrls)) {
            return;
        }

        // 批量收集数据,最后统一插入
        List<VocaPatientExamItemPicture> pictureList = new ArrayList<>();
        List<VocaPatientExamItemPictureConvert> convertList = new ArrayList<>();
        String collectionTime = DateUtil.now();
        Operate operate = new Operate();
        operate.setIdOperate(operateId);
        operate.setOperateName(operateName);

        for (ExamItemCheckUrl checkUrlItem : examItemCheckUrls) {
            if (StrUtil.isBlank(checkUrlItem.getExamCheckFileUrl())) {
                continue;
            }
            VocaPatientExamItemPicture examitemPicture = new VocaPatientExamItemPicture();
            examitemPicture.setIdPatient(vocapatientexamitem.getIdPatient());
            examitemPicture.setIdPatientExamItem(idPatientExamItem);
            examitemPicture.setIdDepart(vocapatientexamitem.getIdDepart());
            examitemPicture.setPictureUrl(checkUrlItem.getExamCheckFileUrl());
            examitemPicture.setCollectionTime(collectionTime);
            examitemPicture.setFileFrom(1);
            examitemPicture.setIsState("1");
            examitemPicture.setFileType(Integer.valueOf(checkUrlItem.getExamCheckFileType()));
            pictureList.add(examitemPicture);

            VocaPatientExamItemPictureConvert vocaPatientExamItemPictureConvert = new VocaPatientExamItemPictureConvert();
            vocaPatientExamItemPictureConvert.setPictureCode(checkUrlItem.getExamCheckFileUrl());
            vocaPatientExamItemPictureConvert.setPictureUrl(checkUrlItem.getExamCheckFileUrl());
            convertList.add(form(vocaPatientExamItemPictureConvert, examitemPicture, operate));
        }

        // 批量插入图片记录
        if (CollUtil.isNotEmpty(pictureList)) {
            vocaPatientExamItemPictureMapper.batchInsert(pictureList);
            log.info("检查项图片批量插入成功: {} 条", pictureList.size());
        }
        // 批量插入图片转换记录
        if (CollUtil.isNotEmpty(convertList)) {
            vocaPatientExamItemPictureConvertMapper.batchInsert(convertList);
            log.info("检查项图片转换批量插入成功: {} 条", convertList.size());
        }
    }

    private void splitExamItemInfoRequest(List<ExamItemInfoRequest> examItemInfoRequestList) {
        try {
            List<ExamItemInfoRequest> filterExamItemInfoRequests = examItemInfoRequestList.stream()
                    .filter(examItemInfoRequest -> StrUtil.isNotBlank(examItemInfoRequest.getExamItemName()) && examItemInfoRequest.getExamItemName().contains("肝纤维化无创诊断")).collect(Collectors.toList());
            if (CollUtil.isNotEmpty(filterExamItemInfoRequests)) {
                examItemInfoRequestList.addAll(splitFvExamItemInfoRequestList(filterExamItemInfoRequests.get(0)));
            }
        } catch (Exception e) {
            e.printStackTrace();
            log.error("检查项信息录入失败: {}", examItemInfoRequestList);
        }
    }

    /**
     * 拆分并保存检查项
     * @param vocapatientexamitem
     */
    public void splitAndSavePatientExamResultDataEntry(VocaPatientExamItem vocapatientexamitem) {

        if (null == vocapatientexamitem || StrUtil.isBlank(vocapatientexamitem.getExamItemName())) {
            return;
        }

        List<VocaPatientExamItem> examItemList = new ArrayList<>();
        // 如果检查项名称=肝纤维化无创诊断，则进行拆分
        if ("肝纤维化无创诊断".equals(vocapatientexamitem.getExamItemName())) {
            examItemList = splitFvVocaPatientExamItemList(vocapatientexamitem);


            // 查找字典肝硬度检查项id,并赋值
            Example example = new Example(DictExamItem.class);
            example.createCriteria().andEqualTo("examItemName", "肝脏硬度");
            DictExamItem ganYingDuDictExamItem = dictExamItemMapper.selectOneByExample(example);

            // 查找字典CAP(肝脂肪定量)检查项id,并赋值
            Example example1 = new Example(DictExamItem.class);
            example1.createCriteria().andEqualTo("examItemName", "CAP(肝脂肪定量)");
            DictExamItem capDictExamItem = dictExamItemMapper.selectOneByExample(example1);

            // 根据检查项名称分别设置对应的字典id
            for (VocaPatientExamItem examItem : examItemList) {
                if ("肝脏硬度".equals(examItem.getExamItemName()) && null != ganYingDuDictExamItem) {
                    examItem.setIdExamItem(ganYingDuDictExamItem.getIdExamItem());
                } else if ("CAP(肝脂肪定量)".equals(examItem.getExamItemName()) && null != capDictExamItem) {
                    examItem.setIdExamItem(capDictExamItem.getIdExamItem());
                }
            }

        }

        if (CollUtil.isEmpty(examItemList)) {
           log.warn("检查项名称={}，无拆分逻辑", vocapatientexamitem.getExamItemName());
            return;
        }

        for (VocaPatientExamItem examItem : examItemList) {
            // 查重
            Example example = new Example(VocaPatientExamItem.class);
            example.createCriteria().andEqualTo("idPatient", examItem.getIdPatient()).andEqualTo("examItemName", examItem.getExamItemName());
            List<VocaPatientExamItem> list = vocaPatientExamItemMapper.selectByExample(example);
            if (CollUtil.isNotEmpty(list)) {
                log.warn("检查项名称={}，已存在，请勿重复录入", examItem.getExamItemName());
                continue;
            }
            vocaPatientExamItemMapper.insertSelective(examItem);
        }
        log.info("检查项名称={}，拆分成功，拆分后的检查项数量={}", vocapatientexamitem.getExamItemName(), examItemList.size());

    }


    /**
     * 拆分肝纤维化无创诊断检查项(VocaPatientExamItem版本)
     *例子1(旧格式)：
     * CAP(肝脂肪定量)：306dB/m;r
     * 肝脏硬度：5.4kPa;
     * 拆分成 examItemName=CAP(肝脂肪定量)、examItemValue=306、diagnosticResult=306、unit=dB/m、examItemName=肝脏硬度、examItemValue=5.4、diagnosticResult=5.4、unit=kPa
     * 例子2(旧格式)：
     * CAP(肝脂肪定量)：210dB/m;肝脏硬度：6.5kPa;
     * 拆分成 examItemName=CAP(肝脂肪定量)、examItemValue=210、diagnosticResult=210、unit=dB/m、examItemName=肝脏硬度、examItemValue=6.5、diagnosticResult=6.5、unit=kPa
     *例子3(旧格式)：CAP(肝脂肪定量)：239dB/m;
     * 拆分成 examItemName=CAP(肝脂肪定量)、examItemValue=239、diagnosticResult=239、unit=dB/m
     * 例子4(旧格式)：CAP(肝脂肪定量)：239dB/m;\\n肝脏硬度：3.9kPa;
     * 拆分成 examItemName=CAP(肝脂肪定量)、examItemValue=239、diagnosticResult=239、unit=dB/m、examItemName=肝脏硬度、examItemValue=3.9、diagnosticResult=3.9、unit=kPa
     * 例子5(新格式)：CAP值：324dB/m,肝脏硬度值：8.4kPa
     * 拆分成 examItemName=CAP(肝脂肪定量)、examItemValue=324、diagnosticResult=324、unit=dB/m、examItemName=肝脏硬度、examItemValue=8.4、diagnosticResult=8.4、unit=kPa
     * 例子6(新格式)：CAP值：277dB/m
     * 拆分成 examItemName=CAP(肝脂肪定量)、examItemValue=277、diagnosticResult=277、unit=dB/m
     * @param vocaPatientExamItem
     * @return 拆分后的检查项集合
     */
    private List<VocaPatientExamItem> splitFvVocaPatientExamItemList(VocaPatientExamItem vocaPatientExamItem) {
        if (StrUtil.isBlank(vocaPatientExamItem.getExamItemValue())) {
            return Collections.emptyList();
        }

        List<VocaPatientExamItem> result = new ArrayList<>();
        String examItemValue = vocaPatientExamItem.getExamItemValue();

        // 先按换行符分割，再按分号或逗号分割
        // 同时处理真实换行符\n和字符串\\n
        examItemValue = examItemValue.replace("\n", ";").replace("\\n", ";");
        // 将逗号也统一替换为分号，以支持新格式
        examItemValue = examItemValue.replace(",", ";");

        // 按分号分割各个检查项
        String[] items = examItemValue.split(";");

        for (String item : items) {
            if (StrUtil.isBlank(item)) {
                continue;
            }

            // 按冒号分割检查项名称和值
            String[] parts = item.split("：");
            if (parts.length != 2) {
                continue;
            }

            String itemName = parts[0].trim();
            String valueWithUnit = parts[1].trim();

            // 去除末尾可能存在的多余字符（如 "306dB/m;r" 中的 "r"）
            // 先去除可能残留的分号及其后面的内容
            if (valueWithUnit.contains(";")) {
                valueWithUnit = valueWithUnit.substring(0, valueWithUnit.indexOf(";")).trim();
            }

            // 提取数值和单位
            // 使用正则表达式匹配数字部分和单位部分
            // 匹配模式：数字（可能包含小数点）+ 单位
            String pattern = "([0-9.]+)(.*)";
            java.util.regex.Pattern r = java.util.regex.Pattern.compile(pattern);
            java.util.regex.Matcher m = r.matcher(valueWithUnit);

            if (m.find()) {
                String value = m.group(1);
                String unit = m.group(2);

                // 标准化检查项名称：将新格式的名称转换为标准格式
                String standardItemName = normalizeExamItemName(itemName);

                // 创建新的检查项对象
                VocaPatientExamItem newItem = new VocaPatientExamItem();
                // 复制原有信息
                BeanUtil.copyProperties(vocaPatientExamItem, newItem);

                // 设置拆分后的值
                newItem.setExamItemName(standardItemName);
                newItem.setExamItemValue(value);
                newItem.setDiagnosticResult(value);
                newItem.setUnit(unit);
                // 清空ID，因为这是新创建的对象
                newItem.setIdPatientExamItem(null);

                result.add(newItem);
            }
        }

        return result;
    }

    /**
     * 拆分肝纤维化无创诊断检查项(ExamItemInfoRequest版本)
     *例子1(旧格式)：
     * CAP(肝脂肪定量)：306dB/m;r
     * 肝脏硬度：5.4kPa;
     * 拆分成 examItemName=CAP(肝脂肪定量)、examItemValue=306、examItemResult=306、unit=dB/m、examItemName=肝脏硬度、examItemValue=5.4、examItemResult=5.4、unit=kPa
     * 例子2(旧格式)：
     * CAP(肝脂肪定量)：210dB/m;肝脏硬度：6.5kPa;
     * 拆分成 examItemName=CAP(肝脂肪定量)、examItemValue=210、examItemResult=210、unit=dB/m、examItemName=肝脏硬度、examItemValue=6.5、examItemResult=6.5、unit=kPa
     *例子3(旧格式)：CAP(肝脂肪定量)：239dB/m;
     * 拆分成 examItemName=CAP(肝脂肪定量)、examItemValue=239、examItemResult=239、unit=dB/m
     * 例子4(旧格式)：CAP(肝脂肪定量)：239dB/m;\\n肝脏硬度：3.9kPa;
     * 拆分成 examItemName=CAP(肝脂肪定量)、examItemValue=239、examItemResult=239、unit=dB/m、examItemName=肝脏硬度、examItemValue=3.9、examItemResult=3.9、unit=kPa
     * 例子5(新格式)：CAP值：324dB/m,肝脏硬度值：8.4kPa
     * 拆分成 examItemName=CAP(肝脂肪定量)、examItemValue=324、examItemResult=324、unit=dB/m、examItemName=肝脏硬度、examItemValue=8.4、examItemResult=8.4、unit=kPa
     * 例子6(新格式)：CAP值：277dB/m
     * 拆分成 examItemName=CAP(肝脂肪定量)、examItemValue=277、examItemResult=277、unit=dB/m
     * @param fvExamItemInfoRequest
     * @return 拆分后的检查项集合
     */
    private List<ExamItemInfoRequest> splitFvExamItemInfoRequestList(ExamItemInfoRequest fvExamItemInfoRequest) {
        if (StrUtil.isBlank(fvExamItemInfoRequest.getExamItemValue())) {
            return Collections.emptyList();
        }

        List<ExamItemInfoRequest> result = new ArrayList<>();
        String examItemValue = fvExamItemInfoRequest.getExamItemValue();

        // 先按换行符分割，再按分号或逗号分割
        // 同时处理真实换行符\n和字符串\\n
        examItemValue = examItemValue.replace("\n", ";").replace("\\n", ";");
        // 将逗号也统一替换为分号，以支持新格式
        examItemValue = examItemValue.replace(",", ";");

        // 按分号分割各个检查项
        String[] items = examItemValue.split(";");

        for (String item : items) {
            if (StrUtil.isBlank(item)) {
                continue;
            }

            // 按冒号分割检查项名称和值
            String[] parts = item.split("：");
            if (parts.length != 2) {
                continue;
            }

            String itemName = parts[0].trim();
            String valueWithUnit = parts[1].trim();

            // 去除末尾可能存在的多余字符（如 "306dB/m;r" 中的 "r"）
            // 先去除可能残留的分号及其后面的内容
            if (valueWithUnit.contains(";")) {
                valueWithUnit = valueWithUnit.substring(0, valueWithUnit.indexOf(";")).trim();
            }

            // 提取数值和单位
            // 使用正则表达式匹配数字部分和单位部分
            // 匹配模式：数字（可能包含小数点）+ 单位
            String pattern = "([0-9.]+)(.*)";
            java.util.regex.Pattern r = java.util.regex.Pattern.compile(pattern);
            java.util.regex.Matcher m = r.matcher(valueWithUnit);

            if (m.find()) {
                String value = m.group(1);
                String unit = m.group(2);

                // 标准化检查项名称：将新格式的名称转换为标准格式
                String standardItemName = normalizeExamItemName(itemName);

                // 创建新的检查项对象
                ExamItemInfoRequest newItem = new ExamItemInfoRequest();
                // 复制原有信息
                BeanUtil.copyProperties(fvExamItemInfoRequest, newItem);

                // 设置拆分后的值
                newItem.setExamItemName(standardItemName);
                newItem.setExamItemValue(value);
                newItem.setExamItemResult(value);
                newItem.setUnit(unit);

                result.add(newItem);
            }
        }

        return result;
    }

    /**
     * 标准化检查项名称，将新格式的名称转换为标准格式
     * @param itemName 原始检查项名称
     * @return 标准化后的检查项名称
     */
    private String normalizeExamItemName(String itemName) {
        if (StrUtil.isBlank(itemName)) {
            return itemName;
        }

        // 新格式映射表：将"CAP值"、"肝脏硬度值"等转换为标准名称
        if (itemName.contains("CAP")) {
            return "CAP(肝脂肪定量)";
        } else if (itemName.contains("肝脏硬度")) {
            return "肝脏硬度";
        }

        // 如果已经是标准格式，直接返回
        return itemName;
    }

    @Transactional(rollbackFor = Exception.class)
    public void insertConclusions(Integer idPatient, PatientInfoRequest patientInfoRequest) {

        List<ConclusionAndSuggest> conclusionAndSuggestList = patientInfoRequest.getConclusionAndSuggest();
        List<HealthGuidance> healthGuidanceList = patientInfoRequest.getHealthGuidance();


        if (CollUtil.isEmpty(conclusionAndSuggestList)) {
            return;
        }
        log.info("conclusionAndSuggestList size:{}",conclusionAndSuggestList.size());

        Map<String, HealthGuidance> healthGuidanceMap = null;
        if (CollUtil.isNotEmpty(healthGuidanceList)) {
            healthGuidanceList.stream().collect(Collectors.toMap(HealthGuidance::getDiseaseName, e -> e));
        }

        List<Vocapatientconclusion> vocapatientconclusions = new ArrayList<>();

        for (ConclusionAndSuggest conclusionAndSuggest : conclusionAndSuggestList) {
            Vocapatientconclusion vocapatientconclusion = new Vocapatientconclusion();
            vocapatientconclusion.setIdPatient(idPatient);
            vocapatientconclusion.setConclusionName(conclusionAndSuggest.getConclusionName());
            vocapatientconclusion.setSuggest(conclusionAndSuggest.getSuggest());
            if (conclusionAndSuggest.getType() != null && NumberUtil.isNumber(conclusionAndSuggest.getType())) {
                vocapatientconclusion.setHealthProblemType(Integer.valueOf(conclusionAndSuggest.getType()));
            }
            vocapatientconclusion.setDisplayOrder(String.valueOf(conclusionAndSuggest.getConclusionOrder()));
            if (healthGuidanceMap != null) {
                HealthGuidance healthGuidance = healthGuidanceMap.get(conclusionAndSuggest.getConclusionName());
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

    private VocaPatientExamItemPictureConvert form(VocaPatientExamItemPictureConvert vocaPatientExamItemPictureConvert, VocaPatientExamItemPicture vocaPatientExamItemPicture,Operate operate) {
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
     * 清理体检人分科数据（不删除体检人基本信息），供importPatientResult使用
     * @param idPatient 体检人ID
     * @param isRejectSave 是否保留tr库原有结论（IsRejectSave=1时保留）
     */
    private void clearPatientDeptData(Integer idPatient, boolean isRejectSave) {
        // 先删除检查项标记，避免检查项重建后遗留旧标记或触发外键约束
        Example signExample = new Example(VocaPatientExamItemSign.class);
        signExample.createCriteria().andEqualTo("idPatient", idPatient);
        int deletedSigns = vocaPatientExamItemSignMapper.deleteByExample(signExample);
        log.info("已删除体检人ID【{}】的影响描述信息，共{}条", idPatient, deletedSigns);

        // 删除科室信息
        Example deptExample = new Example(VocaPatientDepart.class);
        deptExample.createCriteria().andEqualTo("idPatient", idPatient);
        vocaPatientDepartMapper.deleteByExample(deptExample);
        log.info("已删除体检人ID【{}】的科室信息", idPatient);

        // 删除检查项信息
        Example examExample = new Example(VocaPatientExamItem.class);
        examExample.createCriteria().andEqualTo("idPatient", idPatient);
        vocaPatientExamItemMapper.deleteByExample(examExample);
        log.info("已删除体检人ID【{}】的检查项信息", idPatient);

        // 删除收费项信息
        Example feeExample = new Example(VocaPatientFeeItem.class);
        feeExample.createCriteria().andEqualTo("idPatient", idPatient);
        vocaPatientFeeItemMapper.deleteByExample(feeExample);
        log.info("已删除体检人ID【{}】的收费项信息", idPatient);

        // 删除检查项图片信息
        Example picExample = new Example(VocaPatientExamItemPicture.class);
        picExample.createCriteria().andEqualTo("idPatient", idPatient);
        vocaPatientExamItemPictureMapper.deleteByExample(picExample);
        log.info("已删除体检人ID【{}】的检查项图片信息", idPatient);

        // 根据isRejectSave决定是否删除结论
        if (!isRejectSave) {
            Example conclusionExample = new Example(Vocapatientconclusion.class);
            conclusionExample.createCriteria().andEqualTo("idPatient", idPatient);
            vocapatientconclusionMapper.deleteByExample(conclusionExample);
            log.info("已删除体检人ID【{}】的结论信息", idPatient);
        } else {
            log.info("体检人ID【{}】IsRejectSave=1，保留tr库原有结论", idPatient);
        }
    }

    /**
     * 重置结论信息（原方法，保持兼容性）
     * @param patientCode 体检人编号
     */
    private void resetPatientConclusionInfo(String patientCode) {
        resetPatientConclusionInfo(patientCode, false);
    }

    /**
     * 重置结论信息（重载方法）
     * @param patientCode 体检人编号
     * @param isRejectAndSave 是否为"退回并保留数据"状态
     */
    private void resetPatientConclusionInfo(String patientCode, Boolean isRejectAndSave) {
        Example example = new Example(VocaPatient.class);
        example.createCriteria().andEqualTo("patientCode",patientCode)
                .andLessThanOrEqualTo("isState", "5");
        int count = vocapatientMapper.selectCountByExample(example);
        if (count == 1) {
            log.info("体检人信息已存在: {}，保留数据标志：{}", patientCode, isRejectAndSave);
            Example example4 = new Example(VocaPatient.class);
            example4.createCriteria().andEqualTo("patientCode", patientCode);
            VocaPatient vocapatient = vocapatientMapper.selectOneByExample(example4);

            // 删除科室信息
            Example example1 = new Example(VocaPatientDepart.class);
            example1.createCriteria().andEqualTo("idPatient",vocapatient.getIdPatient());
            vocaPatientDepartMapper.deleteByExample(example1);
            log.info("已删除体检人【{}】的科室信息", patientCode);

            // 删除检查项信息
            Example example2 = new Example(VocaPatientExamItem.class);
            example2.createCriteria().andEqualTo("idPatient",vocapatient.getIdPatient());
            vocaPatientExamItemMapper.deleteByExample(example2);
            log.info("已删除体检人【{}】的检查项信息", patientCode);

            // 删除收费项信息
            Example example3 = new Example(VocaPatientFeeItem.class);
            example3.createCriteria().andEqualTo("idPatient",vocapatient.getIdPatient());
            vocaPatientFeeItemMapper.deleteByExample(example3);
            log.info("已删除体检人【{}】的收费项信息", patientCode);

            // 删除检查项图片信息
            Example example6 = new Example(VocaPatientExamItemPicture.class);
            example6.createCriteria().andEqualTo("idPatient",vocapatient.getIdPatient());
            vocaPatientExamItemPictureMapper.deleteByExample(example6);
            log.info("已删除体检人【{}】的检查项图片信息", patientCode);

            // 根据isRejectAndSave参数决定是否删除结论和基本信息
            if (!isRejectAndSave) {
                // 非保留数据状态：删除结论信息
                Example example5 = new Example(Vocapatientconclusion.class);
                example5.createCriteria().andEqualTo("idPatient",vocapatient.getIdPatient());
                vocapatientconclusionMapper.deleteByExample(example5);
                log.info("已删除体检人【{}】的结论信息", patientCode);

                // 删除体检人基本信息
                vocapatientMapper.deleteByPrimaryKey(vocapatient.getIdPatient());
                log.info("已删除体检人【{}】的基本信息", patientCode);
            } else {
                // 保留数据状态：跳过结论和基本信息的删除
                log.info("体检人【{}】处于保留数据状态，跳过基本信息和结论信息的删除", patientCode);
            }
        } else if (count > 1){
            log.error("体检人编号:{},数量：{}",patientCode,count);
        }
    }

    /**
     * 更新体检人身份信息
     * @param vocapatientOld 原体检人信息
     * @param patientInfoRequest 新的体检人信息
     */
    private void updatePatientInfo(VocaPatient vocapatientOld, PatientInfoRequest patientInfoRequest) {
        log.info("开始更新体检人【{}】的身份信息", vocapatientOld.getPatientCode());

        // 更新基本信息
        vocapatientOld.setPatientName(patientInfoRequest.getPatientName());
        vocapatientOld.setSex(patientInfoRequest.getGender());
        if (!Strings.isBlank(patientInfoRequest.getAge()) && NumberUtil.isNumber(patientInfoRequest.getAge())) {
            vocapatientOld.setAge(Integer.valueOf(patientInfoRequest.getAge()));
            DateTime birthDate = DateUtil.offset(new Date(), DateField.YEAR, Integer.valueOf("-" + patientInfoRequest.getAge()));
            vocapatientOld.setBirthday(DateUtil.format(birthDate, "yyyy-MM-dd"));
        }
        vocapatientOld.setMarriage(patientInfoRequest.getMarried());
        vocapatientOld.setPhone(patientInfoRequest.getPhone());
        vocapatientOld.setCardType(patientInfoRequest.getCardType());
        if (!Strings.isBlank(patientInfoRequest.getIdCard())) {
            vocapatientOld.setIdentityCard(patientInfoRequest.getIdCard());
        }
        if (patientInfoRequest.getPic() != null) {
            vocapatientOld.setPic(patientInfoRequest.getPic());
        }
        vocapatientOld.setBriefCode(Py.codeOf(vocapatientOld.getPatientName()));
        vocapatientOld.setOperateTime(com.hjk.init.hems.hemsinterface.util.DateUtil.dateToString4(new Date()));
        vocapatientOld.setIdOperate(operateId);
        vocapatientOld.setOperateName(operateName);
        vocapatientOld.setThirdUniquePatientNumber(patientInfoRequest.getThirdUniquePatientNumber());
        vocapatientOld.setRegisterTime(patientInfoRequest.getRegisterTime());
        vocapatientOld.setStartExamTime(patientInfoRequest.getStartExamTime());
        vocapatientOld.setOrgName(patientInfoRequest.getOrgName());
        // 院区：体软 VocaPatient.District → 主检 vocapatient.HospitalCode。
        // 覆盖策略：源有值时以三方值覆盖既有值；源为空时保持目标原值，避免把已有院区擦成 NULL。
        if (StrUtil.isNotBlank(patientInfoRequest.getHospitalCode())) {
            vocapatientOld.setHospitalCode(patientInfoRequest.getHospitalCode());
        }
        vocapatientOld.setFinalExamTime(patientInfoRequest.getFirstInspectionTime());
        vocapatientOld.setFinalExamName(patientInfoRequest.getFirstInspectionDoctorName());
        if(NumberUtil.isNumber(patientInfoRequest.getFirstInspectionDoctorId())){
            Example userExample = new Example(DictUser.class);
            userExample.createCriteria().andEqualTo("thirdIdUser", patientInfoRequest.getFirstInspectionDoctorId());
            DictUser dictUser = dictUserMapper.selectOneByExample(userExample);
            if (dictUser != null) {
                vocapatientOld.setIdFinalExam(dictUser.getIdUser());
            }
        }
        vocapatientOld.setFinalJudgmentName(patientInfoRequest.getFinalInspectionDoctorName());
        vocapatientOld.setFinalJudgmentTime(patientInfoRequest.getFinalInspectionTime());
        if(NumberUtil.isNumber(patientInfoRequest.getFinalInspectionDoctorId())){
            Example userExample = new Example(DictUser.class);
            userExample.createCriteria().andEqualTo("thirdIdUser", patientInfoRequest.getFinalInspectionDoctorId());
            DictUser dictUser = dictUserMapper.selectOneByExample(userExample);
            if (dictUser != null) {
                vocapatientOld.setIdFinalJudgment(dictUser.getIdUser());
            }
        }

        vocapatientMapper.updateByPrimaryKeySelective(vocapatientOld);
        log.info("体检人【{}】身份信息更新成功", vocapatientOld.getPatientCode());

        // 更新扩展信息
        Example extendExample = new Example(VocaPatientExtend.class);
        extendExample.createCriteria().andEqualTo("idPatient", vocapatientOld.getIdPatient());
        VocaPatientExtend vocaPatientExtend = vocaPatientExtendMapper.selectOneByExample(extendExample);
        if (vocaPatientExtend != null) {
            // WJ 展示字段已由独立同步处理，缺失源扩展记录时不得覆盖目标类型。
            if (!Boolean.TRUE.equals(patientInfoRequest.getPatientDisplayInfoFromWj())) {
                vocaPatientExtend.setPhysicalTypes(patientInfoRequest.getPhysicalTypes());
                vocaPatientExtend.setPhysicalTypeName(patientInfoRequest.getPhysicalTypesName());
            }
            vocaPatientExtend.setReExamState(patientInfoRequest.getIsReExamSign() != null ?
                    Integer.valueOf(patientInfoRequest.getIsReExamSign()) : null);
            vocaPatientExtend.setPositionStatus(patientInfoRequest.getPositionStatus());
            vocaPatientExtend.setOperateTime(com.hjk.init.hems.hemsinterface.util.DateUtil.dateToString4(new Date()));
            vocaPatientExtend.setIdOperate(operateId);
            vocaPatientExtend.setOperateName(operateName);
            vocaPatientExtendMapper.updateByPrimaryKeySelective(vocaPatientExtend);
            log.info("体检人【{}】扩展信息更新成功", vocapatientOld.getPatientCode());
        }
    }

    List<String> findCanPullPatientCodes(QueryPatientCodeRequest queryPatientCodeRequest) {

        List<PatientCodeResponse> patientCodeResponses = queryReportNo(queryPatientCodeRequest);
        if (CollUtil.isEmpty(patientCodeResponses)) {
            return new ArrayList<>();
        }
        // 查询数据库是否有该报告编号
        List<String> patientCodes = patientCodeResponses.stream()
                .filter(e -> !Strings.isBlank(e.getPatientCode()))
                .map(e -> e.getPatientCode()).collect(Collectors.toList());
//        // 收集所有需要排除的患者编号
//        List<String> existingPatientCodes = new ArrayList<>();
//        for (List<String> subPatientCodes : Lists.partition(patientCodes, 100)) {
//            Example example = new Example(VocaPatient.class).selectProperties("patientCode");
//            example.createCriteria().andIn("patientCode", subPatientCodes);
//            List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(example);
//            // 收集数据库已存在的报告编号
//            existingPatientCodes.addAll(vocaPatients.stream().map(VocaPatient::getPatientCode).collect(Collectors.toList()));
//        }
//        // 排除数据库已存在的报告编号
//        patientCodes.removeAll(existingPatientCodes);


        return patientCodes;
    }

    @Override
    public void execute(Integer state, Boolean isFilterByPatientCode, Date startDate, Integer offsetDays) {
        //默认起始时间为当天0点0分0秒
        //默认结束时间为当天23点59分59
        String startDateStr = DateUtil.beginOfDay(DateUtil.offsetDay(startDate,offsetDays)).toString();
        String endDateStr = DateUtil.endOfDay(startDate).toString();

        QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
        queryPatientCodeRequest.setStartTime(startDateStr);
        queryPatientCodeRequest.setEndTime(endDateStr);
        queryPatientCodeRequest.setState(state);
        List<String> canPullPatientCodes = findCanPullPatientCodes(queryPatientCodeRequest);
        if (CollUtil.isEmpty(canPullPatientCodes)) {
            return;
        }
        log.info("可拉取结果体检编号入参：" + JSON.toJSONString(queryPatientCodeRequest));
        log.info("可拉取结果体检编号个数：{}：详细：{}",canPullPatientCodes.size(), canPullPatientCodes);

        // 限制为 100个
        if (canPullPatientCodes.size() > 10) {
            canPullPatientCodes = canPullPatientCodes.subList(0, 10);
        }

        //查询体检人检查结果
        List<ReportViewExamData> examDataList = syncExamDataMapper.queryExamResultDataByPatientCodes(canPullPatientCodes,thirdIdColumn,isAbnormalColumn);
        //查询体检人结论
        List<ReportViewConclusionData> conclusionDataList = syncExamDataMapper.queryExamConclusionDataByPatientCodes(canPullPatientCodes);

        List<PatientInfoRequest> patientInfoRequests = handleResultExamDataByFeeItem(examDataList, conclusionDataList);

        for (PatientInfoRequest patientInfoRequest : patientInfoRequests) {
            log.info("开始同步体检编号:{},体检信息：{}" , patientInfoRequest.getPatientCode(), JSON.toJSONString(patientInfoRequest));
            try {
                long start = System.currentTimeMillis();
                importPatientResult(patientInfoRequest);
                long end = System.currentTimeMillis();
                log.info("体检编号【" + patientInfoRequest.getPatientCode() + "】同步数据花费：" + (end - start)/1000 + "秒");
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public void importPatientExamData(PatientInfoRequest patientInfoRequest) {

    }

    /**
     * 历年报告同步（带追踪）
     * 复用 {@link #execute(Integer, Boolean, Date, Integer)} 的核心查询/导入逻辑，
     * 同时记录同步数量、失败体检号等信息到 CalendarDataSyncRecord
     * @param state 报告状态（6=已终检，8=已终审）
     * @param calendarDataSyncRecord 同步追踪记录
     * @param offsetDays 日期偏移天数
     */
    public void executeHistoryData(Integer state, CalendarDataSyncRecord calendarDataSyncRecord, int offsetDays) {
        // 1. 从 CalendarDataSyncRecord 解析日期，计算时间范围
        DateTime recordDate = DateUtil.parse(calendarDataSyncRecord.getFinalExamDate(), "yyyyMMdd");
        String startDateStr = DateUtil.beginOfDay(DateUtil.offsetDay(recordDate, offsetDays)).toString();
        String endDateStr = DateUtil.endOfDay(recordDate).toString();

        // 2. 标记进行中
        calendarDataSyncRecord.setSuccess(1);

        // 3. 查询候选患者编号
        QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
        queryPatientCodeRequest.setStartTime(startDateStr);
        queryPatientCodeRequest.setEndTime(endDateStr);
        queryPatientCodeRequest.setState(state);
        List<String> canPullPatientCodes = findCanPullPatientCodes(queryPatientCodeRequest);

        // 4. 记录原始报告数量
        int totalCount = canPullPatientCodes != null ? canPullPatientCodes.size() : 0;
        calendarDataSyncRecord.setOriginalReportNum(totalCount);
        if (CollUtil.isEmpty(canPullPatientCodes)) {
            log.info("历年同步 state={}，日期={}，无候选报告", state, calendarDataSyncRecord.getFinalExamDate());
            calendarDataSyncRecord.setSyncedReportNum(0);
            calendarDataSyncRecord.setSuccess(1);
            return;
        }

        log.info("历年同步开始，state={}，日期={}，候选报告数={}", state, calendarDataSyncRecord.getFinalExamDate(), canPullPatientCodes.size());

        // 5. 分批查询并导入（不复用10条限制，历年数据需完整拉取）
        int syncedCount = 0;
        List<String> failPatientCodes = new ArrayList<>();
        List<String> failMessages = new ArrayList<>();

        for (List<String> batch : Lists.partition(canPullPatientCodes, PATIENT_CODE_BATCH_SIZE)) {
            // 查询体检人检查结果
            List<ReportViewExamData> examDataList = syncExamDataMapper.queryExamResultDataByPatientCodes(batch, thirdIdColumn, isAbnormalColumn);
            // 查询体检人结论
            List<ReportViewConclusionData> conclusionDataList = syncExamDataMapper.queryExamConclusionDataByPatientCodes(batch);

            List<PatientInfoRequest> patientInfoRequests = handleResultExamDataByFeeItem(examDataList, conclusionDataList);
            for (PatientInfoRequest patientInfoRequest : patientInfoRequests) {
                if (!shouldSyncPatientResult(patientInfoRequest)) {
                    syncedCount++;
                    continue;
                }
                try {
                    patientInfoRequest.setIsCalendarData(1);
                    importPatientResult(patientInfoRequest);
                    syncedCount++;
                } catch (Exception e) {
                    failPatientCodes.add(patientInfoRequest.getPatientCode());
                    failMessages.add(e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
                    log.error("历年同步失败，state={}，体检编号={}", state, patientInfoRequest.getPatientCode(), e);
                }
            }
        }

        // 6. 更新追踪记录
        calendarDataSyncRecord.setSyncedReportNum(syncedCount);
        calendarDataSyncRecord.setFailPatientCodes(JSON.toJSONString(failPatientCodes));
        calendarDataSyncRecord.setMessage(JSON.toJSONString(failMessages));
        if (failPatientCodes.isEmpty()) {
            calendarDataSyncRecord.setSuccess(1); // 全部成功
        } else if (syncedCount == 0) {
            calendarDataSyncRecord.setSuccess(2); // 全部失败
        } else {
            calendarDataSyncRecord.setSuccess(3); // 部分成功
        }

        log.info("历年同步结束，state={}，日期={}，候选={}，成功={}，失败={}",
                state, calendarDataSyncRecord.getFinalExamDate(), totalCount, syncedCount, failPatientCodes.size());
    }

    @Override
    public void importPatientExamData(PatientInfoRequest patientInfoRequest, Boolean syncConclusion, Boolean syncStatus) {

    }

    @Override
    public List<PatientCodeResponse> queryReportNo(QueryPatientCodeRequest queryPatientCodeRequest) {
        List<PatientCodeResponse> patientCodeResponses;
        if(queryPatientCodeRequest.getState() == 6 || queryPatientCodeRequest.getState() == 8 || queryPatientCodeRequest.getState() == 9){
            patientCodeResponses = syncExamDataMapper.queryPatientCodes(queryPatientCodeRequest);
        }else {
            patientCodeResponses = syncExamDataMapper.queryCanPullPatientCodes(queryPatientCodeRequest);
        }

        if (CollUtil.isEmpty(patientCodeResponses)) {
            return new ArrayList<>();
        }
        return patientCodeResponses;
    }

    @Override
    public PatientInfoDataResponse getPatientInfoRequestList(QueryPatientCodeRequest queryPatientCodeRequest) {
        return null;
    }

    @Override
    public void pullReportByCondition(QueryPatientCodeRequest queryPatientCodeRequest) {

    }

    @Override
    public Boolean checkExamItemConsistency(ExaminationFormImportBO examinationFormImportBO, List<VocaPatientExamItem> vocaPatientExamItemList) {
        return null;
    }

    public void testPullReport(List<String> patientCodes) {
        String startDate = DateUtil.beginOfDay(DateUtil.offsetDay(new Date(), -10)).toString();
        String endDate = DateUtil.endOfDay(DateUtil.date()).toString();

        QueryPatientCodeRequest queryPatientCodeRequest = new QueryPatientCodeRequest();
        queryPatientCodeRequest.setStartTime(startDate);
        queryPatientCodeRequest.setEndTime(endDate);
        queryPatientCodeRequest.setState(4);
        //查询体检人检查结果
        List<ReportViewExamData> examDataList = syncExamDataMapper.queryExamResultDataByPatientCodes(patientCodes,thirdIdColumn,isAbnormalColumn);
        //查询体检人结论
        List<ReportViewConclusionData> conclusionDataList = syncExamDataMapper.queryExamConclusionDataByPatientCodes(patientCodes);

        List<PatientInfoRequest> patientInfoRequests = handleResultExamDataByFeeItem(examDataList, conclusionDataList);
        log.info("体检信息查询结果：{}",JSON.toJSONString(patientInfoRequests));
        for (PatientInfoRequest patientInfoRequest : patientInfoRequests) {
            try {
                long start = System.currentTimeMillis();
                importPatientResult(patientInfoRequest);
                long end = System.currentTimeMillis();
                log.info("体检编号【" + patientInfoRequest.getPatientCode() + "】同步数据花费：" + (end - start)/1000 + "秒");
            } catch (InterruptedException e) {
                log.error("体检编号【" + patientInfoRequest.getPatientCode() + "】同步异常：" + JSON.toJSONString(e));
                e.printStackTrace();
            }
        }
    }

    public void exportReportData(HttpServletResponse response, List<String> patientCodes) {
        // 根据患者编码列表获取报告数据
        List<PatientInfoRequest> reportDataList = Lists.newArrayList();
        for (String patientCode : patientCodes) {
            PatientInfoRequest patientInfoRequest = null;
            Object o = redisUtil.get(reportCacheKey + ":" + patientCode);
            try {
                patientInfoRequest = JSONObject.parseObject((String) o, PatientInfoRequest.class);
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
                    long start = System.currentTimeMillis();
                    if(Strings.isBlank(patientInfoRequest.getPatientCode())) {
                        patientInfoRequest.setPatientCode(patientInfoRequest.getPatientId());
                    }
                    if(Strings.isBlank(patientInfoRequest.getPatientCode())) {
                        patientInfoRequest.setPatientCode(patientInfoRequest.getThirdUniquePatientNumber());
                    }
                    importPatientResult(patientInfoRequest);
                    long end = System.currentTimeMillis();
                    log.info("体检编号【" + patientInfoRequest.getPatientCode() + "】同步数据花费：" + (end - start)/1000 + "秒");
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
            log.error("报告导入失败：{}", e.getMessage());
        }
    }

    /**
     * 补录图片数据：查询tr库所有体检人，如果该体检人在tr库没有图片数据，则从wj库查询并补录
     */
    public void syncMissingPictures() {
        log.info("========== 开始补录图片数据 ==========");

        // 1. 查询tr库所有体检人的patientCode
        List<VocaPatient> allPatients = vocapatientMapper.selectAll();
        if (CollUtil.isEmpty(allPatients)) {
            log.info("tr库中没有体检人数据，无需补录");
            return;
        }
        log.info("tr库共有 {} 个体检人", allPatients.size());

        int syncCount = 0;
        int skipCount = 0;
        int failCount = 0;

        for (VocaPatient patient : allPatients) {
            try {
                Integer idPatient = patient.getIdPatient();
                String patientCode = patient.getPatientCode();

                // 2. 检查tr库该体检人是否已有图片数据
                Example picExample = new Example(VocaPatientExamItemPicture.class);
                picExample.createCriteria().andEqualTo("idPatient", idPatient);
                int existingPicCount = vocaPatientExamItemPictureMapper.selectCountByExample(picExample);
                if (existingPicCount > 0) {
                    skipCount++;
                    continue;
                }

                // 3. 从wj库查询该体检人的图片数据
                Set<String> patientCodes = new HashSet<>();
                patientCodes.add(patientCode);
                List<ReportViewExamItemPicture> wjPictures = syncExamDataMapper.queryPatientExamItemPicturesByPatientCodes(patientCodes);
                if (CollUtil.isEmpty(wjPictures)) {
                    skipCount++;
                    continue;
                }

                // 4. 查询tr库该体检人的所有检查项，建立 wj的ID_PatientExamItem -> tr的ID_PatientExamItem 映射
                Example examItemExample = new Example(VocaPatientExamItem.class);
                examItemExample.createCriteria().andEqualTo("idPatient", idPatient);
                List<VocaPatientExamItem> trExamItems = vocaPatientExamItemMapper.selectByExample(examItemExample);
                if (CollUtil.isEmpty(trExamItems)) {
                    skipCount++;
                    continue;
                }
                // thirdVocaItemCode 存的是wj端的ID_PatientExamItem
                Map<Integer, VocaPatientExamItem> wjIdToTrItemMap = new HashMap<>();
                for (VocaPatientExamItem item : trExamItems) {
                    if (item.getThirdVocaItemCode() != null) {
                        wjIdToTrItemMap.put(item.getThirdVocaItemCode(), item);
                    }
                }

                // 5. 构造图片和转换记录
                List<VocaPatientExamItemPicture> pictureList = new ArrayList<>();
                List<VocaPatientExamItemPictureConvert> convertList = new ArrayList<>();
                String collectionTime = DateUtil.now();
                Operate operate = new Operate();
                operate.setIdOperate(operateId);
                operate.setOperateName(operateName);

                for (ReportViewExamItemPicture wjPic : wjPictures) {
                    if (StrUtil.isBlank(wjPic.getExamCheckFile())) {
                        continue;
                    }
                    // 通过wj端的ID_PatientExamItem找到tr端对应的检查项
                    VocaPatientExamItem trItem = wjIdToTrItemMap.get(wjPic.getIdPatientExamItem());
                    if (trItem == null) {
                        log.warn("体检编号【{}】wj图片的ID_PatientExamItem={} 在tr库找不到对应检查项，跳过",
                                patientCode, wjPic.getIdPatientExamItem());
                        continue;
                    }

                    VocaPatientExamItemPicture picture = new VocaPatientExamItemPicture();
                    picture.setIdPatient(idPatient);
                    picture.setIdPatientExamItem(trItem.getIdPatientExamItem());
                    picture.setIdDepart(trItem.getIdDepart());
                    picture.setPictureUrl(wjPic.getExamCheckFile());
                    picture.setCollectionTime(collectionTime);
                    picture.setFileFrom(1);
                    picture.setIsState("1");
                    picture.setFileType(Integer.valueOf(wjPic.getExamCheckFileType()));
                    pictureList.add(picture);

                    VocaPatientExamItemPictureConvert convert = new VocaPatientExamItemPictureConvert();
                    convert.setPictureCode(wjPic.getExamCheckFile());
                    convert.setPictureUrl(wjPic.getExamCheckFile());
                    convertList.add(form(convert, picture, operate));
                }

                // 6. 批量插入
                if (CollUtil.isNotEmpty(pictureList)) {
                    vocaPatientExamItemPictureMapper.batchInsert(pictureList);
                    log.info("体检编号【{}】补录图片 {} 条", patientCode, pictureList.size());
                }
                if (CollUtil.isNotEmpty(convertList)) {
                    vocaPatientExamItemPictureConvertMapper.batchInsert(convertList);
                }
                syncCount++;
            } catch (Exception e) {
                failCount++;
                log.error("体检编号【{}】补录图片异常：{}", patient.getPatientCode(), e.getMessage(), e);
            }
        }

        log.info("========== 图片补录完成：补录 {} 人，跳过 {} 人，失败 {} 人 ==========", syncCount, skipCount, failCount);
    }

    public PatientCompensationResult compensatePatientOrgGroupCheckFinishTime(List<String> patientCodes) {
        List<String> targetPatientCodes = normalizePatientCodes(patientCodes);
        if (CollUtil.isEmpty(targetPatientCodes)) {
            List<VocaPatient> patients = vocapatientMapper.listPatientCodesForOrgGroupCheckFinishTimeCompensation();
            if (CollUtil.isNotEmpty(patients)) {
                targetPatientCodes = patients.stream()
                        .map(VocaPatient::getPatientCode)
                        .filter(StrUtil::isNotBlank)
                        .distinct()
                        .collect(Collectors.toList());
            }
        }

        PatientCompensationResult result = new PatientCompensationResult();
        result.setTotalCount(targetPatientCodes.size());
        if (CollUtil.isEmpty(targetPatientCodes)) {
            log.info("VocaPatient orgName/groupName/checkFinishTime compensation has no patientCode to handle");
            return result;
        }

        log.info("Start VocaPatient orgName/groupName/checkFinishTime compensation, total:{}", targetPatientCodes.size());
        for (List<String> batchPatientCodes : Lists.partition(targetPatientCodes, 200)) {
            List<ReportViewExamData> wjDataList = syncExamDataMapper.queryPatientOrgGroupCheckFinishTimeByPatientCodes(batchPatientCodes);
            if (CollUtil.isEmpty(wjDataList)) {
                continue;
            }
            result.setMatchedCount(result.getMatchedCount() + wjDataList.size());
            for (ReportViewExamData wjData : wjDataList) {
                if (wjData == null || StrUtil.isBlank(wjData.getPatientCode())) {
                    continue;
                }
                int updated = vocapatientMapper.updateOrgGroupCheckFinishTimeByPatientCode(wjData);
                result.setUpdatedCount(result.getUpdatedCount() + updated);
            }
        }
        result.setUnmatchedCount(Math.max(result.getTotalCount() - result.getMatchedCount(), 0));
        log.info("Finish VocaPatient orgName/groupName/checkFinishTime compensation: {}", JSON.toJSONString(result));
        return result;
    }

    private List<String> normalizePatientCodes(List<String> patientCodes) {
        if (CollUtil.isEmpty(patientCodes)) {
            return new ArrayList<>();
        }
        return patientCodes.stream()
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());
    }

    public void pullHistoryReport() {
        try {
            Example example = new Example(CalendarDataSyncRecord.class);
            example.createCriteria().andEqualTo("success", 0);
            List<CalendarDataSyncRecord> records = calendarDataSyncRecordMapper.selectByExample(example);
            if (records == null || records.isEmpty()) {
                log.info("无待同步的历年报告记录");
                return;
            }
            log.info("待同步历年报告记录数：{}", records.size());
            for (CalendarDataSyncRecord record : records) {
                try {
                    log.info("开始同步历年报告，日期：{}，state=6", record.getFinalExamDate());
                    executeHistoryData(6, record, 0);
                    calendarDataSyncRecordMapper.updateByPrimaryKey(record);
                    log.info("历年报告 state=6 同步完成，日期：{}", record.getFinalExamDate());

                    log.info("开始同步历年报告，日期：{}，state=8", record.getFinalExamDate());
                    executeHistoryData(8, record, 0);
                    calendarDataSyncRecordMapper.updateByPrimaryKey(record);
                    log.info("历年报告 state=8 同步完成，日期：{}", record.getFinalExamDate());

                    log.info("开始同步历年报告，日期：{}，state=9", record.getFinalExamDate());
                    executeHistoryData(9, record, 0);
                    calendarDataSyncRecordMapper.updateByPrimaryKey(record);
                    log.info("历年报告 state=9 同步完成，日期：{}", record.getFinalExamDate());
                } catch (Exception e) {
                    log.error("历年报告同步异常，日期：{}", record.getFinalExamDate(), e);
                    try {
                        record.setSuccess(2);
                        record.setMessage(e.getMessage());
                        calendarDataSyncRecordMapper.updateByPrimaryKey(record);
                    } catch (Exception ex) {
                        log.error("更新历年同步记录失败，日期：{}", record.getFinalExamDate(), ex);
                    }
                }
            }
        } catch (Exception e) {
            log.error("历年报告同步定时任务异常", e);
        }
    }

    public void insertCalendarDataSyncRecord(String start, String end) {
        DateTime currTime = DateUtil.parse(end, "yyyyMMdd");
        DateTime startTime = DateUtil.parse(start, "yyyyMMdd");
        while (currTime.compareTo(startTime) >= 0 ){
            CalendarDataSyncRecord calendarDataSyncRecord = new CalendarDataSyncRecord();
            calendarDataSyncRecord.setFinalExamDate(currTime.toString("yyyyMMdd"));
            calendarDataSyncRecord.setSuccess(0);

            calendarDataSyncRecordMapper.insertSelective(calendarDataSyncRecord);
            currTime = DateUtil.offsetDay(currTime, -1);
        }
    }

    // ==================== 问卷同步 ====================

    /**
     * 从策略查询问卷数据并同步到TR（字典模式）
     * 保存逻辑参照 ExamDataServiceImpl.saveHealthQuestions
     */
    public void syncQuestionnaireFromWj(VocaPatient vocapatient) {
        try {
            String patientCode = vocapatient.getPatientCode();
            log.info("体检编号【{}】开始同步问卷数据（策略模式）", patientCode);

            // Step 1: 删除旧问卷数据
            trHmYwJkwjjgMapper.deleteSSMDetail(patientCode);
            trHmYwJkwjjgMapper.deleteSSM(patientCode);

            // Step 2: 通过策略查询问卷数据
            List<HealthQuestion> healthQuestions = getQuestionnaireQueryStrategy().queryHealthQuestions(patientCode);
            if (CollUtil.isEmpty(healthQuestions)) {
                log.info("体检编号【{}】无问卷数据，跳过保存", patientCode);
                return;
            }

            // Step 3: 写入TR（字典模式，与 saveHealthQuestions 完全一致）
            // 按 questionnaireTypeId 分组
            Map<String, List<HealthQuestion>> collect = healthQuestions.stream()
                    .filter(t -> StrUtil.isNotBlank(t.getQuestionnaireTypeId()))
                    .collect(Collectors.groupingBy(HealthQuestion::getQuestionnaireTypeId));

            for (Map.Entry<String, List<HealthQuestion>> entry : collect.entrySet()) {
                HealthQuestion firstQuestion = entry.getValue().get(0);
                String questionnaireTypeName = firstQuestion.getQuestionnaireTypeName();

                // 3a. 查/建问卷字典
                SsmProblem ssmProblem = getOrCreateSsmProblem(questionnaireTypeName);

                // 3b. 插入患者问卷记录
                TrVocaPatientSSM trSSM = new TrVocaPatientSSM();
                trSSM.setIdentityCard(vocapatient.getIdentityCard());
                trSSM.setIdPro(ssmProblem.getIdPro());
                trSSM.setFirstTitle(questionnaireTypeName);
                trSSM.setCreatetime(DateUtil.now());
                trSSM.setPatientName(vocapatient.getPatientName());
                trSSM.setSex(vocapatient.getSex());
                trSSM.setAge(vocapatient.getAge());
                trSSM.setMarriage(vocapatient.getMarriage());
                trSSM.setPhone(vocapatient.getPhone());
                trSSM.setBirthday(vocapatient.getBirthday());
                trSSM.setIdPatient(vocapatient.getIdPatient());
                trSSM.setPatientCode(vocapatient.getPatientCode());
                trVocaPatientSSMMapper.insert(trSSM);

                // 3c. 插入问卷详情
                for (HealthQuestion question : entry.getValue()) {
                    if (CollUtil.isEmpty(question.getQuestionnaireTopicList())) {
                        continue;
                    }
                    for (QuestionnaireTopic topic : question.getQuestionnaireTopicList()) {
                        // 查/建题目字典
                        Integer ansType = mapAnsType(question.getType());
                        SsmProSubject ssmProSubject = getOrCreateSsmProSubject(
                                ssmProblem.getIdPro(), topic.getQuestionnaireTopic(), ansType);

                        TrVocaPatientSSMdetail trDetail = new TrVocaPatientSSMdetail();
                        trDetail.setIdPatientSsm(String.valueOf(trSSM.getIdPatientSSM()));
                        trDetail.setIdSub(ssmProSubject.getIdSub());
                        trDetail.setSubName(topic.getQuestionnaireTopic());
                        trDetail.setIsSelected(1);

                        // 非文本类型才处理选项
                        if (ssmProSubject.getAnsType() != null && ssmProSubject.getAnsType() != 0) {
                            SsmSubChoice ssmSubChoice = getOrCreateSsmSubChoice(
                                    ssmProSubject.getIdSub(), topic.getAnswer());
                            if (ssmSubChoice.getIdChoice() != null) {
                                trDetail.setIdChoice(String.valueOf(ssmSubChoice.getIdChoice()));
                            }
                        }
                        trDetail.setChoiceName(topic.getAnswer());
                        trVocaPatientSSMDetailMapper.insert(trDetail);
                    }
                }
            }
            log.info("体检编号【{}】问卷数据同步完成，共{}个问卷", patientCode, collect.size());
        } catch (Exception e) {
            log.error("体检编号【{}】问卷同步失败", vocapatient.getPatientCode(), e);
        }
    }

    /**
     * 获取当前配置的问卷查询策略
     */
    private QuestionnaireQueryStrategy getQuestionnaireQueryStrategy() {
        QuestionnaireQueryStrategy strategy = questionnaireQueryStrategyMap.get(questionnaireStrategyName);
        if (strategy == null) {
            log.warn("未找到策略【{}】，使用默认策略", questionnaireStrategyName);
            strategy = questionnaireQueryStrategyMap.get("defaultQuestionnaireQueryStrategy");
        }
        return strategy;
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

    /**
     * 根据问卷名称查询/创建问卷字典
     */
    private SsmProblem getOrCreateSsmProblem(String firstTitle) {
        Example example = new Example(SsmProblem.class);
        example.createCriteria().andEqualTo("firstTitle", firstTitle);
        SsmProblem ssmProblem = ssmProblemDao.selectOneByExample(example);
        if (ssmProblem != null) {
            return ssmProblem;
        }
        ssmProblem = new SsmProblem();
        ssmProblem.setFirstTitle(firstTitle);
        ssmProblem.setIsState(1);
        ssmProblem.setIdOperate(operateId);
        ssmProblem.setOperateName(operateName);
        ssmProblem.setOperateTime(DateUtil.now());
        ssmProblemDao.insertSelective(ssmProblem);
        ssmProblem = ssmProblemDao.selectOneByExample(example);
        return ssmProblem;
    }

    /**
     * 根据题目名称和问卷ID查询/创建题目字典
     */
    private SsmProSubject getOrCreateSsmProSubject(Integer idPro, String subName, Integer ansType) {
        Example example = new Example(SsmProSubject.class);
        example.createCriteria().andEqualTo("idPro", idPro).andEqualTo("subName", subName);
        SsmProSubject ssmProSubject = ssmProSubjectDao.selectOneByExample(example);
        if (ssmProSubject != null) {
            return ssmProSubject;
        }
        ssmProSubject = new SsmProSubject();
        ssmProSubject.setIdPro(idPro);
        ssmProSubject.setSubName(subName);
        ssmProSubject.setIsNecessary(0);
        ssmProSubject.setAnsType(ansType);
        ssmProSubject.setIdOperate(operateId);
        ssmProSubject.setOperateName(operateName);
        ssmProSubject.setOperateTime(DateUtil.now());
        ssmProSubjectDao.insertSelective(ssmProSubject);
        ssmProSubject = ssmProSubjectDao.selectOneByExample(example);
        return ssmProSubject;
    }

    /**
     * 根据选项名称和题目ID查询/创建选项字典
     */
    private SsmSubChoice getOrCreateSsmSubChoice(Integer idSub, String choiceName) {
        if (StrUtil.isBlank(choiceName)) {
            return new SsmSubChoice();
        }
        Example example = new Example(SsmSubChoice.class);
        example.createCriteria().andEqualTo("idSub", idSub).andEqualTo("choiceName", choiceName);
        SsmSubChoice ssmSubChoice = ssmSubChoiceDao.selectOneByExample(example);
        if (ssmSubChoice != null) {
            return ssmSubChoice;
        }
        ssmSubChoice = new SsmSubChoice();
        ssmSubChoice.setIdSub(idSub);
        ssmSubChoice.setChoiceName(choiceName);
        ssmSubChoice.setIdOperate(operateId);
        ssmSubChoice.setOperateName(operateName);
        ssmSubChoice.setOperateTime(DateUtil.now());
        Integer maxOrder = ssmSubChoiceDao.selectMaxOrderBySubId(idSub);
        ssmSubChoice.setDisplayOrder(String.valueOf(maxOrder == null ? 1 : maxOrder + 1));
        ssmSubChoiceDao.insertSelective(ssmSubChoice);
        ssmSubChoice = ssmSubChoiceDao.selectOneByExample(example);
        return ssmSubChoice;
    }

    public void reSyncQuestion(String state) {
        Example example = new Example(VocaPatient.class);
        example.createCriteria()
                .andEqualTo("isState", state)
                .andEqualTo("isCalendarData", 0);
        List<VocaPatient> vocaPatients = vocapatientMapper.selectByExample(example);
        if (CollectionUtils.isEmpty(vocaPatients)) {
            return;
        }
        vocaPatients.stream().forEach(patient -> {
            try {
                if ("sqlServerQuestionnaireQueryStrategy".equals(questionnaireStrategyName)
                        || "oceanBaseQuestionnaireQueryStrategy".equals(questionnaireStrategyName)) {
                    syncQuestionnaireFromWj(patient);
                }
            } catch (Exception e) {
                log.error("重新拉取问卷任务异常，体检号：{}",patient.getPatientCode());
                e.printStackTrace();
            }
        });
    }

    public static class PatientCompensationResult {
        private int totalCount;
        private int matchedCount;
        private int updatedCount;
        private int unmatchedCount;

        public int getTotalCount() {
            return totalCount;
        }

        public void setTotalCount(int totalCount) {
            this.totalCount = totalCount;
        }

        public int getMatchedCount() {
            return matchedCount;
        }

        public void setMatchedCount(int matchedCount) {
            this.matchedCount = matchedCount;
        }

        public int getUpdatedCount() {
            return updatedCount;
        }

        public void setUpdatedCount(int updatedCount) {
            this.updatedCount = updatedCount;
        }

        public int getUnmatchedCount() {
            return unmatchedCount;
        }

        public void setUnmatchedCount(int unmatchedCount) {
            this.unmatchedCount = unmatchedCount;
        }
    }

    public void syncDictConclusion(SysnDictConclusionRequest conclusion) {
        Example exampleDictConclusion = new Example(DictConclusion.class);
        exampleDictConclusion.createCriteria().andEqualTo("conclusionName", conclusion.getConclusionName());
        List<DictConclusion> dictConclusions = dictConclusionMapper.selectByExample(exampleDictConclusion);
        if (CollectionUtils.isEmpty(dictConclusions)) {
            throw new MyBusinessException(-1, "字典结论不存在");
        }
        for (DictConclusion dictConclusion : dictConclusions) {
            dictConclusion.setAnalysis(conclusion.getAnalysis());
            dictConclusion.setSuggest(conclusion.getSuggest());
            dictConclusion.setIdSeverelevel(Objects.isNull(conclusion.getIdSevereLevel()) || conclusion.getIdSevereLevel() >= 7 ? null : 7 - conclusion.getIdSevereLevel());
            dictConclusion.setOperatename(conclusion.getOperatename());
            dictConclusion.setOperatetime(Strings.isBlank(conclusion.getOperatetime()) ? DateUtil8.getNowTime_EN() : conclusion.getOperatetime());
            dictConclusionMapper.updateByPrimaryKeySelective(dictConclusion);
        }
    }
}
