package com.hjk.init.hems.hemsinterface.controller.debug;

import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.init.hems.hemsinterface.annotation.crypto.Sm4Envelope;
import com.hjk.init.hems.hemsinterface.annotation.integration.IntegrationInbound;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Optional echo endpoints for exercising the integration security filter. */
@RestController
@RequestMapping("/api/crypto/test")
@ConditionalOnProperty(prefix = "api-security", name = {"enabled", "crypto-test-enabled"}, havingValue = "true")
public class CryptoTestController {
    @PostMapping("/main-exam")
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.latestQuestionnaire")
    @Sm4Envelope
    @PreAuthorize("@globalTokenSecurityConfiguration.mainExamTokenOptional or hasAuthority('mainExam.latestQuestionnaire')")
    public JsonNode mainExam(@RequestBody JsonNode body) {
        return body;
    }

    @PostMapping("/third-party")
    @IntegrationInbound(partner = "thirdParty", operation = "thirdParty.reportPreviewPatientId")
    @Sm4Envelope
    @PreAuthorize("@globalTokenSecurityConfiguration.thirdPartyTokenOptional or hasAuthority('thirdParty.reportPreviewPatientId')")
    public JsonNode thirdParty(@RequestBody JsonNode body) {
        return body;
    }
}
