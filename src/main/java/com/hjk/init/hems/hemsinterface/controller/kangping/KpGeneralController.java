package com.hjk.init.hems.hemsinterface.controller.kangping;

import cn.hutool.json.JSONUtil;
import com.hjk.init.hems.hemsinterface.annotation.crypto.Sm4Envelope;
import com.hjk.init.hems.hemsinterface.annotation.integration.IntegrationInbound;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.dto.common.KpCancelInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.KpReportPushDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.RejectInitialInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.vo.KpDangerValueRequestVO;
import com.hjk.init.hems.hemsinterface.domain.vo.KpRejectInspectionRequestVO;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.KpDangerValueService;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.KpGeneralExamDataService;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.KpReportDataService;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * @author zlp
 * @description
 * @since 2025/5/14
 */
@RestController
@org.springframework.context.annotation.Profile({"shijitan", "shijitan-dev"})
@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('hl')")
@RequestMapping("/weining/general")
@Slf4j
public class KpGeneralController {


    @Resource
    private KpDangerValueService dangerValueService;

    @Resource
    private KpReportDataService reportDataService;

    @Resource
    private KpGeneralExamDataService examDataService;

    /**
     * 获取体软危急值
     * @param requestVO
     * @return
     */
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.getDangerValue")
    @Sm4Envelope
    @PostMapping("/getDangerValue")
    public ApiResponse getDangerValueByPatientId(@RequestBody KpDangerValueRequestVO requestVO) {
        log.info("获取体软危急值：{}", JSONUtil.toJsonStr(requestVO));
        return dangerValueService.getDangerValueByPatientId(requestVO);
    }

    /**
     * 体软初检打回分科-同步主检状态
     * @param requestVO
     * @return
     */
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.rejectInitialInspection")
    @Sm4Envelope
    @PostMapping("/rejectInitialInspection")
    public KangPingResponse rejectInitialInspection(@RequestBody RejectInitialInspectionDTO requestVO) {
        log.info("体软初检打回分科请求：" + JSON.toJSONString(requestVO));
        return reportDataService.rejectInitialInspection(requestVO);
    }

    /**
     * 取消初检
     * @param
     * @return
     */
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.cancelFirstInspection")
    @Sm4Envelope
    @PostMapping("cancelFirstInspection")
    public ApiResponse cancelFirstInspection(@RequestBody KpCancelInspectionDTO dto) {
        log.info("取消初检：{}", JSONUtil.toJsonStr(dto));
        if (StrUtil.isBlank(dto.getPatientCode())){
            throw new MyBusinessException(-1, "体检号不能为空");
        }
        return reportDataService.cancelFirstInspection(dto);
    }

    /**
     * 取消终检
     * @param
     * @return
     */
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.cancelFinalInspection")
    @Sm4Envelope
    @PostMapping("cancelFinalInspection")
    public ApiResponse cancelFinalInspection(@RequestBody KpCancelInspectionDTO dto) {
        log.info("取消终检：{}", JSONUtil.toJsonStr(dto));
        if (StrUtil.isBlank(dto.getPatientCode())){
            throw new MyBusinessException(-1, "体检号不能为空");
        }
        return reportDataService.cancelFinalInspection(dto);

    }

    /**
     * 初检推送报告
     */
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.pushInitialReport")
    @Sm4Envelope
    @PostMapping("/pushInitialReport")
    public ApiResponse pushInitialReport(@RequestBody KpReportPushDTO dto) {
        log.info("初检推送报告：{}", JSONUtil.toJsonStr(dto));
        return reportDataService.pushInitialReport(dto);
    }

    /**
     * 终检推送报告
     * @param
     * @return
     */
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.pushReport")
    @Sm4Envelope
    @PostMapping("/pushReport")
    public ApiResponse pushReport(@RequestBody KpReportPushDTO dto) {
        log.info("终检推送报告：{}", JSONUtil.toJsonStr(dto));
        return reportDataService.pushFinalReport(dto);
    }

    @IntegrationInbound(partner = "mainExam", operation = "mainExam.rejectFinalInspection")
    @Sm4Envelope
    @PostMapping("open/final/inspection/reject")
    public ApiResponse rejectInspection(@RequestBody KpRejectInspectionRequestVO requestVO) {
        log.info("体软终检打回初检请求：" + JSON.toJSONString(requestVO));
        return reportDataService.rejectInspection(requestVO);
    }

    /**
     * 同步/修改危急值（转发至三方）
     */
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.syncDangerValue")
    @Sm4Envelope
    @PostMapping("/dangerValue/sync")
    public ApiResponse dangerValueSync(@RequestBody JSONObject dto) {
        log.info("同步/修改危急值请求：{}", dto);
        return dangerValueService.dangerValueSync(dto);
    }

    /**
     * 撤销危急值（转发至三方）
     */
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.cancelDangerValue")
    @Sm4Envelope
    @PostMapping("/dangerValue/cancel")
    public ApiResponse dangerValueCancel(@RequestBody JSONObject dto) {
        log.info("撤销危急值请求：{}", dto);
        return dangerValueService.dangerValueCancel(dto);
    }

    /**
     * 查询危急值（转发至三方）
     */
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.queryDangerValue")
    @Sm4Envelope
    @PostMapping("/dangerValue/query")
    public ApiResponse dangerValueQuery(@RequestBody JSONObject dto) {
        log.info("查询危急值请求：{}", dto);
        return dangerValueService.dangerValueQuery(dto);
    }

    /**
     * 初审通过（转发至三方，接口文档19）
     */
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.initialReviewPass")
    @Sm4Envelope
    @PostMapping("/initial/review/pass")
    public ApiResponse initialReviewPass(@RequestBody JSONObject dto) {
        log.info("初审通过请求：{}", dto);
        return reportDataService.initialReviewPass(dto);
    }

    @IntegrationInbound(partner = "mainExam", operation = "mainExam.syncReport")
    @Sm4Envelope
    @PostMapping("sync/report")
    public ApiResponse<Boolean> syncExamReportEncrypted(@RequestBody JSONObject request) {
        String patientCode = request.getString("patientCode");
        if (StrUtil.isBlank(patientCode)) {
            throw new MyBusinessException(-1, "体检号不能为空");
        }
        return syncExamReport(patientCode);
    }

    @GetMapping("sync/report")
    @ResponseBody
    public ApiResponse<Boolean> syncExamReport(@RequestParam("patientCode") String patientCode) {
        log.info("同步患者检查报告数据,patientCode:{}", patientCode);
        try {
            examDataService.syncGeneralReport(patientCode);
        }catch (Exception e){
            log.info("同步患者检查报告数据失败", e);
            return ApiResponse.fail("同步失败" + e.getMessage());
        }

        return ApiResponse.ok("成功");
    }
    @ExceptionHandler(MyBusinessException.class)
    public ApiResponse<?> businessFailure(MyBusinessException failure) {
        return ApiResponse.builder().code(failure.getCode()).message(failure.getMessage()).build();
    }
}
