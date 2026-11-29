package com.hjk.init.hems.hemsinterface.controller.tianrui;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.hjk.init.hems.hemsinterface.common.ResultData;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.CancelInitialInspectionRequest;
import com.hjk.init.hems.hemsinterface.domain.dto.ExportTrReportDataDTO;
import com.hjk.init.hems.hemsinterface.domain.tr.TrHmYwJkwjjg;
import com.hjk.init.hems.hemsinterface.domain.wj.WjHmYwJkwjjg;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.TrHmYwJkwjjgMapper;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjHmYwJkwjjgMapper;
import com.hjk.init.hems.hemsinterface.service.tianrui.*;
import com.hjk.init.hems.hemsinterface.service.tianrui.impl.TianruiVerifyReport;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.List;

/**
 * @description
 * @Author RHS
 * @date 2021/4/7 17:10
 */
@Slf4j
@RestController("tianruiTestController")
@RequestMapping("tianrui/test")
public class TestController {

    @Resource
    private TrHmYwJkwjjgMapper trHmYwJkwjjgMapper;

    @Resource
    private WjHmYwJkwjjgMapper wjHmYwJkwjjgMapper;

    @Resource
    private HmYwJkwjjgService hmYwJkwjjgService;

    @Resource
    private ConclusionService conclusionService;

    @Resource
    private ExamDataService examDataService;

    @Resource
    private DictUserService dictUserService;

    @Resource
    private TianruiVerifyReport tianruiVerifyReport;

    @Resource
    private CommonTestService commonTestService;
    @Resource(name = "syncCalendarExamDataTaskThreadPool")
    private ThreadPoolTaskExecutor syncCalendarExamDataTaskThreadPool;

    @GetMapping(value = "/tr")
    public ResultData<TrHmYwJkwjjg> test() {
        TrHmYwJkwjjg trHmYwJkwjjg = trHmYwJkwjjgMapper.selectByPrimaryKey(1);
        return new ResultData<>(trHmYwJkwjjg);
    }

    @GetMapping(value = "/wj")
    public ResultData<WjHmYwJkwjjg> wj() {
        WjHmYwJkwjjg wjHmYwJkwjjg = wjHmYwJkwjjgMapper.selectByPrimaryKey(1);
        return new ResultData<>(wjHmYwJkwjjg);
    }

    @GetMapping(value = "/excuteSync")
    public ResultData<Boolean> excuteSync() {
        return new ResultData<>(hmYwJkwjjgService.excuteSync());
    }

    @GetMapping(value = "/excuteSync/test")
    public ResultData<Boolean> testExcuteSync(String pateintCode) {
        return new ResultData<>(hmYwJkwjjgService.executeSync(Arrays.asList(pateintCode)));
    }


    /**
     * 人员信息同步
     * @return
     */
    @GetMapping(value = "/userData/sync")
    public ResultData<Boolean> userDataSync() {
        dictUserService.thirdPartyUserDataSync();
        return new ResultData<>(true);
    }

    /**
     * 测试 报告推送
     */
    @GetMapping(value = "/conclusion")
    public ResultData<Boolean> conclusion(Integer idPatient,Integer popFlag) {
        conclusionService.generalConclusionSync(Arrays.asList(idPatient),popFlag);
        return new ResultData<>(true);
    }

    /**
     * 测试取消报告
     */
    @GetMapping(value = "/cancel")
    public ResultData<Boolean> cancel(String patientCode,Integer popFlag) {
        CancelInitialInspectionRequest request = new CancelInitialInspectionRequest();
        request.setPatientThirdCode(patientCode);
        request.setCancelDoctorId(1);
        conclusionService.cancelInitialInspection(request,popFlag);
        return new ResultData<>(true);
    }

    /**
     * 测试 历年报告数据接受
     */
    @GetMapping(value = "/his/accept")
    public ResultData<Boolean> accept() throws InterruptedException {
        examDataService.syncCalendarExamData();
        return new ResultData<>(true);
    }

