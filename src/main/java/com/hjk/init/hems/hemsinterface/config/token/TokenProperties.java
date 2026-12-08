package com.hjk.init.hems.hemsinterface.config.token;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "api-token")
public class TokenProperties {
    private boolean enabled;
    private Inbound inbound = new Inbound();

    @Getter @Setter
    public static class Inbound {
        private InboundToken mainExam = new InboundToken();
        private InboundToken thirdParty = new InboundToken();
    }

    @Getter @Setter
    public static class InboundToken {
        private boolean required = true;
    }

    private boolean testTokensEnabled = false;
    private TokenService tokenService = new TokenService();
    private List<IssuedClient> clients = new ArrayList<>();
    private Map<String, Token> outbound = new LinkedHashMap<>();

    @Getter @Setter
    public static class TokenService {
        /** 调试用永久 Token 开关；开启后新签发的 JWT 不包含 exp。 */
        private boolean neverExpire = false;
        private long defaultExpiresInSeconds = 7200;
        private String expiresAtLocalTimeZone = "Asia/Shanghai";
        private String signingKey;
        private String issuer = "hems-interface";
        private String audience = "hems-integration";
        // 一个ip一分钟最多请求次数
        private int requestsPerMinute = 60;
    }

    @Getter @Setter
    public static class Token {
        private boolean enabled;
        /** 非空时直接使用固定 Bearer Token，不调用 Token 接口。 */
        private String fixedToken;
        private String endpointUrl;
        private String clientId;
        private String clientSecret;
        private long refreshBeforeExpirySeconds = 60;
    }

    @Getter @Setter
    public static class IssuedClient {
        /** 固定测试 Token，仅 test-tokens-enabled 开启时生效。 */
        private String testToken;
        private List<String> permissions = new ArrayList<>();
        private String clientId;
        private String clientSecret;
        private boolean enabled = true;
    }

}
