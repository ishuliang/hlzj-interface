package com.hjk.init.hems.hemsinterface.controller.tianfangda;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateBatchResultDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateParam;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.ConclusionUpdateResultDTO;
import com.hjk.init.hems.hemsinterface.domain.bo.tianfangda.QualityControlRequestParam;
import com.hjk.init.hems.hemsinterface.domain.dto.common.CancelInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.RejectInitialInspectionDTO;
import com.hjk.init.hems.hemsinterface.domain.dto.common.ReportPushDTO;

import com.hjk.init.hems.hemsinterface.domain.vo.DangerValueRequestVO;
import com.hjk.init.hems.hemsinterface.domain.vo.RejectInspectionRequestVO;
import com.hjk.init.hems.hemsinterface.domain.tr.SysInterfaceLog;
import com.hjk.init.hems.hemsinterface.exceptions.MyBusinessException;
import com.hjk.init.hems.hemsinterface.service.SysInterfaceLogService;
import com.hjk.init.hems.hemsinterface.service.tianfangda.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2025/5/14
 */
@RestController("tianfangdaGeneralController")
@RequestMapping("/tianfangda/general")
@Slf4j
public class GeneralController {


    @Resource(name = "tianfangdaDangerValueService")
    private DangerValueService dangerValueService;

    @Resource(name = "tianfangdaReportDataService")
    private ReportDataService reportDataService;

    @Resource(name = "tianfangdaExamDataService")
    private ExamDataService examDataService;

    @Resource(name = "tianfangdaQualityControlService")
    private QualityControlService qualityControlService;

    @Resource(name = "tianfangdaQcDataService")
    private QcDataService qcDataService;

    @Resource(name = "tianfangdaDictDataService")
    private DictDataService dictDataService;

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
     * 推送质控数据：接收外部调用，按体检号 + 科室查询质控数据并推送三方
     *
     * @param param 体检号 + 科室ID
     * @return 推送是否成功
     */
    @PostMapping("/pushQualityControlData")
    public ApiResponse pushQualityControlData(@RequestBody QualityControlRequestParam param) {
        log.info("质控数据推送请求：" + JSON.toJSONString(param));
        return qualityControlService.pushQualityControlData(param.getPatientCode(), param.getIdDepart());
    }

    /**
     * 接收主检质控回传并转发三方：数据完全由调用方输入，接口内不查库，只做转发
     *
     * @param requestBody 调用方原始报文（原样转发）
     * @return 转发是否成功
     */
    @PostMapping("/receiveQcData")
    public ApiResponse receiveQcData(@RequestBody String requestBody) {
        log.info("接收主检质控回传，报文长度：{}", requestBody == null ? 0 : requestBody.length());
        return qcDataService.forwardQcData(requestBody);
    }

    /**
     * 体软推送结论词条变更：更新主检结论字典的结论名与建议
     * <p>
     * 匹配优先级（名称优先）：旧结论名 → 新结论名 → 三方结论编码（兜底，可空）；均未命中默认不新增（allowInsert=true 才新增）。
     * 名称/建议/解释均无变化时不写库（action=SKIPPED）。
     * <p>
     * 每次调用（含参数校验失败）都会在 sys_interface_log 记录一条日志：
     * interface_name=updateConclusion、send_param=入参、return_msg=出参、is_state=1成功/3失败。
     *
     * @param param   更新参数（conclusionName 必填；conclusionCode 不传时按旧结论名/新结论名匹配）
     * @param request 用于取接口地址写入日志
     * @return 处理结果（action=UPDATED/SKIPPED/NOT_FOUND/INSERTED）
     */
    @PostMapping("/updateConclusion")
    public ApiResponse updateConclusion(@RequestBody ConclusionUpdateParam param, HttpServletRequest request) {
        String requestJson = JSON.toJSONString(param);
        log.info("结论更新请求：{}", requestJson);
        ApiResponse response;
        if (param == null || StrUtil.isBlank(param.getConclusionName())) {
            response = ApiResponse.fail("conclusionName（结论名）不能为空");
        } else {
            try {
                ConclusionUpdateResultDTO result = dictDataService.updateConclusionDict(param);
                if (ConclusionUpdateResultDTO.ACTION_NOT_FOUND.equals(result.getAction())) {
                    response = ApiResponse.builder().code(500).message(result.getMessage()).data(result).build();
                } else {
                    response = ApiResponse.ok(result.getMessage(), result);
                }
            } catch (MyBusinessException e) {
                response = ApiResponse.fail(e.getMsg());
            } catch (Exception e) {
                log.error("结论更新失败，参数：{}", requestJson, e);
                response = ApiResponse.fail("结论更新失败：" + e.getMessage());
            }
        }
        return writeInterfaceLog("updateConclusion", "天方达 结论更新（结论名+建议）", request, requestJson, response);
    }

