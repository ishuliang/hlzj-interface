package com.hjk.init.hems.hemsinterface.config.integration;

import com.hjk.init.hems.hemsinterface.config.token.TokenProperties;

import com.hjk.init.hems.hemsinterface.client.integration.ApachePartnerTransport;
import com.hjk.init.hems.hemsinterface.client.integration.PartnerClientFactory;
import com.hjk.init.hems.hemsinterface.filter.integration.InboundBindings;
import com.hjk.init.hems.hemsinterface.filter.integration.IntegrationSecurityFilter;
import com.hjk.init.hems.hemsinterface.repository.crypto.JdbcSecurityStateStore;
import com.hjk.init.hems.hemsinterface.repository.crypto.SecurityStateStore;
import com.hjk.init.hems.hemsinterface.repository.crypto.RoutingSecurityStateStore;
import com.hjk.init.hems.hemsinterface.service.crypto.EnvelopeService;
import com.hjk.init.hems.hemsinterface.service.token.adapter.OutboundTokenAdapter;
import com.hjk.init.hems.hemsinterface.service.token.OutboundTokenProvider;
import com.hjk.init.hems.hemsinterface.task.crypto.SecurityReplayJanitor;
import com.hjk.init.hems.hemsinterface.util.crypto.Sm4GcmCipher;
import java.time.Clock;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@Configuration
@ConditionalOnProperty(name = "api-security.enabled", havingValue = "true")
@EnableConfigurationProperties({IntegrationSecurityProperties.class, TokenProperties.class})
public class IntegrationSecurityConfiguration {
    @Bean("integrationSecurityRegistry")
    public SecurityRegistry integrationSecurityRegistry(IntegrationSecurityProperties properties, TokenProperties tokens) {
        return new SecurityRegistry(properties, tokens);
    }

    @Bean("integrationSecurityStateStore")
    public SecurityStateStore integrationSecurityStateStore(SecurityRegistry registry, BeanFactory beans) {
        boolean persistentRequired = registry.snapshot().getPartners().values().stream()
                .anyMatch(partner -> requiresPersistentState(partner.getInbound().getCrypto())
                        || requiresPersistentState(partner.getOutbound().getCrypto()));
        SecurityStateStore persistent = persistentRequired
                ? new JdbcSecurityStateStore(beans.getBean(registry.snapshot().getDataSourceBean(), DataSource.class)) : null;
        return new RoutingSecurityStateStore(persistent);
    }

    @Bean("integrationSecurityEnvelopeService")
    public EnvelopeService integrationSecurityEnvelopeService(SecurityRegistry registry, SecurityStateStore state) {
        return new EnvelopeService(usesCrypto(registry) ? new Sm4GcmCipher() : null, state, Clock.systemUTC());
    }

    @Bean(name = "integrationSecurityReplayJanitor", destroyMethod = "close")
    public SecurityReplayJanitor integrationSecurityReplayJanitor(SecurityStateStore state) {
        return new SecurityReplayJanitor(state);
    }

    @Bean("integrationSecurityInboundBindings")
    public InboundBindings integrationSecurityInboundBindings(SecurityRegistry registry,
            @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings) {
        return new InboundBindings(registry, mappings);
    }

    @Bean("integrationSecurityFilterRegistration")
    public FilterRegistrationBean<IntegrationSecurityFilter> integrationSecurityFilterRegistration(
            @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings,
            InboundBindings bindings, EnvelopeService envelopes) {
        FilterRegistrationBean<IntegrationSecurityFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new IntegrationSecurityFilter(mappings, bindings, envelopes));
        registration.setName("integrationSecurityFilter");
        registration.setOrder(Ordered.LOWEST_PRECEDENCE - 10);
        registration.setAsyncSupported(true);
        return registration;
    }

    @Bean(name = "integrationSecurityTransport", destroyMethod = "close")
    public ApachePartnerTransport integrationSecurityTransport() {
        return new ApachePartnerTransport();
    }

    @Bean("integrationSecurityOutboundTokens")
    public OutboundTokenProvider integrationSecurityOutboundTokens(ApachePartnerTransport transport,
            org.springframework.beans.factory.ListableBeanFactory beans) {
        return new OutboundTokenProvider(transport, Clock.systemUTC(), beans.getBeansOfType(OutboundTokenAdapter.class));
    }

    @Bean("integrationSecurityPartnerClients")
    public PartnerClientFactory integrationSecurityPartnerClients(SecurityRegistry registry, OutboundTokenProvider tokens,
                                                                  EnvelopeService envelopes, ApachePartnerTransport transport) {
        return new PartnerClientFactory(registry, tokens, envelopes, transport);
    }

    private boolean usesCrypto(SecurityRegistry registry) {
        return registry.snapshot().getPartners().values().stream()
                .anyMatch(partner -> partner.getInbound().getCrypto().isEnabled() || partner.getOutbound().getCrypto().isEnabled());
    }

    private boolean requiresPersistentState(IntegrationSecurityProperties.Crypto crypto) {
        return crypto.isEnabled() && !crypto.isRandomNonce();
    }
}
