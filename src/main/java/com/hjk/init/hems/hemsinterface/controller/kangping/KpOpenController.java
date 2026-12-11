package com.hjk.init.hems.hemsinterface.controller.kangping;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hjk.init.hems.hemsinterface.domain.bo.KangPingResponse;
import com.hjk.init.hems.hemsinterface.domain.bo.zhongke.KpPatientAuditInfo;
import com.hjk.init.hems.hemsinterface.service.shijitan.kangping.KpOpenService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@org.springframework.context.annotation.Profile({"shijitan", "shijitan-dev"})
@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('hl')")
@RequestMapping("/kangping/open/patient/exam")
@RequiredArgsConstructor
public class KpOpenController {
    private final ObjectMapper objectMapper;
    private final KpOpenService kpOpenService;

    @PostMapping("/resultstate/pull")
    public KangPingResponse<KpPatientAuditInfo> pullResultState(@RequestBody String body) {
        try {
            JsonNode request = objectMapper.readTree(body);
            String patientCode = request == null ? null : request.path("patientCode").textValue();
            return kpOpenService.selectStateByPatientCode(patientCode);
        } catch (IOException e) {
            return KangPingResponse.fail("请求体必须为有效 JSON");
        }
    }
}
