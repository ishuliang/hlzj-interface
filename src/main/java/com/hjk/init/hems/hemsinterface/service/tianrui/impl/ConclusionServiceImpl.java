package com.hjk.init.hems.hemsinterface.service.tianrui.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.CancelInitialInspectionRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.TianRuiApiResponse;
import com.hjk.init.hems.hemsinterface.domain.dto.PushFirstConclusionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.TianRuiGeneralReport;
import com.hjk.init.hems.hemsinterface.domain.tr.*;
import com.hjk.init.hems.hemsinterface.domain.vo.ReportStatusInfoVO;
import com.hjk.init.hems.hemsinterface.domain.wj.VwConclusion;
import com.hjk.init.hems.hemsinterface.enums.PushReportStatusEnum;
import com.hjk.init.hems.hemsinterface.mapper.tr.*;
import com.hjk.init.hems.hemsinterface.mapper.wj.tianrui.ViewExamDataMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.tianrui.WjViewDangerValueMapper;
import com.hjk.init.hems.hemsinterface.service.SysInterfaceLogService;
import com.hjk.init.hems.hemsinterface.service.tianrui.ConclusionService;
import com.hjk.init.hems.hemsinterface.util.DateUtil8;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@Service("tianruiConclusionServiceImpl")
@Slf4j
public class ConclusionServiceImpl implements ConclusionService {

    @Resource
    private VocapatientMapper vocapatientMapper;

    @Resource
    private VocapatientconclusionMapper vocapatientconclusionMapper;

    @Resource
    private DictUserMapper dictUserMapper;

    @Resource
    private VocaPatientDepartMapper vocapatientdepartMapper;

    @Resource(name = "tianruiViewExamDataMapper")
    private ViewExamDataMapper viewExamDataMapper;
    @Resource
    private DictTempThirdConclusionMapper dictTempThirdConclusionMapper;

    @Resource
    private DictDepartMapper dictDepartMapper;

    @Resource(name = "tianruiWjViewDangerValueMapper")
    private WjViewDangerValueMapper wjViewDangerValueMapper;

    @Resource
    private TianruiVerifyReport tianruiVerifyReport;

    @Resource
    private PushReportFailLogMapper pushReportFailLogMapper;
    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private SysInterfaceLogService sysInterfaceLogService;

    private static final Map<Integer,String> ORDER_MAP = new HashMap<>();
    static {
        ORDER_MAP.put(1,"一");
        ORDER_MAP.put(2,"二");
        ORDER_MAP.put(3,"三");
        ORDER_MAP.put(4,"四");
        ORDER_MAP.put(5,"五");
        ORDER_MAP.put(6,"六");
        ORDER_MAP.put(7,"七");
        ORDER_MAP.put(8,"八");
        ORDER_MAP.put(9,"九");
        ORDER_MAP.put(10,"十");
        ORDER_MAP.put(11,"十一");
        ORDER_MAP.put(12,"十二");
        ORDER_MAP.put(13,"十三");
        ORDER_MAP.put(14,"十四");
        ORDER_MAP.put(15,"十五");
        ORDER_MAP.put(16,"十六");
        ORDER_MAP.put(17,"十七");
        ORDER_MAP.put(18,"十八");
        ORDER_MAP.put(19,"十九");
        ORDER_MAP.put(20,"二十");

    }

    @Override
    public void generalConclusionSync(List<Integer> idPatients,Integer popFlag) {

        if (CollectionUtils.isEmpty(idPatients)) {
            return;
        }
        // 准备报告数据
        List<TianRuiGeneralReport> tianRuiGeneralReportList = prepareReportData(idPatients);
        // 推送报告
        pushOneReport(tianRuiGeneralReportList,popFlag);
    }

