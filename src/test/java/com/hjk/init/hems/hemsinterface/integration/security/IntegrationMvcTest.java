package com.hjk.init.hems.hemsinterface.integration.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.hjk.init.hems.hemsinterface.annotation.crypto.Sm4Envelope;
import com.hjk.init.hems.hemsinterface.annotation.integration.IntegrationInbound;
import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.domain.bo.integration.DirectionPolicy;
import com.hjk.init.hems.hemsinterface.filter.integration.InboundBindings;
import com.hjk.init.hems.hemsinterface.filter.integration.IntegrationSecurityFilter;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

public class IntegrationMvcTest {
    @Test
    public void accountPermissionsControlMethodsAndRemainOptionalWhenSecurityIsOff() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        FixtureController controller = new FixtureController();
        try (Harness harness = new Harness(support, controller)) {
            assertThat(harness.mvc.perform(post("/restricted").header("Authorization", "Bearer " + support.token("mainExam")))
                    .andReturn().getResponse().getStatus()).isEqualTo(200);
            assertThat(harness.mvc.perform(post("/restricted").header("Authorization", "Bearer " + support.token("thirdParty")))
                    .andReturn().getResponse().getStatus()).isEqualTo(403);
            assertThat(controller.calls.get()).isEqualTo(1);
            DirectionPolicy policy = support.registry.policy("mainExam", true);
            byte[] body = support.envelopes.encrypt(support.peer(policy), SecretValues.utf8("{}"));
            assertThat(harness.mvc.perform(post("/restricted-encrypted").contentType("application/json").content(body)
                    .header("Authorization", "Bearer " + support.token("thirdParty")))
                    .andReturn().getResponse().getStatus()).isEqualTo(403);
            assertThat(controller.calls.get()).isEqualTo(1);
        }
        support.properties.setEnabled(false);
        try (Harness harness = new Harness(support, controller)) {
            assertThat(harness.mvc.perform(post("/restricted")).andReturn().getResponse().getStatus()).isEqualTo(200);
        }
        support.properties.setEnabled(true);
        support.properties.getClients().get(1).setPermissions(Collections.singletonList("mainExam.query"));
        support.registry = new SecurityRegistry(support.properties);
        try (Harness harness = new Harness(support, controller)) {
            assertThat(harness.mvc.perform(post("/restricted").header("Authorization", "Bearer " + support.token("thirdParty")))
                    .andReturn().getResponse().getStatus()).isEqualTo(200);
        }
    }

    @Test
    public void globalSwitchProtectsUnmarkedAndUnknownPathsButExemptsOnlyTokenPost() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        try (Harness harness = new Harness(support, new FixtureController())) {
            assertThat(harness.mvc.perform(post("/plain").contentType("application/json").content("{}"))
                    .andReturn().getResponse().getStatus()).isEqualTo(401);
            assertThat(harness.mvc.perform(post("/unknown")).andReturn().getResponse().getStatus()).isEqualTo(401);
            assertThat(harness.mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                    .get("/api/auth/token")).andReturn().getResponse().getStatus()).isEqualTo(401);
            assertThat(harness.mvc.perform(post("/api/auth/token").contentType("application/json")
                    .header("Authorization", "invalid-ignored-on-token-endpoint")
                    .content("{\"grant_type\":\"client_credentials\",\"client_id\":\"mainExam-client\",\"client_secret\":\"mainExam-in-secret\"}"))
                    .andReturn().getResponse().getStatus()).isEqualTo(200);
        }
        support.properties.setEnabled(false);
        try (Harness harness = new Harness(support, new FixtureController())) {
            assertThat(harness.mvc.perform(post("/plain").contentType("application/json").content("{}"))
                    .andReturn().getResponse().getStatus()).isEqualTo(200);
        }
    }

    @Test
    public void handlerResolutionFailureCannotFallBackToUnprotectedExecution() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        FixtureController controller = new FixtureController();
        try (Harness harness = new Harness(support, controller)) {
            RequestMappingHandlerMapping broken = new RequestMappingHandlerMapping() {
                @Override
                protected org.springframework.web.method.HandlerMethod getHandlerInternal(javax.servlet.http.HttpServletRequest request) {
                    throw new IllegalStateException("mapping failure");
                }
            };
            MockMvc guarded = MockMvcBuilders.webAppContextSetup(harness.context).addFilters(new IntegrationSecurityFilter(
                    broken, harness.bindings, support.envelopes)).build();
            assertThat(guarded.perform(post("/mainExam").contentType("application/json").content("{}"))
                    .andReturn().getResponse().getStatus()).isEqualTo(503);
            assertThat(controller.calls.get()).isEqualTo(0);
        }
    }

    @Test
    public void globallyAuthenticatesBothPartnersRegardlessOfLegacyInboundFlags() throws Exception {
        for (String partner : new String[]{"mainExam", "thirdParty"}) {
            for (int mode = 0; mode < 4; mode++) {
                SecurityTestSupport support = new SecurityTestSupport();
                IntegrationSecurityProperties.Direction direction = support.properties.getPartners().get(partner).getInbound();
                direction.getToken().setEnabled((mode & 1) != 0);
                direction.getCrypto().setEnabled((mode & 2) != 0);
                support.registry = new SecurityRegistry(support.properties);
                FixtureController controller = new FixtureController();
                try (Harness harness = new Harness(support, controller)) {
                    String path = "/" + partner;
                    DirectionPolicy policy = support.registry.policy(partner, true);
                    byte[] body = SecretValues.utf8("{\"value\":\"中文\"}");
                    if ((mode & 2) != 0) {
                        body = support.envelopes.encrypt(support.peer(policy), body);
                    }
                    org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request = post(path)
                            .contentType("application/json").content(body);
                    request.header("Authorization", "Bearer " + support.token(partner));
                    MvcResult result = harness.mvc.perform(request).andReturn();
                    assertThat(result.getResponse().getStatus()).isEqualTo(200);
                    byte[] returned = result.getResponse().getContentAsByteArray();
                    if ((mode & 2) != 0) {
                        returned = support.envelopes.decrypt(support.peer(policy), returned);
                    }
                    assertThat(StrictJson.read(returned).path("value").asText()).isEqualTo("中文");
                    assertThat(controller.calls.get()).isEqualTo(1);
                    String opposite = partner.equals("mainExam") ? "thirdParty" : "mainExam";
                    assertThat(support.registry.policy(opposite, true).isTokenEnabled()).isTrue();
                    assertThat(support.registry.policy(opposite, false).isCryptoEnabled()).isTrue();
                }
            }
        }
    }

    @Test
    public void rejectsAnonymousAndPlaintextBeforeExecutingBusiness() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        FixtureController controller = new FixtureController();
        try (Harness harness = new Harness(support, controller)) {
            assertThat(harness.mvc.perform(post("/mainExam").contentType("application/json").content("{}"))
                    .andReturn().getResponse().getStatus()).isEqualTo(401);
            assertThat(harness.mvc.perform(post("/mainExam").contentType("application/json").content("{}")
                    .header("Authorization", "Bearer " + support.token("thirdParty")))
                    .andReturn().getResponse().getStatus()).isEqualTo(400);
            assertThat(harness.mvc.perform(post("/mainExam").contentType("application/json").content("{}")
                    .header("Authorization", "Bearer " + support.token("mainExam")))
                    .andReturn().getResponse().getStatus()).isEqualTo(400);
            assertThat(controller.calls.get()).isEqualTo(0);
        }
    }

    @Test
    public void encryptsBusinessExceptionsAndAuthenticatesUnmarkedEndpoints() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        FixtureController controller = new FixtureController();
        try (Harness harness = new Harness(support, controller)) {
            DirectionPolicy policy = support.registry.policy("mainExam", true);
            byte[] request = support.envelopes.encrypt(support.peer(policy), SecretValues.utf8("{\"fail\":true}"));
            MvcResult result = harness.mvc.perform(post("/mainExam").contentType("application/json").content(request)
                    .header("Authorization", "Bearer " + support.token("mainExam"))).andReturn();
            assertThat(result.getResponse().getStatus()).isEqualTo(500);
            JsonNode decrypted = StrictJson.read(support.envelopes.decrypt(support.peer(policy), result.getResponse().getContentAsByteArray()));
            assertThat(decrypted.path("code").asInt()).isEqualTo(500);
            assertThat(harness.mvc.perform(post("/plain").contentType("application/json").content("{}")
                    .header("Authorization", "Bearer " + support.token("mainExam")))
                    .andReturn().getResponse().getContentAsString()).isEqualTo("{}");
        }
    }

    @Test
    public void resolvesControllerInheritanceOverridesAndCapabilityOnlyMarkers() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        try (Harness harness = new Harness(support, new MainInherited(), new ThirdInherited())) {
            RequestMappingHandlerMapping mappings = harness.context.getBean(RequestMappingHandlerMapping.class);
            InboundBindings bindings = harness.bindings;
            mappings.getHandlerMethods().values().forEach(handler -> {
                InboundBindings.Binding binding = bindings.get(handler);
                if (binding != null) {
                    if (handler.getBeanType() == MainInherited.class) {
                        assertThat(binding.getPolicy().getPartner()).isEqualTo("mainExam");
                    } else {
                        assertThat(binding.getPolicy().getPartner()).isEqualTo("thirdParty");
                    }
                }
            });
            assertThat(harness.mvc.perform(post("/main-inherited/echo").contentType("application/json").content("{}")
                    .header("Authorization", "Bearer " + support.token("thirdParty")))
                    .andReturn().getResponse().getStatus()).isEqualTo(200);
        }
        try (Harness harness = new Harness(support, new CapabilityController())) {
            assertThat(harness.mvc.perform(post("/token-only").contentType("application/json").content("{}")
                    .header("Authorization", "Bearer " + support.token("mainExam")))
                    .andReturn().getResponse().getContentAsString()).isEqualTo("{}");
            DirectionPolicy policy = support.registry.policy("thirdParty", true);
            byte[] body = support.envelopes.encrypt(support.peer(policy), SecretValues.utf8("{}"));
            assertThat(harness.mvc.perform(post("/crypto-only").contentType("application/json").content(body)
                    .header("Authorization", "Bearer " + support.token("thirdParty")))
                    .andReturn().getResponse().getStatus()).isEqualTo(200);
        }
    }

    @Test
    public void explicitExistingMethodBindingsWorkAndMissingMetadataFailsStartup() throws Exception {
        SecurityTestSupport support = new SecurityTestSupport();
        IntegrationSecurityProperties.Route route = new IntegrationSecurityProperties.Route();
        route.setHandler(FixtureController.class.getName() + "#plain");
        route.setPartner("thirdParty");
        route.setOperation("thirdParty.query");
        support.properties.setRoutes(Collections.singletonList(route));
        support.registry = new SecurityRegistry(support.properties);
        try (Harness harness = new Harness(support, new FixtureController())) {
            assertThat(harness.mvc.perform(post("/plain").contentType("application/json").content("{}"))
                    .andReturn().getResponse().getStatus()).isEqualTo(401);
        }
        assertThatThrownBy(() -> new Harness(support, new UnboundController())).isInstanceOf(IllegalArgumentException.class);
    }

    @Configuration @EnableWebMvc
    @org.springframework.context.annotation.Import({com.hjk.init.hems.hemsinterface.config.token.GlobalTokenSecurityConfiguration.class,
            com.hjk.init.hems.hemsinterface.config.token.IntegrationMethodSecurityConfiguration.class})
    public static class WebConfiguration { }

    static final class Harness implements AutoCloseable {
        final AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext();
        final MockMvc mvc;
        final InboundBindings bindings;
        final javax.validation.ValidatorFactory validation = javax.validation.Validation.buildDefaultValidatorFactory();

        Harness(SecurityTestSupport support, Object... controllers) {
            context.setServletContext(new MockServletContext());
            context.getEnvironment().getPropertySources().addFirst(
                    new org.springframework.core.env.MapPropertySource("security", Collections.singletonMap(
                            "integration-security.enabled", support.properties.isEnabled())));
            context.register(WebConfiguration.class);
            context.addBeanFactoryPostProcessor(factory -> {
                factory.registerSingleton("integrationSecurityRegistry", support.registry);
                factory.registerSingleton("integrationTokenJwtCodec", support.codec(SecurityTestSupport.CLOCK));
                if (support.properties.isEnabled()) {
                    factory.registerSingleton("integrationSecurityTokenController",
                            new com.hjk.init.hems.hemsinterface.controller.token.IntegrationTokenController(
                                    support.tokens(SecurityTestSupport.CLOCK), validation.getValidator(),
                                    support.registry, SecurityTestSupport.CLOCK));
                }
                for (int index = 0; index < controllers.length; index++) {
                    Object controller = controllers[index];
                    org.springframework.beans.factory.support.RootBeanDefinition definition =
                            new org.springframework.beans.factory.support.RootBeanDefinition(controller.getClass());
                    definition.setInstanceSupplier(() -> controller);
                    ((org.springframework.beans.factory.support.BeanDefinitionRegistry) factory)
                            .registerBeanDefinition("fixtureController" + index, definition);
                }
            });
            context.refresh();
            RequestMappingHandlerMapping mapping = context.getBean(RequestMappingHandlerMapping.class);
            bindings = new InboundBindings(support.registry, mapping);
            try {
                bindings.afterSingletonsInstantiated();
            } catch (RuntimeException failure) {
                context.close();
                throw failure;
            }
            mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(
                    context.getBean("springSecurityFilterChain", javax.servlet.Filter.class),
                    new IntegrationSecurityFilter(mapping, bindings, support.envelopes)).build();
        }

        @Override public void close() {
            context.close();
            validation.close();
        }
    }

    @RestController
    public static class FixtureController {
        final AtomicInteger calls = new AtomicInteger();
        @PostMapping("/restricted")
        @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('mainExam.query')")
        public JsonNode restricted() { calls.incrementAndGet(); return StrictJson.read(SecretValues.utf8("{}")); }
        @PostMapping("/restricted-encrypted")
        @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('mainExam.query')")
        @IntegrationInbound(partner = "mainExam", operation = "mainExam.query") @Sm4Envelope
        public JsonNode restrictedEncrypted(@RequestBody JsonNode body) { calls.incrementAndGet(); return body; }
        @PostMapping("/mainExam") @IntegrationInbound(partner = "mainExam", operation = "mainExam.query")
        @Sm4Envelope
        public JsonNode main(@RequestBody JsonNode body) { return invoke(body); }
        @PostMapping("/thirdParty") @IntegrationInbound(partner = "thirdParty", operation = "thirdParty.query")
        @Sm4Envelope
        public JsonNode third(@RequestBody JsonNode body) { return invoke(body); }
        @PostMapping("/plain")
        public JsonNode plain(@RequestBody JsonNode body) { return body; }
        private JsonNode invoke(JsonNode body) {
            calls.incrementAndGet();
            if (body.path("fail").asBoolean()) { throw new IllegalStateException("sensitive-details-not-logged"); }
            return body;
        }
    }

    public static class Inherited {
        @PostMapping("/echo") public JsonNode echo(@RequestBody JsonNode body) { return body; }
    }
    @RestController @RequestMapping("/main-inherited")
    @IntegrationInbound(partner = "mainExam", operation = "mainExam.query")
    public static class MainInherited extends Inherited { }
    @RestController @RequestMapping("/third-inherited")
    @IntegrationInbound(partner = "thirdParty", operation = "thirdParty.query")
    public static class ThirdInherited extends Inherited { }

    @RestController
    public static class CapabilityController {
        @PostMapping("/token-only") @IntegrationInbound(partner = "mainExam", operation = "mainExam.query")
        public JsonNode token(@RequestBody JsonNode body) { return body; }
        @PostMapping("/crypto-only") @IntegrationInbound(partner = "thirdParty", operation = "thirdParty.query") @Sm4Envelope
        public JsonNode crypto(@RequestBody JsonNode body) { return body; }
    }
    @RestController @Sm4Envelope
    public static class UnboundController {
        @PostMapping("/bad") public JsonNode bad(@RequestBody JsonNode body) { return body; }
    }
}
