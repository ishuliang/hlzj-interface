package com.hjk.init.hems.hemsinterface.config.token;

import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.config.integration.SecurityRegistry;
import com.hjk.init.hems.hemsinterface.filter.token.TokenSecurityErrorHandler;
import com.hjk.init.hems.hemsinterface.service.token.IntegrationJwtCodec;
import com.hjk.init.hems.hemsinterface.service.token.RegisteredClientJwtConverter;
import com.hjk.init.hems.hemsinterface.controller.token.IntegrationTokenController;
import java.util.Collections;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.builders.WebSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(IntegrationSecurityProperties.class)
public class GlobalTokenSecurityConfiguration extends WebSecurityConfigurerAdapter {
    private final IntegrationSecurityProperties properties;
    private final ObjectProvider<IntegrationJwtCodec> codecs;
    private final ObjectProvider<SecurityRegistry> registries;

    public GlobalTokenSecurityConfiguration(IntegrationSecurityProperties properties,
            ObjectProvider<IntegrationJwtCodec> codecs, ObjectProvider<SecurityRegistry> registries) {
        this.properties = properties;
        this.codecs = codecs;
        this.registries = registries;
    }

    @Override
    public void configure(WebSecurity web) {
        if (!properties.isEnabled()) {
            web.ignoring().antMatchers("/**");
        }
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http.csrf().disable().formLogin().disable().httpBasic().disable().logout().disable()
                .requestCache().disable().sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS);
        if (!properties.isEnabled()) {
            http.authorizeRequests().anyRequest().permitAll();
            return;
        }
        AntPathRequestMatcher tokenEndpoint = new AntPathRequestMatcher(IntegrationTokenController.TOKEN_ENDPOINT, "POST");
        TokenSecurityErrorHandler errors = new TokenSecurityErrorHandler();
        http.exceptionHandling().authenticationEntryPoint(errors).accessDeniedHandler(errors);
        http.authorizeRequests().requestMatchers(tokenEndpoint).permitAll().anyRequest().authenticated();
        http.oauth2ResourceServer().authenticationEntryPoint(errors).accessDeniedHandler(errors)
                .bearerTokenResolver(request -> tokenEndpoint.matches(request) ? null : resolve(request))
                .jwt().decoder(codecs.getObject())
                .jwtAuthenticationConverter(new RegisteredClientJwtConverter(registries.getObject()));
    }

    private String resolve(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && (header.length() > 16384
                || Collections.list(request.getHeaders("Authorization")).size() != 1
                || !header.matches("Bearer [A-Za-z0-9._~+/-]+=*"))) {
            throw new OAuth2AuthenticationException(new OAuth2Error("invalid_token"));
        }
        return new DefaultBearerTokenResolver().resolve(request);
    }
}