    private List<TianRuiGeneralReport> prepareReportData(List<Integer> idPatients) {
        // 查询对应报告数据
        List<TianRuiGeneralReport> tianRuiGeneralReportList = vocapatientconclusionMapper.selectTianRuiGeneralReports(idPatients);
        if (CollectionUtils.isEmpty(tianRuiGeneralReportList)) {
            log.warn("暂无报告数据推送:{}",idPatients);
            for (Integer idPatient : idPatients) {
                updateReportPushState(idPatient, PushReportStatusEnum.PUSH_FAILED.getStatus());
            }
            return Collections.emptyList();
        }

        return tianRuiGeneralReportList;
    }

    /**
     * 修饰报告数据
     * @param tianRuiGeneralReportList
     * @return
     */
    private List<TianRuiGeneralReport> qualifyReportData(List<TianRuiGeneralReport> tianRuiGeneralReportList) {

        if (CollectionUtils.isEmpty(tianRuiGeneralReportList)) {
            log.warn("暂无报告数据推送:{}",tianRuiGeneralReportList);
            return Collections.emptyList();
        }

        // 补充天瑞结论id
        fillTianRuiIdConclusion(tianRuiGeneralReportList);

        // 根据voca结论id分组 键为voca结论id，值为conclusionId
        Map<Integer, Integer> vocaConclusionIdMap = tianRuiGeneralReportList.stream()
                .filter(tianRuiGeneralReport -> tianRuiGeneralReport.getConclusionId() != null && tianRuiGeneralReport.getIdPatientConclusion() != null)
                .collect(Collectors.toMap(TianRuiGeneralReport::getIdPatientConclusion, TianRuiGeneralReport::getConclusionId));


        // 补充报告数据
        for (TianRuiGeneralReport tianRuiGeneralReport : tianRuiGeneralReportList) {

            // 天瑞要求合并结论id不能重复，所以这里改为业务结论id,吐了
            if (1 == tianRuiGeneralReport.getIsMerge()) {
                tianRuiGeneralReport.setConclusionId(tianRuiGeneralReport.getIdPatientConclusion()+50000000);
            }

            // 补充被合并结论的父结论id
            if (2 == tianRuiGeneralReport.getIsMerge()) {
                tianRuiGeneralReport.setIdConclusionMerge(tianRuiGeneralReport.getIdPatientConclusionMerge()+50000000);
            }


            // 补充初检医生编码
            if (tianRuiGeneralReport.getIdFinalExam() != null) {
                DictUser dictUser = dictUserMapper.selectByPrimaryKey(tianRuiGeneralReport.getIdFinalExam());
                if (dictUser != null) {
                    tianRuiGeneralReport.setFirstInspectionDoctorId(dictUser.getThirdIdUser());
                }
            }


            // 补充终检医生编码和终检时间
            if (tianRuiGeneralReport.getIdFinalJudge() != null) {
                DictUser dictUser = dictUserMapper.selectByPrimaryKey(tianRuiGeneralReport.getIdFinalJudge());
                if (dictUser != null) {
                    tianRuiGeneralReport.setFinalInspectionDoctorId(dictUser.getThirdIdUser());
                }
            }
        }

        return tianRuiGeneralReportList;
    }

