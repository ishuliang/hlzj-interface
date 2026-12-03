package com.hjk.znzj.config;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@RunWith(SpringRunner.class)
@SpringBootTest(properties = {"api-docs.enabled=false", "api-token.enabled=false", "api-security.enabled=false"})
@AutoConfigureMockMvc
public class ApiDocumentationDisabledTest {
    @Autowired
    private MockMvc mvc;

    @Test
    public void hidesUiSchemasAndResourcesEvenWithoutTokenSecurity() throws Exception {
        for (String path : new String[]{"/doc.html", "/v3/api-docs", "/v3/api-docs/business",
                "/v3/api-docs/swagger-config", "/swagger-ui/index.html", "/webjars/js/app.js"}) {
            mvc.perform(get(path)).andExpect(status().isNotFound());
        }
    }
}