    @GetMapping(value = "/test/tianrui/number")
    public ResultData<Boolean> testTianruiNumber() {
        conclusionService.testTianruiNumber();
        return new ResultData<>(true);
    }

    /**
     * 同步科室数据
     */
    @GetMapping(value = "/sync/depart")
    public ResultData<Boolean> syncDepartData() {
        examDataService.syncDepartData();
        return new ResultData<>(true);
    }

    /**
     * 同步字典结论数据
     */
    @GetMapping(value = "/sync/conclusion")
    public ResultData<Boolean> syncConclusionData() {
        examDataService.syncDictConclusionData();
        return new ResultData<>(true);
    }

    /**
     * 测试 同步遗漏报告数据
     */
    @GetMapping(value = "/syncNotImportPatient")
    public ResultData<Boolean> syncNotImportPatient(Integer days, Integer limit) {
        examDataService.syncNotImportPatients(days,limit);
        return new ResultData<>(true);
    }

    /**
     * 测试拉取报告
     * @return
     */
    @GetMapping(value = "/pull/report")
    public ResultData<Boolean> pullReport(String patientCode) {
        examDataService.syncExamData(Arrays.asList(patientCode), null);
        return new ResultData<>(true);
    }


    /**
     * 报告对比
     */
    @GetMapping(value = "/compare")
    public ResultData<Boolean> compare(Integer idPatient) {
        tianruiVerifyReport.execute(idPatient);
        return new ResultData<>(true);
    }

    /**
     * ftp文件同步
     */
    @GetMapping(value = "/ftp")
    public ResultData<Boolean> ftp(String patientCode) {
        log.info("ftp文件同步开始");
        examDataService.ftpFilesSync(patientCode);
        log.info("ftp文件同步结束");
        return new ResultData<>(true);
    }
    /**
     * 单ftp文件同步
     */
    @GetMapping(value = "/ftpFile")
    public ResultData<Boolean> ftpFile(String path) {
        log.info("ftp文件同步开始");
        examDataService.ftpFileSync(path);
        log.info("ftp文件同步结束");
        return new ResultData<>(true);
    }

    /**
     * 补充遗漏字典问卷
     */
    @GetMapping(value = "/loss/question")
    public ResultData<Boolean> lossQuestion() {
        log.info("开始 补充遗漏字典问卷");
        examDataService.syncDictQuestionnaire();
        examDataService.fillChoiceMissSub();
        log.info("结束 补充遗漏问卷字典");
        return new ResultData<>(true);
    }

    /**
     * 测试 报告数据是否一致
     * @param sync 是否同步
     * @param limit 校验报告数量
     * @return
     */
    @GetMapping(value = "/check/data")
    public ResultData<Boolean> checkData(@RequestParam(value = "sync",required = false) Boolean sync,@RequestParam(value = "limit",required = false) Integer limit) {
        if (limit == null) {
            limit = 3000;
        }
        if (sync == null) {
            sync = true;
        }
        log.info("开始 校验报告数据,sync:{},limit:{}",sync,limit);
        examDataService.checkExamDataTask(sync,limit);
        log.info("结束 校验报告数据");
        return new ResultData<>(true);

    }

    /**
     * 重新同步问卷数据
     */
    @PostMapping(value = "/sync/question")
    public ResultData<Boolean> reSyncQuestion(@RequestBody List<String> patientCodes) {
        log.info("开始 重新同步问卷数据");
        hmYwJkwjjgService.reSyncQuestion(patientCodes);
        log.info("结束 重新同步问卷数据");
        return new ResultData<>(true);
    }

    /**
     * 测试 同步分配信息
     */
    @GetMapping(value = "/sync/assign")
    public ResultData<Boolean> syncAssign() {
        examDataService.syncAssignDoctorInfoTask();
        return new ResultData<>(true);
    }

    /**
     * 测试 同步报告审核信息
     */
    @GetMapping(value = "/sync/audit")
    public ResultData<Boolean> syncAudit(@RequestParam Integer day) {
        examDataService.syncReportStatusTask(day);
        return new ResultData<>(true);
    }

