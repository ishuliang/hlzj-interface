package com.hjk.init.hems.hemsinterface.controller.kangping;

import com.hjk.init.hems.hemsinterface.annotation.crypto.Sm4Envelope;
import com.hjk.init.hems.hemsinterface.annotation.integration.IntegrationInbound;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientCodeResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientCodeRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.QueryPatientExamDataRequest;
import com.hjk.init.hems.hemsinterface.domain.bo.PatientInfoDataResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.SyncUserDictRequestParam;
import com.hjk.init.hems.hemsinterface.domain.vo.UserDictRspVO;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.ExamDataService;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.MockCryptoService;
import com.fasterxml.jackson.databind.JsonNode;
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
@RestController("kangPingController")
@RequestMapping("/kangping/test")

@org.springframework.context.annotation.Profile({"shijitan", "shijitan-dev"})
public class KangPingController {
    private final ExamDataService examDataService;
    private final MockCryptoService mockCryptoService;

    public KangPingController(ExamDataService examDataService, MockCryptoService mockCryptoService) {
        this.examDataService = examDataService;
        this.mockCryptoService = mockCryptoService;
    }

    @IntegrationInbound(partner = "mainExam", operation = "mainExam.queryReportNo")
    @Sm4Envelope
    @PostMapping("/queryReportNo")
    @PreAuthorize("@globalTokenSecurityConfiguration.mainExamTokenOptional or hasAuthority('hl')")
    public KangPingResponse<List<PatientCodeResponse>> queryReportNo(@RequestBody QueryPatientCodeRequest request) {
        return examDataService.queryReportNo(request);
    }

    @IntegrationInbound(partner = "mainExam", operation = "mainExam.queryPatientExamResult")
    @Sm4Envelope
    @PostMapping("/dataEntry")
    @PreAuthorize("@globalTokenSecurityConfiguration.mainExamTokenOptional or hasAuthority('hl')")
    public KangPingResponse<PatientInfoDataResponse> importExamData(@RequestBody QueryPatientExamDataRequest request) {
        return examDataService.queryPatientExamResult(request);
    }

    @IntegrationInbound(partner = "mainExam", operation = "mainExam.queryUserInfo")
    @Sm4Envelope
    @PostMapping("/userInfo")
    @PreAuthorize("@globalTokenSecurityConfiguration.mainExamTokenOptional or hasAuthority('hl')")
    public KangPingResponse<UserDictRspVO> queryUserInfo(@Valid @RequestBody SyncUserDictRequestParam request) {
        return examDataService.queryUserInfo(request);
    }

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