    /**
     *补充天瑞结论id
     * @param tianRuiGeneralReportList
     */
    synchronized private void fillTianRuiIdConclusion(List<TianRuiGeneralReport> tianRuiGeneralReportList) {

        // 过滤出 第三方结论id为空 或 大于20000000
        List<String> notSuitConclusionNames = tianRuiGeneralReportList.stream()
                .map(TianRuiGeneralReport::getConclusionName)
                .collect(Collectors.toList());

        log.info("notSuitConclusionNames:{}",notSuitConclusionNames);
        // 根据名称查询天瑞字典结论
        if (CollUtil.isNotEmpty(notSuitConclusionNames)) {
            List<VwConclusion> vwConclusions = viewExamDataMapper.selectTianRuiConclusionsByName(notSuitConclusionNames);
            Map<String, List<VwConclusion>> conclusionMap = vwConclusions.stream().collect(Collectors.groupingBy(VwConclusion::getConclusionName));
            for (TianRuiGeneralReport tianRuiGeneralReport : tianRuiGeneralReportList) {

                List<VwConclusion> vwConclusionsOld = conclusionMap.get(tianRuiGeneralReport.getConclusionName());
                if (CollUtil.isNotEmpty(vwConclusionsOld)) {
                    vwConclusionsOld.sort(Comparator.comparing(VwConclusion::getStatus, Comparator.nullsFirst(Comparator.naturalOrder())).reversed());
                    tianRuiGeneralReport.setConclusionId(Integer.valueOf(vwConclusionsOld.get(0).getConclusionId()));
                } else {
                    Example example1 = new Example(DictTempThirdConclusion.class);
                    example1.createCriteria().andEqualTo("conclusionName",tianRuiGeneralReport.getConclusionName())
                            .andEqualTo("isMerge",Integer.valueOf(tianRuiGeneralReport.getIsMerge()) == 1 ? 1 : 0);
                    DictTempThirdConclusion dictTempThirdConclusion = dictTempThirdConclusionMapper.selectOneByExample(example1);
                    Integer isMerge = 1; // 合并结论类型
                    if (dictTempThirdConclusion == null && isMerge.equals(tianRuiGeneralReport.getIsMerge())) {
                        // 保证id大于5000 0000以上 天瑞要求
                        // 查询最大的id
                        Integer maxId = dictTempThirdConclusionMapper.selectMaxId();
                        if (maxId == null) {
                            maxId = 50000000;
                        } else {
                            maxId += 1;
                        }
                        // 新增第三方结论
                        dictTempThirdConclusion = insertDictTempThirdConclusion(tianRuiGeneralReport.getConclusionName(),maxId,1);
                    }else if (dictTempThirdConclusion == null) {
                        // 保证id大于20000 0000以上 天瑞要求
                        // 查询最大的id
                        Integer maxId = dictTempThirdConclusionMapper.selectNormalMaxId();
                        if (maxId == null) {
                            maxId = 20000000;
                        } else {
                            maxId += 1;
                        }
                        // 新增第三方结论
                        dictTempThirdConclusion = insertDictTempThirdConclusion(tianRuiGeneralReport.getConclusionName(),maxId,0);
                    }
                    tianRuiGeneralReport.setConclusionId(dictTempThirdConclusion.getId());
                    log.info("补充天瑞结论名称：{}，id:{}",tianRuiGeneralReport.getConclusionName(),tianRuiGeneralReport.getConclusionId());
                }
            }
        }
    }

    private DictTempThirdConclusion insertDictTempThirdConclusion(String conclusionName, Integer maxId,Integer isMerge) {
        DictTempThirdConclusion dictTempThirdConclusion = new DictTempThirdConclusion();
        dictTempThirdConclusion.setId(maxId);
        dictTempThirdConclusion.setConclusionName(conclusionName);
        dictTempThirdConclusion.setCreator(-1);
        dictTempThirdConclusion.setCreateTime(DateUtil8.getNowTime_EN());
        dictTempThirdConclusion.setUpdater(-1);
        dictTempThirdConclusion.setUpdateTime(DateUtil8.getNowTime_EN());
        dictTempThirdConclusion.setIsDeleted(0);
        dictTempThirdConclusion.setIsMerge(isMerge);

        // 根据名称查询第三方结论
        Example example = new Example(DictTempThirdConclusion.class);
        example.createCriteria().andEqualTo("conclusionName",conclusionName)
                .andEqualTo("isMerge",isMerge);
        DictTempThirdConclusion dictTempThirdConclusionOld = dictTempThirdConclusionMapper.selectOneByExample(example);
        if (dictTempThirdConclusionOld != null) {
            return dictTempThirdConclusionOld;
        }

        dictTempThirdConclusionMapper.insertWithId(dictTempThirdConclusion);
        return dictTempThirdConclusion;
    }

