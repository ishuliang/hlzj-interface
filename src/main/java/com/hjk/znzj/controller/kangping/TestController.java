package com.hjk.znzj.controller.kangping;

import com.hjk.znzj.domain.bo.PatientCodeResponse;
import com.hjk.znzj.domain.bo.QueryPatientCodeRequest;
import com.hjk.znzj.domain.bo.QueryPatientExamDataRequest;
import com.hjk.znzj.service.kangping.ExamDataService;
import com.hjk.znzj.service.kangping.MockCryptoService;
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
import org.springframework.web.bind.annotation.RestController;

@RestController("kangpingTestController")
@RequestMapping("/kangping/test")
@Tag(name = "康平体检接口")
public class TestController {
    private final ExamDataService examDataService;
    private final MockCryptoService mockCryptoService;

    public TestController(ExamDataService examDataService, MockCryptoService mockCryptoService) {
        this.examDataService = examDataService;
        this.mockCryptoService = mockCryptoService;
    }

    @Operation(summary = "查询体检报告编号", description = "需要 tr 权限")
    @PostMapping("/queryReportNo")
    @PreAuthorize("hasAuthority('tr')")
    public List<PatientCodeResponse> queryReportNo(@RequestBody QueryPatientCodeRequest request) {
        return examDataService.queryReportNo(request);
    }

    @Operation(summary = "拉取并录入体检数据", description = "需要 tr 权限；按指定分页拉取并录入主检库，沿用原接口的空响应")
    @PostMapping("/dataEntry")
    @PreAuthorize("hasAuthority('tr')")
    public void dataEntryWitParam(@RequestBody QueryPatientExamDataRequest queryPatientCodeRequest) {
        examDataService.dataEntry(queryPatientCodeRequest);
    }

    @Operation(summary = "生成三方 Mock 加密响应", description = "需要 tr 权限。请求体直接传完整业务结果 JSON，"
            + "返回可作为 Mock 响应体的 SM4-GCM 信封。使用当前三方出站密钥和响应方向 AAD；"
            + "当前响应防重放和时间检查均默认关闭，同一信封可重复使用。")
    @PostMapping(value = "/encryptMockResponse", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('tr')")
    public ResponseEntity<JsonNode> encryptMockResponse(@RequestBody JsonNode result) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(mockCryptoService.encryptResponse(result));
    }
}
