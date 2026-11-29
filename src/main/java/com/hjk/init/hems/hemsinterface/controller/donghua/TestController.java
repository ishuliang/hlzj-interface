package com.hjk.init.hems.hemsinterface.controller.donghua;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;
import com.hjk.init.hems.hemsinterface.domain.vo.DangerValueRequestVO;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.service.donghua.*;
import com.hjk.init.hems.hemsinterface.task.donghua.SyncDataTask;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.Date;
import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2025/5/14
 */
@Slf4j
@RestController("donghuaTestController")
@RequestMapping("/donghua/test")
@ConditionalOnProperty(name = "hospital.name",havingValue = "donghua")
public class TestController {

    @Resource(name = "donghuaExamDataService")
    private ExamDataService examDataService;

    @Resource(name = "donghuaDictDataService")
    private DictDataService dictDataService;

    @Resource(name = "donghuaTestService")
    private TestService testService;

    @Resource(name = "donghuaQuestionnaireDictService")
    private QuestionnaireDictService questionnaireDictService;
    @Resource(name = "donghuaDangerValueService")
    private DangerValueService dangerValueService;

    @Resource
    private VocapatientMapper vocapatientMapper;

    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource(name = "syncCalendarExamDataTaskThreadPool")
    private ThreadPoolTaskExecutor syncCalendarExamDataTaskThreadPool;
    @Autowired(required = false)
    private SyncDataTask syncDataTask;

    @Resource
    private com.hjk.init.hems.hemsinterface.service.donghua.ai.AiFeeSplitService aiFeeSplitService;

    @Resource
    private com.hjk.init.hems.hemsinterface.service.donghua.ai.AiPromptService aiPromptService;
    @Resource(name = "donghuaReportDataService")
    private ReportDataService reportDataService;

    @ApiOperation(value = "读取报告信息测试")
    @GetMapping(value = "/reportData")
    public ApiResponse reportData(@RequestParam String patientCode) {
        return testService.reportData(patientCode);
    }

    /**
     * 测试体检编号查询
     * @param queryPatientCodeRequest
     * @return
     */
    @PostMapping("/queryReportNo")
    public List<PatientCodeResponse> queryReportNo(@RequestBody QueryPatientCodeRequest queryPatientCodeRequest) {
        return examDataService.queryReportNo(queryPatientCodeRequest);
    }

    /**
     * 测试体检拉取
     */
/*    @PostMapping("/pullReportNo")
    public void pushReportNo(@RequestBody QueryPatientCodeRequest queryPatientCodeRequest) {
        patientExamResultDataEntry.pullReportByCondition(queryPatientCodeRequest);
    }*/

    /**
     * 测试数据录入接口
     */
    @PostMapping("/dataEntry")
    public void dataEntryWitParam(@RequestBody QueryPatientCodeRequest queryPatientCodeRequest) {
        PatientInfoDataResponse patientInfoDataResponse = examDataService.getPatientInfoRequestList(queryPatientCodeRequest);
        for (PatientInfoRequest patientInfoRequest : patientInfoDataResponse.getRows()) {
            examDataService.importPatientExamData(patientInfoRequest);
        }

    }

    /**
     * 测试三方返回数据的条数
     */
    @PostMapping("/dataEntryNum")
    public ApiResponse dataEntryWithParamNum(@RequestBody QueryPatientCodeRequest queryPatientCodeRequest) {
        PatientInfoDataResponse patientInfoDataResponse = examDataService.getPatientInfoRequestList(queryPatientCodeRequest);
        log.info("{}", patientInfoDataResponse);
        log.info("条数：" + patientInfoDataResponse.getRows().size());
        return ApiResponse.ok("成功", patientInfoDataResponse);
    }