    @Override
    public void testTianruiNumber() {
        // 查询体检人员编号
        Integer[] patientIds = {2087600,2089933,2092237,2087319,2090076,2092595,2092565,2092381,2092206,2092189,2092131,2092127,2092081,2091930,2091735,2091723,2091698,2091695,2091688,2091551,2091536,2091516,2091507,2091502,2091385,2091381,2091377,2091372,2091371,2091289,2091273,2091185,2091131,2091121,2091120,2091105,2091102,2091101,2091089,2091030,2090550,2090392,2090382,2090206,2090183,2090086,2101910,2101150,2101032,2100829,2100576,2100528,2100527,2099859,2099855,2099852,2099837,2099835,2099833,2099832,2099662,2099551,2099208,2099015,2098957,2098928,2098927,2098911,2098910,2098909,2098908,2098907,2098906,2098905,2098903,2098902,2098901,2098900,2098891,2098887,2098886,2098885,2098850,2098689,2098688,2098669,2098665,2098661,2098625,2098619,2098511,2098510,2098509,2098291,2098270,2098212,2098211,2098207,2098203,2098183};
        List<Map<String,String>> patientNumberMap = viewExamDataMapper.selectThirdNumber(Arrays.asList(patientIds));
        log.info("天瑞体检编号：{}",patientNumberMap);
    }

    @Override
    public TianRuiApiResponse cancelInitialInspection(CancelInitialInspectionRequest request,Integer popFlag) {

        // 如果报告未终审，则直接返回
        ReportStatusInfoVO reportInfo = getReportStatus(request.getPatientThirdCode());
        if (reportInfo == null){
            return TianRuiApiResponse.builder()
                    .status(1)
                    .message("报告取消成功")
                    .build();
        }
        if (popFlag == 2 && "0".equals(reportInfo.getFirstCheckStatus())){
            log.info("报告:{}未初检",request.getPatientThirdCode());
            return TianRuiApiResponse.builder()
                    .status(1)
                    .message("报告取消初审成功")
                    .build();
        }
        if (popFlag == 3 && "0".equals(reportInfo.getFinalCheckStatus())){
            log.info("报告:{}未终审",request.getPatientThirdCode());
            return TianRuiApiResponse.builder()
                    .status(1)
                    .message("报告取消终审成功")
                    .build();
        }

        // 更新推送状态
        return callCancelInitialInspectionProcedure(request,popFlag);
    }

    /**
     * 取消初检
     * @param request
     */
    private TianRuiApiResponse callCancelInitialInspectionProcedure(CancelInitialInspectionRequest request,Integer popFlag) {
        Map<String,Object> params = new HashMap<>();
        // popFlag 1=初检回传 2=取消初检（只传popFlag、idPatient）
        params.put("popFlag",popFlag);
        params.put("idPatient",request.getPatientThirdCode());
        params.put("departIds","");
        params.put("refuseDoctorId",request.getCancelDoctorId());
        params.put("refuseReason", "");
        params.put("status",-1);
        params.put("message","");
        log.info("取消终检参数：{}",params.toString());
        SysInterfaceLog sysInterfaceLog = sysInterfaceLogService.insertLog(request.getPatientThirdCode(), "SP_HM_HMHIS_JSCZ00", "取消初检/终检", JSON.toJSONString(params), "");
        try {
            wjViewDangerValueMapper.initialInspectionRejection(params);
            String returnMsg = StrUtil.format("取消初检结果状态：{},返回信息：{}", params.get("status"), params.get("message"));
            log.info(returnMsg);
            boolean result = Integer.valueOf("1").equals(params.get("status"));
            log.info("取消初检结果：{}",result);
            sysInterfaceLog.setReturnMsg(returnMsg);
            sysInterfaceLogService.updateLog(sysInterfaceLog);
            return TianRuiApiResponse.builder()
                    .status(Integer.valueOf(String.valueOf(params.get("status"))))
                    .message(String.valueOf(params.get("message")))
                    .build();
        } catch (Exception e) {
           e.printStackTrace();
           log.error("取消初检异常：{}",e.getMessage());
           sysInterfaceLogService.updateLogError(sysInterfaceLog, e);
            return TianRuiApiResponse.builder()
                    .status(0)
                    .message("取消异常："+e.getMessage())
                    .build();
        }

    }