    /**
     * 体软批量推送结论词条变更：逐条更新，单条失败不影响其他条
     * <p>
     * 每次调用都会在 sys_interface_log 记录一条日志（入参/出参、成功失败）。
     *
     * @param params  更新参数集合
     * @param request 用于取接口地址写入日志
     * @return 批量处理结果（含逐条明细与统计）
     */
    @PostMapping("/updateConclusion/batch")
    public ApiResponse updateConclusionBatch(@RequestBody List<ConclusionUpdateParam> params, HttpServletRequest request) {
        String requestJson = JSON.toJSONString(params);
        log.info("结论批量更新请求，条数：{}", params == null ? 0 : params.size());
        ApiResponse response;
        if (params == null || params.isEmpty()) {
            response = ApiResponse.fail("入参不能为空");
        } else {
            try {
                ConclusionUpdateBatchResultDTO result = dictDataService.updateConclusionDictBatch(params);
                if (result.getFailed() > 0 && result.getFailed() == result.getTotal()) {
                    response = ApiResponse.builder().code(500).message(result.summary()).data(result).build();
                } else {
                    response = ApiResponse.ok(result.summary(), result);
                }
            } catch (Exception e) {
                log.error("结论批量更新失败", e);
                response = ApiResponse.fail("结论批量更新失败：" + e.getMessage());
            }
        }
        return writeInterfaceLog("updateConclusionBatch", "天方达 结论批量更新（结论名+建议）",
                request, requestJson, response);
    }

    /**
     * 结论更新接口调用日志写入 sys_interface_log
     * <p>
     * 字段口径与项目内其它入站接口一致：send_param=入参、return_msg=出参、
     * interface_name=方法名、interface_desc=中文业务描述、third_url=接口地址、is_state=1成功/3失败。
     * 写日志失败只打印错误，不影响接口返回。
     *
     * @param interfaceName 方法名
     * @param interfaceDesc 中文业务描述
     * @param request       HTTP 请求（取接口地址）
     * @param sendParam     入参 JSON
     * @param response      接口出参
     * @return 原样返回 response
     */
    private ApiResponse writeInterfaceLog(String interfaceName, String interfaceDesc, HttpServletRequest request,
                                          String sendParam, ApiResponse response) {
        try {
            boolean success = response != null && Integer.valueOf(200).equals(response.getCode());
            SysInterfaceLog interfaceLog = new SysInterfaceLog();
            interfaceLog.setInterfaceName(interfaceName);
            interfaceLog.setInterfaceDesc(interfaceDesc);
            interfaceLog.setThirdUrl(request == null ? null : request.getRequestURI());
            interfaceLog.setSendParam(limitLogLength(sendParam));
            interfaceLog.setReturnMsg(limitLogLength(response == null ? null : JSON.toJSONString(response)));
            interfaceLog.setIsState(success ? 1 : 3);
            if (!success && response != null) {
                interfaceLog.setErrorMsg(response.getMessage());
            }
            interfaceLog.setCreateTime(new Date());
            interfaceLog.setEndTime(new Date());
            sysInterfaceLogService.insertLogEntity(interfaceLog);
        } catch (Exception e) {
            log.error("结论更新接口写入 sys_interface_log 失败，interfaceName:{}", interfaceName, e);
        }
        return response;
    }

    /**
     * 日志字段长度保护：mediumtext 最大 16MB，这里按 6 万字符截断，避免单次超大批量写爆日志表
     */
    private String limitLogLength(String content) {
        int maxLength = 60000;
        if (content != null && content.length() > maxLength) {
            return content.substring(0, maxLength) + "...(truncated)";
        }
        return content;
    }
}
