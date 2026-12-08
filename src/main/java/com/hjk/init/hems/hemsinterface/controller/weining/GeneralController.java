package com.hjk.init.hems.hemsinterface.controller.weining;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.alibaba.fastjson.JSONObject;
import com.hjk.init.hems.hemsinterface.domain.dto.common.CancelInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.RejectInitialInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;

import com.hjk.init.hems.hemsinterface.domain.vo.DangerValueRequestVO;
import com.hjk.init.hems.hemsinterface.domain.vo.RejectInspectionRequestVO;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.service.weining.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * @author zlp
 * @description
 * @since 2025/5/14
 */
@RestController("weiningGeneralController")
@RequestMapping("/weining/general")
@Slf4j
public class GeneralController {


    @Resource(name = "weiningDangerValueService")
    private DangerValueService dangerValueService;

    @Resource(name = "weiningReportDataService")
    private ReportDataService reportDataService;

    @Resource(name = "weiningExamDataService")
    private ExamDataService examDataService;

    /**
     * 获取体软危急值
     * @param requestVO
     * @return
     */
    @PostMapping("/getDangerValue")
    public ApiResponse getDangerValueByPatientId(@RequestBody DangerValueRequestVO requestVO) {
        //  ApiResponse.ok("接口未提供");
        return dangerValueService.getDangerValueByPatientId(requestVO);
    }

    /**
     * 体软初检打回分科
     * @param requestVO
     * @return
     */
    @PostMapping("rejectInitialInspection")
    public ApiResponse rejectInitialInspection(@RequestBody RejectInitialInspectionDTO requestVO) {
        log.info("体软初检打回分科请求：" + JSON.toJSONString(requestVO));
        return reportDataService.rejectInitialInspection(requestVO);
    }

    /**
     * 取消初检
     * @param
     * @return
     */
    @PostMapping("cancelFirstInspection")
    public ApiResponse cancelFirstInspection(@RequestBody CancelInspectionDTO dto) {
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
    @PostMapping("cancelFinalInspection")
    public ApiResponse cancelFinalInspection(@RequestBody CancelInspectionDTO dto) {
        if (StrUtil.isBlank(dto.getPatientCode())){
            throw new MyBusinessException(-1, "体检号不能为空");
        }
        return reportDataService.cancelFinalInspection(dto);

    }

    /**
     * 初检推送报告
     */
    @PostMapping("/pushInitialReport")
    public ApiResponse pushInitialReport(@RequestBody ReportPushDTO dto) {
        return reportDataService.pushInitialReport(dto);
    }

    /**
     * 终检推送报告
     * @param
     * @return
     */
    @PostMapping("/pushReport")
    public ApiResponse pushReport(@RequestBody ReportPushDTO dto) {
        return reportDataService.pushFinalReport(dto);
    }

    @PostMapping("open/final/inspection/reject")
    public ApiResponse rejectInspection(@RequestBody RejectInspectionRequestVO requestVO) {
        log.info("体软终检打回初检请求：" + JSON.toJSONString(requestVO));
        return reportDataService.rejectInspection(requestVO);
    }

    /**
     * 同步/修改危急值（转发至三方）
     */
    @PostMapping("/dangerValue/sync")
    public ApiResponse dangerValueSync(@RequestBody JSONObject dto) {
        log.info("同步/修改危急值请求：{}", dto);
        return dangerValueService.dangerValueSync(dto);
    }

    /**
     * 撤销危急值（转发至三方）
     */
    @PostMapping("/dangerValue/cancel")
    public ApiResponse dangerValueCancel(@RequestBody JSONObject dto) {
        log.info("撤销危急值请求：{}", dto);
        return dangerValueService.dangerValueCancel(dto);
    }

    /**
     * 查询危急值（转发至三方）
     */
    @PostMapping("/dangerValue/query")
    public ApiResponse dangerValueQuery(@RequestBody JSONObject dto) {
        log.info("查询危急值请求：{}", dto);
        return dangerValueService.dangerValueQuery(dto);
    }

    /**
     * 初审通过（转发至三方，接口文档19）
     */
    @PostMapping("/initial/review/pass")
    public ApiResponse initialReviewPass(@RequestBody JSONObject dto) {
        log.info("初审通过请求：{}", dto);
        return reportDataService.initialReviewPass(dto);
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
}
