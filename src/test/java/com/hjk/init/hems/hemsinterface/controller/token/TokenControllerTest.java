package com.hjk.init.hems.hemsinterface.controller.token;

import com.hjk.init.hems.hemsinterface.config.token.TokenProperties;
import com.hjk.init.hems.hemsinterface.config.token.TokenRegistry;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.domain.token.RegisteredClient;
import com.hjk.init.hems.hemsinterface.service.token.IntegrationJwtCodec;
import com.hjk.init.hems.hemsinterface.service.token.IntegrationTokenService;
import java.time.Clock;
import java.util.Collections;
import org.junit.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class TokenControllerTest {
    @Test
    public void invalidTokenRequestUsesStringErrorCode() throws Exception {
        TokenProperties properties = new TokenProperties();
        properties.getTokenService().setSigningKey("01234567890123456789012345678901");
        TokenProperties.IssuedClient client = new TokenProperties.IssuedClient();
        client.setClientId("test");
        client.setClientSecret("test-secret");
        client.setPermissions(Collections.singletonList("hl"));
        properties.setClients(Collections.singletonList(client));
        TokenRegistry registry = new TokenRegistry(properties);
        RegisteredClient registered = registry.clients().get("test");
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setPasswordEncoder(new BCryptPasswordEncoder());
        provider.setUserDetailsService(username -> User.withUsername(registered.getClientId())
                .password(registered.getEncodedSecret()).authorities("hl").build());
        AuthenticationManager manager = new ProviderManager(Collections.singletonList(provider));
        IntegrationSecurityProperties crypto = new IntegrationSecurityProperties();
        IntegrationTokenService tokens = new IntegrationTokenService(manager,
                new IntegrationJwtCodec(registry, crypto, Clock.systemUTC()), registry, Clock.systemUTC());
        MockMvc mvc = MockMvcBuilders.standaloneSetup(
                new TokenController(tokens, registry)).build();

        mvc.perform(post("/api/auth/token").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").isString())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
