package com.hjk.znzj.config;

import com.hjk.znzj.common.Constants;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.GroupedOpenApi;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


/** OpenAPI 3 文档生成与 Knife4j 页面配置，兼容 Spring Boot 2。 */
@Configuration
public class ApiDocumentationConfiguration implements WebMvcConfigurer {
    private static final String[] DOCUMENTATION_PATHS = {
            "/doc.html", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**",
            "/v3/api-docs.yaml", "/webjars/**"
    };

    @Value("${api-docs.enabled:true}")
    private boolean enabled;

    @Bean
    public OpenAPI businessOpenApi() {
        return new OpenAPI().info(new Info().title("智能主检接口文档").version("1.0.0")
                .description("统一业务入口按 BusinessMethod 区分请求模型。需要鉴权的接口请在 Authorize 中填写 Token。"))
                .components(new Components().addSecuritySchemes("BearerToken", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }

    @Bean
    public GroupedOpenApi businessApiDocumentation() {
        return GroupedOpenApi.builder().group("business").displayName("业务接口")
                .packagesToScan("com.hjk.znzj.controller")
                .pathsToExclude("/api/token/test/**", "/api/crypto/test/**")
                .addOpenApiCustomiser(openApi -> openApi.getPaths().forEach((path, item) -> {
                    if (!Constants.TOKEN_ENDPOINT.equals(path) && !Constants.HJK.equals(path)
                            && !Constants.OPEN_SMS.equals(path)) {
                        item.readOperations().forEach(operation ->
                                operation.addSecurityItem(new SecurityRequirement().addList("BearerToken")));
                    }
                })).build();
    }

    /** 仅放行文档相关 GET 请求，业务接口仍沿用原鉴权规则。 */
    public static RequestMatcher documentationRequests() {
        return new OrRequestMatcher(Stream.of(DOCUMENTATION_PATHS)
                .map(path -> (RequestMatcher) new AntPathRequestMatcher(path, "GET"))
                .collect(Collectors.toList()));
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if (!enabled) {
                    response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    return false;
                }
                return true;
            }
        }).addPathPatterns(DOCUMENTATION_PATHS);
    }
}
