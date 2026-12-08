package com.hjk.init.hems.hemsinterface.controller.common;

import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.common.ResultData;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrSingleExamItemTestRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.ocr.OcrSingleExamItemTestResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.SysnDictConclusionRequest;
import com.hjk.init.hems.hemsinterface.config.OccupationalSyncSwitch;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.tr.VocapatientMapper;
import com.hjk.init.hems.hemsinterface.service.common.OccupationalDictionarySyncService;
import com.hjk.init.hems.hemsinterface.service.common.PatientExamResultDataEntry;
import com.hjk.init.hems.hemsinterface.service.common.SyncConclusionDict;
import com.hjk.init.hems.hemsinterface.service.common.SyncUserDict;
import com.hjk.init.hems.hemsinterface.service.zhenlang.DictDataService;
import com.hjk.init.hems.hemsinterface.service.common.ocr.OcrExamItemTestService;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2025-01-07 11:03
 */
@Slf4j
@ConditionalOnProperty(name = "spring.datasource.wj.enabled", havingValue = "true", matchIfMissing = true)
@RestController("commonTestController")
@RequestMapping("/common/test")
public class TestController {


    private SyncUserDict syncUserDict;

    private SyncConclusionDict syncConclusionDict;

    @Resource(name = "commonPatientExamResultDataEntry")
    private PatientExamResultDataEntry patientExamResultDataEntry;

    @Resource
    private VocapatientMapper vocapatientMapper;

    @Resource
    private DictDataService dictDataService;

    @Resource(name = "commonOccupationalDictionarySync")
    private OccupationalDictionarySyncService occupationalDictionarySyncService;

    @Resource
    private OccupationalSyncSwitch occupationalSyncSwitch;

    @Resource
    private OcrExamItemTestService ocrExamItemTestService;

    @Resource(name = "syncCalendarExamDataTaskThreadPool")
    private ThreadPoolTaskExecutor syncCalendarExamDataTaskThreadPool;




    /**
     * 测试人员字典同步
     */
    @RequestMapping("syncUserDictList")
    public void syncUserDictList() {
        dictDataService.syncUserDict();
    }

    /**
     * 手动触发职业健康基础字典同步（F08-I01）。
     *
     * <p>使用注意事项：</p>
     * <p>1. 仅用于联调/运维手动补数据，推荐在服务器本机调用：
     * POST /common/test/syncOccupationalDictionary；接口不接收入参，也不需要请求体。</p>
     * <p>2. 该接口会写 tr 库的 ocd_dict_* 七张字典表与 sys_code_type（仅
     * parent_type_code in ('physical:types','position:status','radiateEvaluation')，
     * 以及 radiateEvaluation 父节点行），并按名称映射
     * ocd_dict_factor_status_fee_item.id_fee_item，主检缺同名收费项时会**自动新增收费项**；
     * 执行前需确认当前服务连接的是目标库。</p>
     * <p>3. 受总开关 occupational.enabled 控制：开关关闭时不会执行，直接返回提示。</p>
     * <p>4. 同步为全量快照，成功后各表数据与体软源库一致；效果请看日志中
     * 「职业健康字典表[...]完成：读取/新增/更新/写入失败/停用-清理孤儿」各表统计。</p>
     */
    @PostMapping("syncOccupationalDictionary")
    public ResultData<String> syncOccupationalDictionary() {
        if (!occupationalSyncSwitch.isEnabled()) {
            log.warn("手动触发职业健康基础字典同步被拒绝：开关[occupational.enabled]未开启");
            return new ResultData<>(-1, "职业健康数据同步开关[occupational.enabled]未开启，未执行");
        }
        log.info("手动触发职业健康基础字典同步");
        try {
            occupationalDictionarySyncService.execute();
            return new ResultData<>("职业健康基础字典同步执行完成，请查看日志中各表统计");
        } catch (Exception e) {
            log.error("手动触发职业健康基础字典同步失败", e);
            return new ResultData<>(-1, null, e.getMessage(), false);
        }
    }