    /**
     * 推送报告
     * @param tianRuiGeneralReports
     * @return
     */
    protected void pushReport(List<TianRuiGeneralReport> tianRuiGeneralReports,Integer popFlag) {

        // 按照天瑞体检编号分组
        Map<String, List<TianRuiGeneralReport>> tianRuiGeneralReportMap = tianRuiGeneralReports.stream().collect(Collectors.groupingBy(TianRuiGeneralReport::getIdPatient));

        tianRuiGeneralReportMap.forEach((idPatient, tianRuiGeneralReportList) -> {
            Boolean pushResult = true;

            // 成功 更新推送状态
            TianRuiGeneralReport tianRuiGeneralReport = tianRuiGeneralReports.get(0);
            log.info("开始推送报告：天瑞体检编号{}",tianRuiGeneralReport.getIdPatient());

            // 调用存储过程推送报告
            TianRuiApiResponse response = callPushReportProcedureTest(tianRuiGeneralReports,popFlag);

            log.info("推送报告结束：{}",tianRuiGeneralReport.getIdPatient());
        });
    }

    private TianRuiApiResponse cancelFirstExam(TianRuiGeneralReport tianRuiGeneralReport) {
        TianRuiApiResponse response;
        CancelInitialInspectionRequest cancelInitialInspectionRequest = new CancelInitialInspectionRequest();
        cancelInitialInspectionRequest.setPatientThirdCode(tianRuiGeneralReport.getIdPatient());
        cancelInitialInspectionRequest.setCancelDoctorId(Integer.valueOf(tianRuiGeneralReport.getFirstInspectionDoctorId()));
        response = cancelInitialInspection(cancelInitialInspectionRequest, 2);
        return response;
    }

    @Override
    public TianRuiApiResponse pushOneReport(List<TianRuiGeneralReport> tianRuiGeneralReports,Integer popFlag) {

        // 修饰报告数据
        tianRuiGeneralReports = qualifyReportData(tianRuiGeneralReports);

        // 成功 更新推送状态
        TianRuiGeneralReport tianRuiGeneralReport = tianRuiGeneralReports.get(0);
        log.info("开始推送报告：天瑞体检编号{}",tianRuiGeneralReport.getIdPatient());

        // 调用存储过程推送报告
        TianRuiApiResponse response = callPushReportProcedure(tianRuiGeneralReports,popFlag);

        if (!response.isSuccess()) {
            log.info("推送失败：{}",tianRuiGeneralReport.getIdPatient());
            // 记录失败日志
            recordPushLog(tianRuiGeneralReport.getIdPatient(),response.getStatus(),response.getMessage());
            log.info("推送失败记录日志：{}",tianRuiGeneralReport.getIdPatient());
            // cancelFinalExam(tianRuiGeneralReport);
            // 取消初检
            cancelFirstExam(tianRuiGeneralReport);
            log.info("取消初检：{}",tianRuiGeneralReport.getIdPatient());
            return response;
        }

        Integer generalIdPatient = tianRuiGeneralReport.getGeneralIdPatient();

        threadPoolTaskExecutor.submit(()->{
            // 先不做，等结论格式确定后调整，校验推送结论
            // List<PushReportCheckResult> verifyResultList = tianruiVerifyReport.execute(generalIdPatient);
            }
        );

        log.info("推送报告结束：{}",tianRuiGeneralReport.getIdPatient());
        return response;
    }

    /**
     * 取消终检
     * @param tianRuiGeneralReport
     * @return
     */
    protected TianRuiApiResponse cancelFinalExam(TianRuiGeneralReport tianRuiGeneralReport) {
        TianRuiApiResponse response;
        CancelInitialInspectionRequest cancelInitialInspectionRequest = new CancelInitialInspectionRequest();
        cancelInitialInspectionRequest.setPatientThirdCode(tianRuiGeneralReport.getIdPatient());
        cancelInitialInspectionRequest.setCancelDoctorId(Integer.valueOf(tianRuiGeneralReport.getFinalInspectionDoctorId()));
        response = cancelInitialInspection(cancelInitialInspectionRequest, 3);
        return response;
    }