    /**
     * 测试撤销状态同步
     * @param day
     * @return
     */
    @GetMapping(value = "/syncRejectStatus")
    public ResultData<Boolean> syncRejectStatus(@RequestParam Integer day) {
        examDataService.syncRejectStatus(day);
        return new ResultData<>(true);
    }

    /**
     * 测试同步人员字典信息
     */
    @RequestMapping("/syncUserDict")
    public void testSyncUserDict() {
        commonTestService.testSyncUserDict();
    }

    /**
     * 测试同步人员类型
     */
    @RequestMapping("/syncUserType")
    public void testSyncUserType() {
        commonTestService.testSyncUserType();
    }


    /**
     * 测试同步结论字典1信息
     */
    @RequestMapping("/syncConclusionDict1")
    public void testSyncConclusionDict1() {
        commonTestService.testSyncConclusionDict1();
    }

    /**
     * 测试同步结论字典2信息
     */
    @RequestMapping("/syncConclusionDict2")
    public void testSyncConclusionDict2() {
        commonTestService.testSyncConclusionDict2();
    }

    /**
     * 测试同步结论字典信息
     */
    @RequestMapping("/syncConclusionDict")
    public void testSyncConclusionDict() {
        commonTestService.testSyncConclusionDict();
    }

    /**
     * 测试同步结论字典信息
     */
    @RequestMapping("/syncConclusionDictPlus")
    public void testSyncConclusionDictPlus() {
        commonTestService.testSyncConclusionDictPlus();
    }

    /**
     * 测试同步问卷字典
     */
    @RequestMapping("/syncQuestionDict1")
    public void testSyncQuestionDict1() {
        commonTestService.testSyncQuestionDict1();
    }

    /**
     * 测试同步问卷字典
     */
    @RequestMapping("/syncQuestionDict2")
    public void testSyncQuestionDict2() {
        commonTestService.testSyncQuestionDict2();
    }

    /**
     * 测试同步危急值
     */
    @RequestMapping("/syncDangerValue")
    public void testSyncDangerValue() {
        commonTestService.testSyncDangerValue();
    }

    /**
     * 测试同步科室字典
     */
    @RequestMapping("/syncDeptDict")
    public void testSyncDeptDict() {
        commonTestService.testSyncDeptDict();
    }

    /**
     * 测试同步报告状态
     */
    @RequestMapping("/syncReportStatus")
    public void testSyncReportStatus(@RequestParam("patientCode") String patientCode) {
        commonTestService.testSyncReportStatus(patientCode);
    }

    /**
     * 测试同步影像图片
     */
    @RequestMapping("/syncPacsPicture")
    public void testSyncPacsPicture(@RequestBody List<String> patientCodes) {
        commonTestService.testSyncPacsPicture(patientCodes);
    }

    /**
     * 测试历年体检人信息
     */
    @RequestMapping("/syncCalendarPhysicalInfo")
    public void testSyncCalendarPhysicalInfo(@RequestParam("latestFinalExamTime") String latestFinalExamTime) {
        commonTestService.testSyncCalendarPhysicalInfo(latestFinalExamTime);
    }

    /**
     * 测试最近体检人信息
     */
    @RequestMapping("/syncLatestPhysicalInfo")
    public void testSyncLatestPhysicalInfo(@RequestBody List<String> patientCodes) {
        commonTestService.testSyncLatestPhysicalInfo(patientCodes);
    }

    /**
     * 测试科室信息
     */
    @RequestMapping("/syncDeptInfo")
    public void testSyncDeptInfo(@RequestBody List<String> patientCodes) {
        commonTestService.testSyncDeptInfo(patientCodes);
    }

    /**
     * 测试收费项信息
     */
    @RequestMapping("/syncFeeItemInfo")
    public void testSyncFeeItemInfo(@RequestBody List<String> patientCodes) {
        commonTestService.testSyncFeeItemInfo(patientCodes);
    }

    /**
     * 测试收费项信息
     */
    @RequestMapping("/syncExamItemInfo")
    public void testSyncExamItemInfo(@RequestBody List<String> patientCodes) {
        commonTestService.testSyncExamItemInfo(patientCodes);
    }

