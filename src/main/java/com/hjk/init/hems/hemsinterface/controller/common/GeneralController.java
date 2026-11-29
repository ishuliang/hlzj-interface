package com.hjk.init.hems.hemsinterface.controller.common;

import com.hjk.init.hems.hemsinterface.common.ResultData;
import com.hjk.init.hems.hemsinterface.domain.bo.ConclusionResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.ExportGeneralOperateParam;
import com.hjk.init.hems.hemsinterface.domain.bo.ReportStatusResponse;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPreviewPatientIdRequest;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPreviewPatientIdResponse;
import com.hjk.init.hems.hemsinterface.domain.dto.common.LatestQuestionnaireRequest;
import com.hjk.init.hems.hemsinterface.domain.wj.WjQuestionnaireRow;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.mapper.wj.WjQuestionnaireMapper;
import com.hjk.init.hems.hemsinterface.service.common.CommonConclusionService;
import com.hjk.init.hems.hemsinterface.service.common.ReportPreviewPatientService;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Objects;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-10-30 11:29
 */
@ConditionalOnProperty(name = "spring.datasource.wj.enabled", havingValue = "true", matchIfMissing = true)
@RestController("commonGeneralController")
@RequestMapping("/common/general")
@Slf4j
@ApiModel(value = "体软体软接口", description = "体软体软接口")
public class GeneralController {

    @Resource
    private CommonConclusionService commonConclusionService;

    @Resource(name = "commonReportPreviewPatientService")
    private ReportPreviewPatientService reportPreviewPatientService;

    @Resource
    private WjQuestionnaireMapper wjQuestionnaireMapper;

    @ApiOperation(value = "查询最新一份原始问卷供主检展示")
    @PreAuthorize("hasAuthority('mainExam.latestQuestionnaire')")
    @PostMapping("/questionnaire/latest")
    public ResultData<List<WjQuestionnaireRow>> latestQuestionnaire(
            @RequestBody(required = false) LatestQuestionnaireRequest request) {
        if (request == null || !StringUtils.hasText(request.getPatientCode())) {
            return new ResultData<>(-1, null, "体检号不能为空", false);
        }
        try {
            return new ResultData<>(wjQuestionnaireMapper.queryLatestQuestionnaireData(request.getPatientCode().trim()));
        } catch (Exception e) {
            log.error("查询最新问卷失败", e);
            return new ResultData<>(-1, null, "查询最新问卷失败", false);
        }
    }

    @ApiOperation(value = "查询报告预览体软患者ID")
    @PreAuthorize("hasAuthority('thirdParty.reportPreviewPatientId')")
    @PostMapping("/report-preview/patient-id")
    public ResultData<ReportPreviewPatientIdResponse> reportPreviewPatientId(
            @RequestBody(required = false) ReportPreviewPatientIdRequest request) {
        if (request == null || !StringUtils.hasText(request.getPatientCode())) {
            return new ResultData<>(-1, null, "参数为空", false);
        }
        try {
            String patientId = reportPreviewPatientService.findThirdPatientId(request.getPatientCode());
            return new ResultData<>(new ReportPreviewPatientIdResponse(patientId));
        } catch (MyBusinessException e) {
            log.warn("查询报告预览患者ID业务失败, patientCode={}, msg={}", request.getPatientCode(), e.getMsg());
            return new ResultData<>(-1, null, e.getMsg(), false);
        } catch (Exception e) {
            log.error("查询报告预览体软患者ID失败, patientCode={}", request.getPatientCode(), e);
            return new ResultData<>(-1, null, "查询报告预览患者ID失败", false);
        }
    }


    /**
     * 体软拉取主检报告状态
     */
    @ApiOperation(value = "体软体软拉取主检报告状态")
    @GetMapping("/getReportStatus")
    public ResultData<ReportStatusResponse> getReportStatus(@RequestParam String patientCode) {
        if (Objects.isNull(patientCode)) {
            return new ResultData<>(-1, null, "参数为空", false);
        }
        log.info("体软拉取主检报告状态开始，报告编码为：{}", patientCode);
        ReportStatusResponse responseData;
        try {
            //获取结论，按照序号排序
            responseData = commonConclusionService.getReportStatus(patientCode);
        } catch (MyBusinessException e) {
            return new ResultData<>(-1, null, e.getMsg(), false);
        } catch (Exception e) {
            log.error("拉取主检报告状态失败,{}", e.getMessage());
            return new ResultData<>(-1, null, "拉取主检报告状态失败", false);
        }
        log.info("体软拉取主检报告状态结束，报告编码为：{}", patientCode);
        return new ResultData<>(responseData);
    }