    @Override
    public ReportStatusInfoVO getReportStatus(String patientCode) {
        ReportStatusInfoVO reportStatusInfoVO = viewExamDataMapper.selectReportStatus(patientCode);
        setReportTime(reportStatusInfoVO);
        return reportStatusInfoVO;
    }

    protected  boolean setReportTime(ReportStatusInfoVO reportStatusInfoVO) {
        // 如果不为空 则处理日期
        if (reportStatusInfoVO == null) {
            return false;
        }
        try {
            // 初检时间 20240101 转成 2024-01-01
            if (StringUtils.isNotBlank(reportStatusInfoVO.getFirstCheckDate())) {
                DateTime dateTime = DateUtil.parse(reportStatusInfoVO.getFirstCheckDate(), "yyyyMMdd");
                reportStatusInfoVO.setFirstCheckDate(DateUtil.format(dateTime, "yyyy-MM-dd"));
                reportStatusInfoVO.setFirstCheckTime(reportStatusInfoVO.getFirstCheckDate() + " " + reportStatusInfoVO.getFirstCheckTime());
            }
            // 终审时间
            if (StringUtils.isNotBlank(reportStatusInfoVO.getFinalCheckDate())) {
                DateTime dateTime = DateUtil.parse(reportStatusInfoVO.getFinalCheckDate(), "yyyyMMdd");
                reportStatusInfoVO.setFinalCheckDate(DateUtil.format(dateTime, "yyyy-MM-dd"));
                reportStatusInfoVO.setFinalCheckTime(reportStatusInfoVO.getFinalCheckDate() + " " + reportStatusInfoVO.getFinalCheckTime());
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
        return true;
    }

    /**
     * 记录推送日志
     * @param patientCode
     * @param status
     * @param message
     */
    protected void recordPushLog(String patientCode, Integer status, String message) {
        try {

            // 如果之前有推送失败的记录，先删除
            Example example = new Example(PushReportFailLog.class);
            example.createCriteria()
                    .andEqualTo("patientCode",patientCode)
                    .andEqualTo("deleted",0);
            List<PushReportFailLog> pushReportFailLogs = pushReportFailLogMapper.selectByExample(example);
            if (CollUtil.isNotEmpty(pushReportFailLogs)) {
                pushReportFailLogs.forEach(pushReportFailLog -> {
                    pushReportFailLog.setDeleted(1);
                    pushReportFailLogMapper.updateByPrimaryKeySelective(pushReportFailLog);
                });
            }

            // 记录推送日志
            PushReportFailLog pushReportFailLog = new PushReportFailLog();
            pushReportFailLog.setPatientCode(patientCode);
            pushReportFailLog.setDeleted(0);
            pushReportFailLog.setFailReason(message);
            pushReportFailLog.setCreateTime(DateUtil8.getNowTime_EN());
            int i = pushReportFailLogMapper.insertSelective(pushReportFailLog);
            log.info("推送日志,记录条数：{}",i);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 调用存储过程推送报告
     * @param tianRuiGeneralReports
     * @return
     */
    private TianRuiApiResponse callPushReportProcedure(List<TianRuiGeneralReport> tianRuiGeneralReports,Integer popFlag) {

        // 调用存储过程推送报告
        if (CollectionUtils.isEmpty(tianRuiGeneralReports)) {
            return TianRuiApiResponse.builder()
                    .status(0)
                    .message("推送报告数据为空")
                    .build();
        }


        // 构造参数
        PushFirstConclusionDTO pushFirstConclusionDTO = constructPushReportParams(tianRuiGeneralReports);
        log.info("推送报告id：{},返回状态：{}，返回结果：{}",pushFirstConclusionDTO.getIdPatient(),pushFirstConclusionDTO.getStatus(),pushFirstConclusionDTO.getMessage());

        Map<String,Object> params = new HashMap<>();
        // popFlag 1=初检回传 2=终检回传（只传popFlag、idPatient）
        params.put("popFlag",popFlag);
        params.put("idPatient",pushFirstConclusionDTO.getIdPatient());
        params.put("conclusions",pushFirstConclusionDTO.getConclusions());
        params.put("firstInspectionTime",pushFirstConclusionDTO.getFirstInspectionTime());
        params.put("firstInspectDoctorId",pushFirstConclusionDTO.getFirstDoctorId());
        params.put("review",pushFirstConclusionDTO.getReview());
        params.put("PZSRQSJ","");
        params.put("PZSYSID","");
        if (Integer.valueOf(2).equals(popFlag)) {
            params.put("PZSRQSJ",pushFirstConclusionDTO.getFinalInspectionTime());
            params.put("PZSYSID",pushFirstConclusionDTO.getFinalDoctorId());
        }
        log.info("推送参数:{}", new JSONObject(params));

        params.put("status",pushFirstConclusionDTO.getStatus());
        params.put("message",pushFirstConclusionDTO.getMessage());

        SysInterfaceLog sysInterfaceLog = sysInterfaceLogService.insertLog(pushFirstConclusionDTO.getIdPatient(), "SP_HM_HMHIS_ZJJLCZ", "结论推送", JSON.toJSONString(tianRuiGeneralReports), JSON.toJSONString(params));
        try {
            viewExamDataMapper.callPushReport(params);
        } catch (Exception e) {
            sysInterfaceLogService.updateLogError(sysInterfaceLog, e);
            e.printStackTrace();
            log.error("推送报告异常：{}",e.getMessage());
            return TianRuiApiResponse.builder()
                    .status(0)
                    .message("推送异常："+e.getMessage())
                    .build();
        }
        String returnMsg = StrUtil.format("推送报告结果状态：{},返回信息：{}", params.get("status"), params.get("message"));
        log.info(returnMsg);

        Integer status = Integer.valueOf(String.valueOf(params.get("status")));
        if (Integer.valueOf(3).equals(status)) {
            log.warn("报告：{}已经推送过",pushFirstConclusionDTO.getIdPatient());
            status = 3;
        }
        sysInterfaceLog.setReturnMsg(returnMsg);
        sysInterfaceLogService.updateLog(sysInterfaceLog);

        return TianRuiApiResponse.builder()
                .status(status)
                .message(String.valueOf(params.get("message")))
                .build();
    }


    /**
     * 调用存储过程推送报告 测试打印参数
     * @param tianRuiGeneralReports
     * @return
     */
    private TianRuiApiResponse callPushReportProcedureTest(List<TianRuiGeneralReport> tianRuiGeneralReports,Integer popFlag) {

        // 调用存储过程推送报告
        if (CollectionUtils.isEmpty(tianRuiGeneralReports)) {
            return TianRuiApiResponse.builder()
                    .status(0)
                    .message("推送报告数据为空")
                    .build();
        }

        // 构造参数
        PushFirstConclusionDTO pushFirstConclusionDTO = constructPushReportParams(tianRuiGeneralReports);
        log.info("推送报告id：{},返回状态：{}，返回结果：{}",pushFirstConclusionDTO.getIdPatient(),pushFirstConclusionDTO.getStatus(),pushFirstConclusionDTO.getMessage());

        Map<String,Object> params = new HashMap<>();
        // popFlag 1=初检回传 2=取消初检（只传popFlag、idPatient） 3=终检回传
        params.put("popFlag",popFlag);
        params.put("idPatient",pushFirstConclusionDTO.getIdPatient());
        params.put("conclusions",pushFirstConclusionDTO.getConclusions());
        params.put("firstInspectionTime",pushFirstConclusionDTO.getFirstInspectionTime());
        params.put("firstInspectDoctorId",pushFirstConclusionDTO.getFirstDoctorId());
        params.put("review",pushFirstConclusionDTO.getReview());
        if (Integer.valueOf(2).equals(popFlag)) {
            params.put("PZSRQSJ",pushFirstConclusionDTO.getFirstInspectionTime());
            params.put("PZSYSID",pushFirstConclusionDTO.getFinalDoctorId());
        }
        log.info("推送参数:{}", new JSONObject(params));

        params.put("status",pushFirstConclusionDTO.getStatus());
        params.put("message",pushFirstConclusionDTO.getMessage());

        return TianRuiApiResponse.builder()
                .build();
    }

    /**
     * 构造推送报告参数
     * @param tianRuiGeneralReports
     * @return
     */
    private PushFirstConclusionDTO constructPushReportParams(List<TianRuiGeneralReport> tianRuiGeneralReports) {

        TianRuiGeneralReport tianRuiGeneralReport = tianRuiGeneralReports.get(0);
                String conclusions = tianRuiGeneralReports.stream()
                .map(e -> {
                    // 暂时移除暂未生成
                    if (StrUtil.isNotBlank(e.getSuggest()) && e.getSuggest().contains("暂未生成")) {
                        e.setSuggest(e.getSuggest().replace("暂未生成",""));
                    }
                    return e;
                }).map(e -> {
                    if (null == e.getConclusionId() || StrUtil.isBlank(e.getConclusionName()) || null == e.getDisplayOrder() || null == e.getIsMerge() || null == e.getHealthProblemType()) {
                        log.warn("{},发送数据有为空的情况：结论id:{},结论名称：{}，结论合并类型：{}，结论排序好：{},主要一般健康问题：{}",tianRuiGeneralReport.getIdPatient(),e.getConclusionId(),e.getConclusionName(),e.getIsMerge(),e.getDisplayOrder(),e.getHealthProblemType());
                    }
                    return e;
                })
                .map(e -> e.getConclusionId()
                        +"##"+ e.getConclusionName()
                        +"##" + e.getSuggest()
                        +"##"+ e.getHealthGuidance()
                        +"##"+e.getDisplayOrder()+"##"+e.getHealthProblemType()+"##"+e.getServerLevel()+"##"+e.getIsMerge()
                        +"##"+e.getIdConclusionMerge()).collect(Collectors.joining("@@")).replace("null","");

        // 科室
        List<VocaPatientDepart> vocaPatientDeparts = vocapatientdepartMapper.selectByIdPatientWithOrder(tianRuiGeneralReport.getGeneralIdPatient());
        if (CollectionUtils.isEmpty(vocaPatientDeparts)) {
            log.error("推送报告失败，体检单科室数据不存在：{}",tianRuiGeneralReport.getGeneralIdPatient());
            return null;
        }

        StringBuilder departView = new StringBuilder();
        for (int i = 0; i < vocaPatientDeparts.size(); i++) {
            VocaPatientDepart vocaPatientDepart = vocaPatientDeparts.get(i);
            departView.append(ORDER_MAP.get(i+1)).append("、")
                    .append(vocaPatientDepart.getDepartName())
                    .append("： \n").append(vocaPatientDepart.getSummary())
                    .append("\n\n");
        }

        PushFirstConclusionDTO pushFirstConclusionDTO = new PushFirstConclusionDTO();
        pushFirstConclusionDTO.setIdPatient(tianRuiGeneralReport.getIdPatient());
        pushFirstConclusionDTO.setConclusions(conclusions);
        pushFirstConclusionDTO.setFirstInspectionTime(DateUtil8.getNowTime_EN());
        pushFirstConclusionDTO.setFirstDoctorId(tianRuiGeneralReport.getFirstInspectionDoctorId());
        pushFirstConclusionDTO.setReview(departView.toString());
        pushFirstConclusionDTO.setFinalDoctorId(tianRuiGeneralReport.getFinalInspectionDoctorId());
        pushFirstConclusionDTO.setFinalInspectionTime(tianRuiGeneralReport.getFinalInspectionTime());

        log.info("推送报告参数：{}",pushFirstConclusionDTO);

        return pushFirstConclusionDTO;
    }

    /**
     * 更新报告推送状态
     * @param generalIdPatient
     * @param status
     * @return
     */
    private int updateReportPushState(Integer generalIdPatient, Integer status) {
        return vocapatientMapper.updatePushState(generalIdPatient, status);
    }
}
