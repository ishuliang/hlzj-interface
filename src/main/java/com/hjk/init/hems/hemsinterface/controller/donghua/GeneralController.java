package com.hjk.init.hems.hemsinterface.controller.donghua;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoRequest;
import com.hjk.init.hems.hemsinterface.domain.dto.common.CancelInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.RejectInitialInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;

import com.hjk.init.hems.hemsinterface.domain.vo.DangerValueRequestVO;
import com.hjk.init.hems.hemsinterface.domain.vo.RejectInspectionRequestVO;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.service.SysInterfaceLogService;
import com.hjk.init.hems.hemsinterface.service.donghua.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * @author zlp
 * @description
 * @since 2025/5/14
 */
@RestController("donghuaGeneralController")
@RequestMapping("/donghua/general")
@Slf4j
public class GeneralController {


    @Resource(name = "donghuaDangerValueService")
    private DangerValueService dangerValueService;

    @Resource(name = "donghuaReportDataService")
    private ReportDataService reportDataService;

    @Resource(name = "donghuaExamDataService")
    private ExamDataService examDataService;

    @Resource(name = "donghuaRp001Converter")
    private DonghuaRp001Converter donghuaRp001Converter;

    @Resource(name = "donghuaReceivePayloadFileStore")
    private DonghuaReceivePayloadFileStore donghuaReceivePayloadFileStore;

    @Resource
    private SysInterfaceLogService sysInterfaceLogService;

    /**
     * 获取体软危急值
     * @param requestVO
     * @return
     */
    @PostMapping("/getDangerValue")
    public ApiResponse getDangerValueByPatientId(@RequestBody DangerValueRequestVO requestVO) {
        return ApiResponse.ok("接口未提供");
        //ApiResponse responseVO = dangerValueService.getDangerValueByPatientId(requestVO);
        //return responseVO;
    }

    /**
     * 体软初检打回分科
     * @param requestVO
     * @return
     */
    @PostMapping("rejectInitialInspection")
    public ApiResponse rejectInitialInspection(@RequestBody RejectInitialInspectionDTO requestVO) {
        return ApiResponse.ok("接口未提供");
        // return reportDataService.rejectInitialInspection(requestVO);
    }

    /**
     * 取消初检
     * @param
     * @return
     */
    @PostMapping("cancelFirstInspection")
    public ApiResponse cancelFirstInspection(@RequestBody CancelInspectionDTO dto) {
        if (dto.getIdPatient() == null){
            throw new MyBusinessException(-1, "idPatient不能为空");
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
        if (dto.getIdPatient() == null){
            throw new MyBusinessException(-1, "idPatient不能为空");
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

    /**
     * 接收体软分科数据推送
     * <p>入参：RP001 的 ResultList JSON（<b>无外层嵌套</b>）；兼容历史包装格式 {ResultCode,ResultDesc,ResultList:{...}}。
     * 报文顶层可带可选 status（如 2=总检完成/3=总审完成）；未提供则按默认状态录入。</p>
     * <p>原始报文会保存到临时目录（定时清理），并在 sys_interface_log 记录一条日志：
     * sendParam = 报文文件的 HTTP 访问地址；解析成功记录体检号，失败则体检号为空。</p>
     */
    @PostMapping("receiveFenkeData")
    public ApiResponse receiveFenkeData(@RequestBody String bodyJson) {
        log.info("接收分科数据推送开始");
        JSONObject root = null;
        PatientInfoRequest patientInfoRequest = null;
        try {
            root = JSON.parseObject(bodyJson);
            if (root != null && !(root.get("ResultList") instanceof JSONArray)) {
                JSONObject resultList = donghuaRp001Converter.resolveResultList(root);
                patientInfoRequest = donghuaRp001Converter.convert(resultList);
            }
        } catch (Exception e) {
            log.error("接收分科数据推送解析异常", e);
        }
        String hpNo = patientInfoRequest == null ? null : patientInfoRequest.getPatientCode();

        // 1) 原始报文落盘（临时目录，定时清理），返回 HTTP 访问地址
        String fileUrl = donghuaReceivePayloadFileStore.save(bodyJson, hpNo);
        // 2) 记录到 sys_interface_log：sendParam = 文件HTTP访问地址；解析成功记录体检号，失败为空
        try {
            sysInterfaceLogService.insertLog(StrUtil.isBlank(hpNo) ? "" : hpNo, "",
                    "接收分科数据推送", fileUrl, null);
        } catch (Exception e) {
            log.error("接收分科数据推送写日志失败", e);
        }

        if (root == null) {
            return ApiResponse.fail("推送报文不能为空");
        }
        if (root.get("ResultList") instanceof JSONArray) {
            return ApiResponse.fail("ResultList 为数组，非 RP001 分科数据格式");
        }
        if (StrUtil.isBlank(hpNo)) {
            return ApiResponse.fail("分科数据转换失败或缺少 HPNo");
        }
        try {
            String status = root.getString("status");
            if (StrUtil.isNotBlank(status)) {
                patientInfoRequest.setStatus(status);
            }
            // 接收分科推送：检查完成时间一律取当前时间（不使用报文里的 checkDate）
            patientInfoRequest.setCheckFinishTime(DateUtil.now());
            examDataService.importPatientExamData(patientInfoRequest);
            log.info("接收分科数据推送成功, HPNo:{}, checkFinishTime:{}",
                    patientInfoRequest.getPatientCode(), patientInfoRequest.getCheckFinishTime());
            return ApiResponse.ok("接收成功");
        } catch (Exception e) {
            log.error("接收分科数据推送异常", e);
            return ApiResponse.fail("接收分科数据推送异常: " + e.getMessage());
        }
    }
}
