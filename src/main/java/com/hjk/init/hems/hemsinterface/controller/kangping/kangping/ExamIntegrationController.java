package com.hjk.init.hems.hemsinterface.controller.kangping.kangping;

import com.hjk.init.hems.hemsinterface.annotation.crypto.Sm4Envelope;
import com.hjk.init.hems.hemsinterface.annotation.integration.IntegrationInbound;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientCodeRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientExamDataRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoDataResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.ThirdApiResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.SyncUserDictRequestParam;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictRspVO;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.ExamDataService;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.MockCryptoService;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import javax.validation.Valid;

/**
 * 主检与体软之间的体检业务入口；保留历史 URL 兼容现有调用方。
 */
@RestController("examIntegrationController")
@RequestMapping("/kangping/test")
@Tag(name = "康平体检接口")
@org.springframework.context.annotation.Profile({"shijitan", "shijitan-dev"})
public class ExamIntegrationController {
    private final ExamDataService examDataService;
    private final MockCryptoService mockCryptoService;

    public ExamIntegrationController(ExamDataService examDataService, MockCryptoService mockCryptoService) {
        this.examDataService = examDataService;
        this.mockCryptoService = mockCryptoService;
    }

    @Operation(summary = "查询体检报告编号", description = "主检调用，需要 hl 权限；启用主检入站加密时，请求和响应均使用 SM4-GCM 信封")
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.queryReportNo")
    @Sm4Envelope
    @PostMapping("/queryReportNo")
    @PreAuthorize("@globalTokenSecurityConfiguration.mainExamTokenOptional or hasAuthority('hl')")
    public List<PatientCodeResponse> queryReportNo(@RequestBody QueryPatientCodeRequest request) {
        return examDataService.queryReportNo(request);
    }

    @Operation(summary = "查询体检数据", description = "智能主检调用，需要 hl 权限；按分页和筛选条件查询体软，"
            + "返回完整 code/message/rsp 结果；启用主检入站加密时，请求和响应均使用 SM4-GCM 信封。")
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.queryPatientExamResult")
    @Sm4Envelope
    @PostMapping("/dataEntry")
    @PreAuthorize("@globalTokenSecurityConfiguration.mainExamTokenOptional or hasAuthority('hl')")
    public ThirdApiResponse<PatientInfoDataResponse> importExamData(@RequestBody QueryPatientExamDataRequest request) {
        return examDataService.queryPatientExamResult(request);
    }

    @Operation(summary = "查询体软人员信息", description = "主检调用，按分页读取体软用户字典；启用主检入站加密时，请求和响应均使用 SM4-GCM 信封。")
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.queryUserInfo")
    @Sm4Envelope
    @PostMapping("/userInfo")
    @PreAuthorize("@globalTokenSecurityConfiguration.mainExamTokenOptional or hasAuthority('hl')")
    public ThirdApiResponse<UserDictRspVO> queryUserInfo(@Valid @RequestBody SyncUserDictRequestParam request) {
        return examDataService.queryUserInfo(request);
    }

    @Operation(summary = "生成 Mock 加密信封", description = "请求体为业务明文 JSON；partner 默认 mainExam。"
            + "direction 默认 request，使用入站密钥生成请求信封；response 使用出站密钥生成响应信封。")
    @PostMapping(value = "/encryptMockEnvelope", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('tr')")
    public ResponseEntity<JsonNode> encryptMockEnvelope(
            @RequestParam(defaultValue = "mainExam") String partner,
            @RequestParam(defaultValue = "request") String direction, @RequestBody JsonNode body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(mockCryptoService.encrypt(partner, direction, body));
    }

}
