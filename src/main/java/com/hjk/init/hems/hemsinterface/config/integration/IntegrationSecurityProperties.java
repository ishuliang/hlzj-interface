package com.hjk.init.hems.hemsinterface.config.integration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "integration-security")
public class IntegrationSecurityProperties {
    private boolean enabled;
    private String environment;
    private String dataSourceBean = "trDatasource";
    private TokenService tokenService = new TokenService();
    private CryptoDefaults cryptoDefaults = new CryptoDefaults();
    private Map<String, Partner> partners = new LinkedHashMap<>();
    private Map<String, NonceContext> nonceContexts = new LinkedHashMap<>();
    private List<IssuedClient> clients = new ArrayList<>();
    private List<Route> routes = new ArrayList<>();

    @Getter @Setter
    public static class TokenService {
        private long defaultExpiresInSeconds = 7200;
        private String expiresAtLocalTimeZone = "Asia/Shanghai";
        private String signingKey;
        private String issuer = "hems-interface";
        private String audience = "hems-integration";
        private int requestsPerMinute = 60;
    }

    @Getter @Setter
    public static class CryptoDefaults {
        private long allowedClockSkewSeconds = 300;
        private long replayRetentionSeconds = 660;
        private int maxPlaintextBytes = 10485760;
    }

    @Getter @Setter
    public static class Partner {
        private Direction inbound = new Direction();
        private Direction outbound = new Direction();
        private List<String> operations = new ArrayList<>();
    }

    @Getter @Setter
    public static class Direction {
        private String baseUrl;
        private Token token = new Token();
        private Crypto crypto = new Crypto();
        private int connectTimeoutMillis = 5000;
        private int readTimeoutMillis = 30000;
    }

    @Getter @Setter
    public static class Token {
        private boolean enabled;
        private String endpointUrl;
        private String clientId;
        private String clientSecret;
        private long refreshBeforeExpirySeconds = 60;
    }

    @Getter @Setter
    public static class IssuedClient {
        private List<String> permissions = new ArrayList<>();
        private String clientId;
        private String clientSecret;
        private boolean enabled = true;
    }

    @Getter @Setter
    public static class Crypto {
        private boolean enabled;
        private String keyHex;
        private String nonceContextRef;
        private Long allowedClockSkewSeconds;
        private Long replayRetentionSeconds;
        private Integer maxPlaintextBytes;
    }

    @Getter @Setter
    public static class NonceContext {
        private long localInstanceId;
        private List<Long> peerInstanceIds = new ArrayList<>();
        private String stateNamespace;
    }

    @Getter @Setter
    public static class Route {
        private String handler;
        private String partner;
        private String operation;
        private boolean crypto = true;
    }
}