    /**
     * 测试结论字典同步
     */
    @RequestMapping("syncConclusionDictList")
    public void syncConclusionDictList() {
        dictDataService.syncConclusionDict();
    }

    /**
     * 手动补齐主检字典：从 wj 体软字典链路读取科室、收费项、检查项，再写入 tr 主检字典。
     *
     * <p>使用注意事项：</p>
     * <p>1. 仅用于服务器临时运维补数据，推荐在服务器本机通过 curl 调用：
     * POST /common/test/completeDictByWjDictData；接口不接收入参，也不需要请求体。</p>
     * <p>2. 该接口会写 tr 库的 DictDepart、DictFeeItem、DictExamItem、DictFee_Exam，
     * 执行前需确认当前服务配置连接的是目标生产/测试库。</p>
     * <p>3. 该接口只补字典和收费项-检查项映射，不写 VocaPatientDepart、VocaPatientFeeItem、
     * VocaPatientExamItem 等体检人业务明细，不会触发报告同步。</p>
     * <p>4. 检查项按“科室-收费项-检查项”组合查漏；wj 中没有 DictFee_Exam 关联的孤立检查项不会同步。</p>
     * <p>5. 返回 data 是本次处理统计，调用后应关注日志中的重复字典、重复映射 warning。</p>
     */
    @PostMapping("completeDictByWjDictData")
    public ResultData<Map<String, Integer>> completeDictByWjDictData() {
        try {
            return new ResultData<>(patientExamResultDataEntry.completeMissingDictByWjDictData());
        } catch (MyBusinessException e) {
            log.error("按体软字典链路补全字典失败，{}", e.getMsg());
            return new ResultData<>(-1, null, e.getMsg(), false);
        } catch (Exception e) {
            log.error("按体软字典链路补全字典失败，{}", e.getMessage(), e);
            return new ResultData<>(-1, null, e.getMessage(), false);
        }
    }

    /**
     * 测试报告同步
     */
    @RequestMapping("syncExamDataList")
    public void syncExamDataList(@RequestBody List<String> patientCodes) {
        log.info("手动拉取报告入参：{}", JSON.toJSONString(patientCodes));
        patientExamResultDataEntry.testPullReport(patientCodes);
    }

    /**
     * 测试报告同步
     */
    @RequestMapping("syncExamData")
    public void syncExamDataList2(String patientCode) {
        log.info("手动拉取报告入参：{}", JSON.toJSONString(patientCode));
        patientExamResultDataEntry.testPullReport(Collections.singletonList(patientCode));
    }

    /**
     * 测试报告同步
     */
    @RequestMapping("syncExamDataListSchedule")
    public void syncExamDataList() {
        patientExamResultDataEntry.execute(4);
    }

    /**
     * 按时间拉取报告
     */
    @RequestMapping("syncExamDataListByTime")
    public void syncExamDataListByTime(@RequestParam Integer offsetDays) {
        log.info("手动拉取报告入参：{}", offsetDays);
        patientExamResultDataEntry.execute(4, true, new Date(), offsetDays);
    }

    /**
     * 同步患者信息
     */
    @RequestMapping("syncPatientInfo")
    public void syncPatientInfo() {
        patientExamResultDataEntry.execute(1);
    }

    /**
     * 导出报告数据
     */
    @PostMapping("exportReportData")
    public void exportReportData(HttpServletResponse response, @RequestBody List<String> patientCodes) {
        patientExamResultDataEntry.exportReportData(response, patientCodes);
    }

    @PostMapping("importReportData")
    public void importReportData(@RequestBody MultipartFile file) {
        patientExamResultDataEntry.importReportData(file);
    }

    @PostMapping("ocr/exam-item")
    public ResultData<OcrSingleExamItemTestResponse> testOcrExamItem(@Valid @RequestBody OcrSingleExamItemTestRequest request) {
        OcrSingleExamItemTestResponse response = ocrExamItemTestService.execute(request);
        return new ResultData<>(response);
    }

