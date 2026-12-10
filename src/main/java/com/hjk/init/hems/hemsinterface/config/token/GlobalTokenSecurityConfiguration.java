package com.hjk.init.hems.hemsinterface.config.token;

import com.hjk.init.hems.hemsinterface.filter.token.TokenSecurityErrorHandler;
import com.hjk.init.hems.hemsinterface.service.token.IntegrationJwtCodec;
import com.hjk.init.hems.hemsinterface.service.token.RegisteredClientJwtConverter;
import com.hjk.init.hems.hemsinterface.common.Constants;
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
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
@org.springframework.context.annotation.Profile({"shijitan", "shijitan-dev"})
@EnableWebSecurity
@EnableConfigurationProperties(TokenProperties.class)
public class GlobalTokenSecurityConfiguration extends WebSecurityConfigurerAdapter {
    private final TokenProperties properties;
    private final ObjectProvider<IntegrationJwtCodec> codecs;
    private final ObjectProvider<TokenRegistry> registries;

    public GlobalTokenSecurityConfiguration(TokenProperties properties,
            ObjectProvider<IntegrationJwtCodec> codecs, ObjectProvider<TokenRegistry> registries) {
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
        http.requestMatchers().antMatchers("/api/auth/token", "/api/token/test/**", "/api/crypto/test/**",
                "/HLOpenApi/**", "/kangping/test/**", "/kangping/sync/**", "/api/sqlserver/**", "/weining/general/**");
        http.csrf().disable().formLogin().disable().httpBasic().disable().logout().disable()
                .requestCache().disable().sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS);
        if (!properties.isEnabled()) {
            http.authorizeRequests().anyRequest().permitAll();
            return;
        }
        RequestMatcher tokenOptionalEndpoints = new OrRequestMatcher(
                new AntPathRequestMatcher(Constants.TOKEN_ENDPOINT, "POST"),
                new AntPathRequestMatcher(Constants.HJK, "POST"),
                new AntPathRequestMatcher(Constants.OPEN_SMS, "POST"),
                new AntPathRequestMatcher("/api/sqlserver/execute", "POST"));
        if (isMainExamTokenOptional()) {
            tokenOptionalEndpoints = new OrRequestMatcher(tokenOptionalEndpoints,
                    new AntPathRequestMatcher("/kangping/sync/pullReport/byPatientCode", "POST"),
                    new AntPathRequestMatcher("/kangping/sync/pullReport/byPatientCode", "GET"),
                    new AntPathRequestMatcher("/kangping/sync/pullReport/byTimeRange", "POST"),
                    new AntPathRequestMatcher("/kangping/sync/userDict/sync", "POST"),
                    new AntPathRequestMatcher("/kangping/sync/userDict/query", "POST"),
                    new AntPathRequestMatcher("/kangping/sync/userDict/syncMatched", "POST"),
                    new AntPathRequestMatcher("/kangping/test/queryReportNo", "POST"),
                    new AntPathRequestMatcher("/kangping/test/dataEntry", "POST"),
                    new AntPathRequestMatcher("/kangping/test/userInfo", "POST"),
                    new AntPathRequestMatcher("/api/crypto/test/main-exam", "POST"));
        }
        if (isThirdPartyTokenOptional()) {
            tokenOptionalEndpoints = new OrRequestMatcher(tokenOptionalEndpoints,
                    new AntPathRequestMatcher("/api/crypto/test/third-party", "POST"));
        }
        final RequestMatcher optional = tokenOptionalEndpoints;
        TokenSecurityErrorHandler errors = new TokenSecurityErrorHandler();
        http.exceptionHandling().authenticationEntryPoint(errors).accessDeniedHandler(errors);
        http.authorizeRequests().requestMatchers(optional).permitAll()
                .antMatchers("/weining/general/**").hasAuthority("hl")
                .anyRequest().authenticated();
        http.oauth2ResourceServer().authenticationEntryPoint(errors).accessDeniedHandler(errors)
                .bearerTokenResolver(request -> optional.matches(request) ? null : resolve(request))
                .jwt().decoder(codecs.getObject())
                .jwtAuthenticationConverter(new RegisteredClientJwtConverter(registries.getObject()));
    }

    public boolean isMainExamTokenOptional() {
        return !properties.getInbound().getMainExam().isRequired();
    }

    public boolean isThirdPartyTokenOptional() {
        return !properties.getInbound().getThirdParty().isRequired();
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