    /**
     * 体软拉取主检结论
     */
    @ApiOperation(value = "体软体软拉取主检结论")
    @GetMapping("/getIntelligentConclusions")
    public ResultData<List<ConclusionResponse>> getIntelligentConclusions(@RequestParam String patientCode) {
        if (Objects.isNull(patientCode)) {
            return new ResultData<>(-1, null, "参数为空", false);
        }
        log.info("体软体软拉取主检结论开始，拉取报告编码为：{}", patientCode);
        List<ConclusionResponse> responseData;
        try {
            //获取结论，按照序号排序
            responseData = commonConclusionService.generalConclusionSync(patientCode);
        } catch (MyBusinessException e) {
            return new ResultData<>(-1, null, e.getMsg(), false);
        } catch (Exception e) {
            log.error("拉取主检结论失败,{}", e.getMessage());
            return new ResultData<>(-1, null, "拉取主检结论失败", false);
        }
        log.info("体软体软拉取主检结论结束，拉取报告编码为：{}", patientCode);
        return new ResultData<>(responseData);
    }

    /**
     * 重跑报告
     */
    @ApiOperation(value = "重跑报告")
    @GetMapping("/reRunReport")
    public ResultData reRunReport(@RequestParam String patientCode) {
        if (Objects.isNull(patientCode)) {
            return new ResultData<>(-1, null, "参数为空", false);
        }
        log.info("重跑报告开始，报告编码为：{}", patientCode);
        Boolean responseData;
        try {
            //获取结论，按照序号排序
            responseData = commonConclusionService.reRunReport(patientCode);
        } catch (MyBusinessException e) {
            return new ResultData<>(-1, null, e.getMsg(), false);
        } catch (Exception e) {
            log.error("重跑报告失败,{}", e.getMessage());
            return new ResultData<>(-1, null, "重跑报告失败", false);
        }
        log.info("重跑报告结束，报告编码为：{}", patientCode);
        return new ResultData<>(responseData);
    }

    /**
     * 拉取统计结果
     */
    @ApiOperation(value = "拉取统计结果")
    @PostMapping("/getStatisticsResult")
    public void getStatisticsResult(@RequestBody ExportGeneralOperateParam param, HttpServletResponse response) {
        if (Objects.isNull(param)) {
            return ;
        }
        log.info("拉取统计结果开始");
        try {
            //获取结论，按照序号排序
            commonConclusionService.exportGeneralOperateLog(param, response);
        } catch (Exception e) {
            log.error("拉取统计结果失败,{}", e.getMessage());
            return ;
        }
        log.info("拉取统计结果结束");
    }

    @GetMapping("sync/report")
    @ResponseBody
    public ResultData<Boolean> syncExamReport(@RequestParam("patientCode") String patientCode) throws InterruptedException {
        log.info("同步患者检查报告数据,patientCode:{}", patientCode);
        Long startTime = System.currentTimeMillis();
        commonConclusionService.syncGeneralReport(patientCode);
        log.info("{},sync/report同步检查报告耗时:{}",patientCode,System.currentTimeMillis()-startTime);
        return new ResultData<>(200,true,"成功");
    }

    @GetMapping("sync/image")
    @ResponseBody
    public ResultData<Boolean> syncExamImage(@RequestParam("patientCode") String patientCode) throws InterruptedException {
        log.info("同步患者检查报告数据,patientCode:{}", patientCode);
        Long startTime = System.currentTimeMillis();
        commonConclusionService.syncCheckViewImage(patientCode);
        log.info("{},sync/image同步检查图片耗时:{}",patientCode,System.currentTimeMillis()-startTime);
        return new ResultData<>(200,true,"成功");
    }
}
