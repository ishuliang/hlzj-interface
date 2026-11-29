package com.hjk.init.hems.hemsinterface.controller.tianrui;

import cn.hutool.json.JSONObject;
import com.hjk.init.hems.hemsinterface.common.ResultData;
import com.hjk.init.hems.hemsinterface.domain.bo.*;
import com.hjk.init.hems.hemsinterface.domain.dto.TianRuiGeneralReport;
import com.hjk.init.hems.hemsinterface.domain.vo.ReportStatusInfoVO;
import com.hjk.init.hems.hemsinterface.service.tianrui.ConclusionService;
import com.hjk.init.hems.hemsinterface.service.tianrui.DangerValueService;
import com.hjk.init.hems.hemsinterface.service.tianrui.HmYwJkwjjgService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;
import java.util.Objects;

/**
 * @Description:
 * @Project sync-questionnaire
 * @Copyright 2024 浙江禾连网络科技有限公司 All rights reserved.
 * @Author helian
 * @Date 2024/5/29 15:47
 * @Version V1.0
 */
@RestController("tianruiDangerValueController")
@RequestMapping("tianrui/dangerValue")
@Slf4j
public class DangerValueController {

    @Resource(name = "tianruiDangerValueServiceImpl")
    private DangerValueService dangerValueService;

    @Resource(name = "tianruiConclusionServiceImpl")
    private ConclusionService conclusionService;

    @Resource(name = "tianruiHmYwJkwjjgServiceImpl")
    private HmYwJkwjjgService HmYwJkwjjgService;

    /**
     * 初检打回分科
     * @param request
     * @return
     */
    @PostMapping("/initialInspectionRejection")
    @ResponseBody
    public ResultData<InitialInspectionRejectionResponse> initialInspectionRejection(@RequestBody @Valid InitialInspectionRejectionRequest request) {
        log.info("initialInspectionRejection InitialInspectionRejectionRequest:{}", request);
        InitialInspectionRejectionResponse response = dangerValueService.initialInspectionRejection(request);
        if (Objects.isNull(response) || response.getStatus() == 0 ) {
            return new ResultData<>(null, Objects.isNull(response) ? "" : response.getMessage(), false, 400);
        }
        return new ResultData<>(response);
    }

    /**
     * 危急值同步
     * @param request
     * @return
     */
    @PostMapping("/getAndSaveDangerValue")
    @ResponseBody
    public ResultData<Boolean> getAndSaveDangerValue(@Valid @RequestBody DangerValueRequest request) {
        log.info("getAndSaveDangerValue request:{}", request);
        boolean res = dangerValueService.getAndSaveDangerValue(request.getIdPatient(), request.getPatientThirdCode());
        return new ResultData<>(res, "", res, 400);
    }

    /**
     * 取消初检
     */
    @PostMapping("/cancelInitialInspection")
    @ResponseBody
    public ResultData<TianRuiApiResponse> cancelInitialInspection(@RequestBody @Valid CancelInitialInspectionRequest request) {
        log.info("cancelInitialInspection request:{}", request);
        TianRuiApiResponse tianRuiApiResponse = conclusionService.cancelInitialInspection(request,2);
        return new ResultData<>(400,tianRuiApiResponse, tianRuiApiResponse.getMessage(),tianRuiApiResponse.isSuccess());
    }

    /**
     * 取消终检
     */
    @PostMapping("/cancelFinalInspection")
    @ResponseBody
    public ResultData<TianRuiApiResponse> cancelFinalInspection(@RequestBody @Valid CancelInitialInspectionRequest request) {
        log.info("cancelInitialInspection request:{}", request);
        TianRuiApiResponse tianRuiApiResponse = conclusionService.cancelInitialInspection(request,3);
        return new ResultData<>(400,tianRuiApiResponse, tianRuiApiResponse.getMessage(),tianRuiApiResponse.isSuccess());
    }

    /**
     * 初检推送报告
     */
    @PostMapping("/pushReport")
    @ResponseBody
    public ResultData<TianRuiApiResponse> pushReport(@RequestBody @Valid List<TianRuiGeneralReport> request) {
        log.info("pushReport request:{}", request);
        TianRuiApiResponse tianRuiApiResponse = conclusionService.pushOneReport(request,1);
        return new ResultData<>(400,tianRuiApiResponse, tianRuiApiResponse.getMessage(),tianRuiApiResponse.isSuccess());
    }

    /**
     * 终检检推送报告
     */
    @PostMapping("/final/pushReport")
    @ResponseBody
    public ResultData<TianRuiApiResponse> pushReportFinal(@RequestBody @Valid List<TianRuiGeneralReport> request) {
        log.info("pushReport request:{}", new JSONObject(request));
        TianRuiApiResponse tianRuiApiResponse = conclusionService.pushOneReport(request,2);
        return new ResultData<>(400,tianRuiApiResponse, tianRuiApiResponse.getMessage(),tianRuiApiResponse.isSuccess());
    }


    /**
     * 测试推送报告参数
     */
    @PostMapping("/pushReport/test")
    @ResponseBody
    public ResultData<Boolean> pushReportTest(@RequestBody @Valid List<Integer> idPatients) {
        log.info("pushReport idPatients:{}", idPatients);
         conclusionService.generalConclusionSync(idPatients,1);
        return new ResultData<>(true);
    }


    /**
     * 拉取问卷数据
     */
    @PostMapping("/pullQuestionnaire")
    @ResponseBody
    public ResultData<Boolean> pullQuestionnaire(@RequestBody @Valid List<String> patientCodes) {
        log.info("pullQuestionnaire patientCodes:{}", patientCodes);
        HmYwJkwjjgService.executeSync(patientCodes);
        return new ResultData<>(true);
    }

    /**
     * 获取报告状态
     */
    @GetMapping("/getReportStatus")
    @ResponseBody
    public ResultData<ReportStatusInfoVO> getReportStatus(String patientCode) {
        log.info("getReportStatus patientCode:{}", patientCode);
        ReportStatusInfoVO reportStatusInfoVO = conclusionService.getReportStatus(patientCode);
        return new ResultData<>(400,reportStatusInfoVO, "获取报告状态成功",true);
    }

}