    /**
     * 测试结论建议信息
     */
    @RequestMapping("/syncConclusionAndSuggest")
    public void testSyncConclusionAndSuggest(@RequestBody List<String> patientCodes) {
        commonTestService.testSyncConclusionAndSuggest(patientCodes);
    }

    /**
     * 测试健康指导信息
     */
    @RequestMapping("/syncHealthGuide")
    public void testSyncHealthGuide(@RequestBody List<String> patientCodes) {
        commonTestService.testSyncHealthGuide(patientCodes);
    }

    /**
     * 同步历年数据
     */
    @RequestMapping("/syncCalendarData")
    public void testSyncCalendarData() {
        syncCalendarExamDataTaskThreadPool.submit(()-> examDataService.syncCalendarData());
    }

    /**
     * 同步历年数据，根据体检号
     */
    @GetMapping("/syncCalendarData/patientCode")
    public void testSyncCalendarDataPatientCode(@RequestParam String patientCode) {
        if (StrUtil.isBlank(patientCode)){
            throw new MyBusinessException(-1, "体检号不能为空");
        }
        examDataService.syncCalendarDataPatientCode(patientCode, null);
    }

    /**
     * 同步历年数据，根据日期，yyyyMMdd
     */
    @GetMapping("/syncCalendarData/date")
    public void testSyncCalendarDataDate(@RequestParam String date) {
        examDataService.syncCalendarDataPatientCode(null, date);
    }

    @GetMapping("/insert/CalendarDataSyncRecord")
    public void insertCalendarDataSyncRecord(@RequestParam String start, @RequestParam String end) {
        examDataService.insertCalendarDataSyncRecord(start, end);
    }
    /**
     * 导出报告数据
     */
    @PostMapping("exportReportData")
    public void exportReportData(HttpServletResponse response, @RequestBody List<String> patientCodes) {
        examDataService.exportReportData(response, patientCodes);
    }

    @PostMapping("importReportData")
    public void importReportData(@RequestBody MultipartFile file) {
        examDataService.importReportData(file);
    }

    /**
     * 导出报告科室、结论数据(天瑞报告)
     */
    @PostMapping("exportTrReportDataExcel")
    public void exportTrReportDataExcel(HttpServletResponse response, @RequestBody ExportTrReportDataDTO dto) {
        if (CollectionUtil.isEmpty(dto.getPatientCodes())){
            log.info("patientCodes为空");
            return;
        }
        examDataService.exportTrReportDataExcel(response, dto.getPatientCodes(), dto.getIsCalendar());
    }
    
    @ApiOperation(value = "更新dfi排序号字段")
    @GetMapping(value = "updateFeeItemOrder")
    public ApiResponse updateFeeItemOrder() {
        commonTestService.updateFeeItemOrder();
        return ApiResponse.ok("请求成功");
    }

    /**
     * 同步报告列表（包含历史报告）
     */
    @RequestMapping("/syncReportList")
    public ResultData<Boolean> syncReportList(@RequestBody List<String> patientCodeList) {
        log.info("开始同步报告列表");
        commonTestService.syncReportList(patientCodeList);
        log.info("同步报告列表完成");
        return new ResultData<>(true);
    }

    /**
     * 同步单个报告（包含历史报告）
     */
    @RequestMapping("/syncReportPlus")
    public ResultData<Boolean> syncReportPlus(@RequestParam("patientCode") String patientCode) {
        log.info("开始同步报告：{}", patientCode);
        commonTestService.syncReportPlus(patientCode);
        log.info("同步报告完成：{}", patientCode);
        return new ResultData<>(true);
    }

    /**
     * 通过Excel文件导入报告
     */
    @PostMapping("/importReportByFile")
    public ResultData<Boolean> importReportByFile(@RequestParam("file") MultipartFile file) {
        log.info("开始通过Excel文件导入报告");
        commonTestService.importReportByFile(file);
        log.info("通过Excel文件导入报告完成");
        return new ResultData<>(true);
    }
}
