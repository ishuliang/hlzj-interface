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
@ConfigurationProperties(prefix = "api-security")
public class IntegrationSecurityProperties {
    private boolean enabled;
    private String environment;
    private String dataSourceBean = "trDatasource";
    private CryptoDefaults cryptoDefaults = new CryptoDefaults();
    private Map<String, Partner> partners = new LinkedHashMap<>();
    private Map<String, NonceContext> nonceContexts = new LinkedHashMap<>();
    private List<Route> routes = new ArrayList<>();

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
        private boolean ignoreSslVerify;
        private Crypto crypto = new Crypto();
        private int connectTimeoutMillis = 5000;
        private int readTimeoutMillis = 30000;
    }

    @Getter @Setter
    public static class Crypto {
        private boolean enabled;
        /** 使用 96 位随机 nonce，不分配持久化计数器。 */
        private boolean randomNonce;
        /** 是否校验并记录已接收的 nonce；各对接方向可独立开关。 */
        private boolean replayProtectionEnabled = true;
        /** 是否检查 timestamp 的时间格式和有效时间窗。 */
        private boolean timestampValidationEnabled = true;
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