    /**
     * 补录图片数据：遍历tr库所有体检人，如果没有图片数据则从wj库查询并补录
     */
    @RequestMapping("syncMissingPictures")
    public ResultData syncMissingPictures() {
        try {
            patientExamResultDataEntry.syncMissingPictures();
            return ResultData.builder().data("补录完成").msg("补录完成").success(true).build();
        } catch (Exception e) {
            log.error("补录图片异常：{}", e.getMessage(), e);
            return ResultData.builder().data("补录失败").success(false).msg(e.getMessage()).build();
        }
    }

    /**
     * 补偿tr库VocaPatient的单位、分组和初检完成时间。
     */
    @PostMapping("compensatePatientOrgGroupCheckFinishTime")
    public ResultData<PatientExamResultDataEntry.PatientCompensationResult> compensatePatientOrgGroupCheckFinishTime(
            @RequestBody(required = false) List<String> patientCodes) {
        try {
            PatientExamResultDataEntry.PatientCompensationResult result =
                    patientExamResultDataEntry.compensatePatientOrgGroupCheckFinishTime(patientCodes);
            return new ResultData<>(result);
        } catch (Exception e) {
            log.error("补偿VocaPatient单位、分组和初检完成时间失败: {}", e.getMessage(), e);
            return new ResultData<>(-1, null, e.getMessage(), false);
        }
    }

    @PostMapping("sysnDictConclusion")
    public ResultData syncDictConclusion(@RequestBody List<SysnDictConclusionRequest> conclusions) {
        try {
            if (CollectionUtils.isEmpty(conclusions)) {
                throw new MyBusinessException(-1, "参数不合法，传入的结论为空");
            }
            for (SysnDictConclusionRequest conclusion : conclusions) {
                if (Strings.isBlank(conclusion.getConclusionName())) {
                    continue;
                }
                patientExamResultDataEntry.syncDictConclusion(conclusion);
            }
            return ResultData.builder().data("更新成功").msg("更新成功").success(true).build();
        } catch (MyBusinessException e) {
            log.error("结论{}更新失败，{}", e.getMsg());
            return ResultData.builder().data("更新失败").success(true).msg(e.getMsg()).build();
        } catch (Exception e) {
            e.printStackTrace();
            log.error("结论更新失败，{}", e.getMessage());
            return ResultData.builder().data("更新失败").success(true).msg(e.getMessage()).build();
        }
    }


    @ApiOperation(value = "历年数据抽取")
    @GetMapping(value = "/pullHistoryReport")
    public ApiResponse pullHistoryReport() {
        syncCalendarExamDataTaskThreadPool.submit(()->patientExamResultDataEntry.pullHistoryReport());
        return ApiResponse.ok("成功");
    }
    @ApiOperation(value = "手动拉取体软状态6、8、9的报告（异步）")
    @PostMapping(value = "/syncFinalReport")
    public ApiResponse syncFinalReport(@RequestParam(required = false) List<String> patientCodes,
                                       @RequestParam(required = false) List<Integer> states,
                                       @RequestParam(required = false) Integer days) {
        // 状态只允许 6、8、9，避免误传其他状态走错误的查询分支
        if (states != null && !Arrays.asList(6, 8, 9).containsAll(states)) {
            return ApiResponse.fail("states 只能是 6、8、9");
        }
        log.info("手动触发拉取终检报告，patientCodes={}，states={}，days={}", patientCodes, states, days);
        // 异步执行，避免大批量拉取导致请求超时
        syncCalendarExamDataTaskThreadPool.submit(() -> patientExamResultDataEntry.executeFinalReport(states, patientCodes, days));
        return ApiResponse.ok("已提交，进度见日志关键字：开始拉取state=");
    }

    @GetMapping("/insert/CalendarDataSyncRecord")
    public void insertCalendarDataSyncRecord(@RequestParam String start, @RequestParam String end) {
        patientExamResultDataEntry.insertCalendarDataSyncRecord(start, end);
    }

    @GetMapping("/reSyncQuestion")
    public void reSyncQuestion(@RequestParam String state) {
        patientExamResultDataEntry.reSyncQuestion(state);
    }
}