    @PostMapping("/pullReportTask")
    public void pullReportTask(@RequestBody QueryPatientCodeRequest queryPatientCodeRequest) {
        PatientInfoDataResponse patientInfoDataResponse = examDataService.getPatientInfoRequestList(queryPatientCodeRequest);
        if (patientInfoDataResponse == null || CollUtil.isEmpty(patientInfoDataResponse.getRows())) {
            log.info("查询结果为空");
            return;
        }
        // 保存检查结果
        for (PatientInfoRequest patientInfoRequest : patientInfoDataResponse.getRows()) {
            try {
                examDataService.importPatientExamData(patientInfoRequest);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }


    @ApiOperation(value = "推送报告")
    @PostMapping("/pushReport")
    public ApiResponse pushReport(@RequestBody ReportPushDTO dto) {
       return reportDataService.pushInitialReport(dto);
    }

    @ApiOperation(value = "读取体软用户")
    @GetMapping("/syncUserDict")
    public void syncUserDict() {
        dictDataService.syncUserDict();
    }

    @ApiOperation(value = "读取结论字典")
    @GetMapping(value = "/conclusionDict")
    public void conclusionDict() {
        dictDataService.syncConclusionDict();
    }

    @ApiOperation(value = "同步东华结论建议库(RP004)→ThirdDictConclusion")
    @GetMapping(value = "/syncThirdConclusionDict")
    public ApiResponse syncThirdConclusionDict() {
        dictDataService.syncThirdConclusionDict();
        return ApiResponse.ok("同步完成");
    }

    @ApiOperation(value = "读取问卷")
    @GetMapping(value = "/questionnaireDictSync")
    public void questionnaireDictSync () {
        questionnaireDictService.questionnaireDictSync();
    }

    @ApiOperation(value = "读取危机值")
    @PostMapping("/getDangerValue")
    public ApiResponse getDangerValueByPatientId(@RequestBody DangerValueRequestVO requestVO) {
        ApiResponse responseVO = dangerValueService.getDangerValueByPatientId(requestVO);
        return responseVO;
    }



    @ApiOperation(value = "读取患者结论")
    @GetMapping("/patientStatus")
    public ApiResponse patientStatus(@RequestParam String patientCode) {
        return examDataService.queryReportConclusionsData(patientCode);
    }

    @ApiOperation(value = "历年数据抽取")
    @GetMapping(value = "/pullHistoryReport")
    public ApiResponse pullHistoryReport() {
        syncCalendarExamDataTaskThreadPool.submit(()->examDataService.pullHistoryReport());
        return ApiResponse.ok("成功");
    }

    @ApiOperation(value = "数据抽取--历年")
    @GetMapping(value = "/syncCalendarPatientData")
    public ApiResponse syncCalendarPatientData(@RequestParam(required = false) Integer status,@RequestParam String startDateStr, @RequestParam Integer days) {
        Date startDate = DateUtil.parse(startDateStr, "yyyy-MM-dd");
        syncCalendarExamDataTaskThreadPool.submit(()->examDataService.syncCalendarPatientData(status,true,startDate,days));
        return ApiResponse.ok("成功");
    }
    @GetMapping("/insert/CalendarDataSyncRecord")
    public void insertCalendarDataSyncRecord(@RequestParam String start, @RequestParam String end) {
        examDataService.insertCalendarDataSyncRecord(start, end);
    }

    @ApiOperation(value = "数据抽取--非历年")
    @PostMapping(value = "/syncPatientByCodes")
    public ApiResponse syncPatientByCodes(@RequestBody QueryPatientCodeRequest queryPatientCodeRequest) {
        threadPoolTaskExecutor.submit(()->examDataService.syncPatientByCodes(queryPatientCodeRequest.getState(),queryPatientCodeRequest.getPatientCodes()));
        return ApiResponse.ok("成功");
    }

    @ApiOperation(value = "数据抽取--非历年")
    @GetMapping(value = "/pullReport")
        public ApiResponse pullReport(@RequestParam Integer status,@RequestParam String startDateStr, @RequestParam Integer days) {
        Date startDate = DateUtil.parse(startDateStr, "yyyy-MM-dd");
        threadPoolTaskExecutor.submit(()->examDataService.syncPatientData(status,true,startDate,days));
        return ApiResponse.ok("成功");
    }

    @ApiOperation(value = "导出指定体检号数据到文件")
    @PostMapping(value = "/exportPatientJson")
    public void exportPatientJson(HttpServletResponse response, @RequestBody List<String> patientCodes) {
        testService.exportPatientJson(response, patientCodes);
    }

    @ApiOperation(value = "导出指定体检号为ExaminationFormImportBO JSON文件")
    @PostMapping(value = "/exportExaminationFormJson")
    public ApiResponse exportExaminationFormJson(@RequestBody List<String> patientCodes) {
        return testService.exportExaminationFormJson(patientCodes);
    }

    @ApiOperation(value = "导入体检人json数据")
    @PostMapping(value = "/importPatientJson")
    public ApiResponse<String> importPatientJson(@RequestPart MultipartFile file) {
        testService.importPatientJson(file);
        return ApiResponse.ok("成功");
    }

    @ApiOperation(value = "更新科室")
    @GetMapping(value = "/syncDept")
    public ApiResponse syncDept() {
        dictDataService.syncDept();
        return ApiResponse.ok("成功");
    }
    @ApiOperation(value = "更新收费项")
    @GetMapping(value = "/syncFeeItem")
    public ApiResponse syncFeeItem() {
        dictDataService.syncFeeItem();
        return ApiResponse.ok("成功");
    }
    @ApiOperation(value = "更新检查项")
    @GetMapping(value = "/syncExamItem")
    public ApiResponse syncExamItem() {
        dictDataService.syncExamItem();
        return ApiResponse.ok("成功");
    }

    @ApiOperation(value = "同步打回状态")
    @GetMapping(value = "/syncRejectStatus")
    public ApiResponse syncRejectStatus(@RequestParam Integer days) {
        examDataService.syncRejectStatus(days);
        return ApiResponse.ok("成功");
    }

    @ApiOperation(value = "同步报告状态")
    @GetMapping(value = "/updateVocaPatientStatus")
    public ApiResponse updateVocaPatientStatus(@RequestParam Integer days) {
        examDataService.updateVocaPatientStatus(days);
        return ApiResponse.ok("成功");
    }

    @ApiOperation(value = "日志清理")
    @GetMapping(value = "/deleteOldLogsDatabase")
    public ApiResponse deleteOldLogsDatabase() {
        syncDataTask.deleteOldLogsDatabase();
        return ApiResponse.ok("成功");
    }

    @RequestMapping("/syncReport")
    public void syncReport(@RequestParam("patientCode") String patientCode) {
        examDataService.syncReport(patientCode);
    }

    @RequestMapping("/syncReportList")
    public void syncReport(@RequestBody List<String> patientCodeList) {
        examDataService.syncReportList(patientCodeList);
    }

    @RequestMapping("/exportData")
    public void exportData(@RequestBody ExaminationFormImportBO examinationFormImportBO) throws InterruptedException {
        examDataService.exportData(examinationFormImportBO);
    }

    @ApiOperation(value = "导入用户字典")
    @PostMapping(value = "/importUserExcel")
    public ApiResponse<String> importUserExcel(@RequestPart MultipartFile file) {

        return dictDataService.importUserExcel(file);
    }

    @ApiOperation(value = "问卷字典同步")
    @GetMapping(value = "/questionnaireSync")
    public ApiResponse<String> questionnaireSync() {
        syncDataTask.questionnaireSync();
        return ApiResponse.ok("成功");
    }



    @ApiOperation(value = "收费项AI拆分-试算（不入库）")
    @GetMapping(value = "/aiSplit")
    public ApiResponse aiSplit(@RequestParam Integer departId,
                                       @RequestParam(required = false) String departName,
                                       @RequestParam String feeName,
                                       @RequestParam String details,
                                       @RequestParam(required = false) String patientCode,
                                       @RequestParam(defaultValue = "false") boolean save) {
        java.util.List<String> detailList = new java.util.ArrayList<>();
        for (String d : details.split(",")) {
            if (cn.hutool.core.util.StrUtil.isNotBlank(d)) {
                detailList.add(d.trim());
            }
        }
        com.hjk.init.hems.hemsinterface.service.donghua.ai.FeeSplitResult r =
                aiFeeSplitService.getSplit(departId, departName, feeName, detailList, patientCode);
        java.util.Map<String, Object> data = new java.util.LinkedHashMap<>();
        data.put("source", r.getSource());
        data.put("valid", r.isValid());
        data.put("detailKey", r.getDetailKey());
        data.put("detailCount", r.getDetailCount());
        data.put("multiAssignRate", r.getMultiAssignRate());
        data.put("latencyMs", r.getLatencyMs());
        data.put("promptVersion", r.getPromptVersion());
        data.put("model", r.getModel());
        data.put("remark", r.getRemark());
        java.util.List<java.util.Map<String, Object>> atoms = new java.util.ArrayList<>();
        for (com.hjk.init.hems.hemsinterface.service.donghua.ai.FeeSplitAtom a : r.getAtoms()) {
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("name", a.getName());
            m.put("sortNo", a.getSortNo());
            m.put("items", a.getItems());
            atoms.add(m);
        }
        data.put("atoms", atoms);
        return ApiResponse.ok("成功", data);
    }

    @ApiOperation(value = "AI提示词模板-立即刷新缓存")
    @PostMapping(value = "/aiPromptReload")
    public ApiResponse aiPromptReload() {
        aiPromptService.reload();
        return ApiResponse.ok("已刷新");
    }

    @ApiOperation(value = "收费项AI拆分-清理缓存（local/redis/db/all）")
    @PostMapping(value = "/aiSplitEvict")
    public ApiResponse aiSplitEvict(@RequestParam(required = false) Integer departId,
                                    @RequestParam(defaultValue = "all") String scope) {
        return ApiResponse.ok("已清理", aiFeeSplitService.evictCache(departId, scope));
    }

    @ApiOperation(value = "收费项AI拆分-缓存现状")
    @GetMapping(value = "/aiSplitCacheStat")
    public ApiResponse aiSplitCacheStat(@RequestParam(required = false) Integer departId) {
        java.util.Map<String, Object> data = new java.util.LinkedHashMap<>();
        data.put("localCacheSize", aiFeeSplitService.localCacheSize());
        data.put("dbMappingRows", aiFeeSplitService.dbMappingCount(departId));
        return ApiResponse.ok("成功", data);
    }

}
