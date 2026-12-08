package com.hjk.init.hems.hemsinterface.domain.integration;

import com.hjk.init.hems.hemsinterface.config.token.TokenProperties;

import com.hjk.init.hems.hemsinterface.config.integration.IntegrationSecurityProperties;
import com.hjk.init.hems.hemsinterface.util.integration.SecretValues;
import com.hjk.init.hems.hemsinterface.util.integration.SecurityChecks;
import com.hjk.init.hems.hemsinterface.util.integration.StrictJson;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;

@Getter
public final class DirectionPolicy {
    private final String partner;
    private final boolean inbound;
    private final boolean tokenEnabled;
    private final TokenProperties.Token tokenSettings;
    private final boolean cryptoEnabled;
    private final boolean randomNonce;
    private final boolean replayProtectionEnabled;
    private final boolean timestampValidationEnabled;
    private final byte[] key;
    private final String keyNamespace;
    private final String stateNamespace;
    private final long localInstanceId;
    private final Set<Long> peerInstanceIds;
    private final long clockSkewMillis;
    private final long replayRetentionMillis;
    private final int maxPlaintextBytes;
    private final IntegrationSecurityProperties.Direction settings;

    public DirectionPolicy(String partner, boolean inbound, IntegrationSecurityProperties.Direction settings,
                    IntegrationSecurityProperties properties, TokenProperties.Token tokenSettings) {
        this.partner = partner;
        this.inbound = inbound;
        this.settings = settings;
        this.tokenSettings = StrictJson.copy(tokenSettings, TokenProperties.Token.class);
        tokenEnabled = tokenSettings.isEnabled();
        cryptoEnabled = settings.getCrypto().isEnabled();
        IntegrationSecurityProperties.Crypto crypto = settings.getCrypto();
        randomNonce = crypto.isRandomNonce();
        replayProtectionEnabled = crypto.isReplayProtectionEnabled();
        timestampValidationEnabled = crypto.isTimestampValidationEnabled();
        IntegrationSecurityProperties.CryptoDefaults defaults = properties.getCryptoDefaults();
        clockSkewMillis = 1000L * (crypto.getAllowedClockSkewSeconds() == null
                ? defaults.getAllowedClockSkewSeconds() : crypto.getAllowedClockSkewSeconds());
        replayRetentionMillis = 1000L * (crypto.getReplayRetentionSeconds() == null
                ? defaults.getReplayRetentionSeconds() : crypto.getReplayRetentionSeconds());
        maxPlaintextBytes = crypto.getMaxPlaintextBytes() == null
                ? defaults.getMaxPlaintextBytes() : crypto.getMaxPlaintextBytes();
        SecurityChecks.require(clockSkewMillis >= 0 && clockSkewMillis <= 86400000L, "时间窗无效");
        SecurityChecks.require(replayRetentionMillis >= 2 * clockSkewMillis + 60000L, "重放保留时间不足");
        SecurityChecks.require(maxPlaintextBytes > 0 && maxPlaintextBytes <= 104857600, "报文上限无效");
        key = cryptoEnabled ? SecretValues.hex(SecretValues.require(crypto.getKeyHex())) : null;
        keyNamespace = cryptoEnabled ? properties.getEnvironment() + ":" + SecretValues.fingerprint(key) : null;
        IntegrationSecurityProperties.NonceContext context = randomNonce ? null
                : properties.getNonceContexts().get(crypto.getNonceContextRef());
        SecurityChecks.require(!cryptoEnabled || randomNonce || context != null, "nonce 上下文不存在");
        localInstanceId = context == null ? 0 : context.getLocalInstanceId();
        // 随机模式按环境和密钥指纹隔离内存防重放记录，无需外部上下文。
        stateNamespace = randomNonce ? "random" : context == null ? null : context.getStateNamespace();
        peerInstanceIds = context == null ? Collections.emptySet()
                : Collections.unmodifiableSet(new HashSet<>(context.getPeerInstanceIds()));
        if (cryptoEnabled) {
            if (!randomNonce) {
                SecurityChecks.require(validInstance(localInstanceId) && !peerInstanceIds.isEmpty(), "实例范围未配置");
                SecurityChecks.require(!peerInstanceIds.contains(localInstanceId), "本方与对方实例范围冲突");
                SecurityChecks.require(peerInstanceIds.stream().allMatch(DirectionPolicy::validInstance), "对方实例编号无效");
            }
            SecurityChecks.require(stateNamespace != null && stateNamespace.matches("[A-Za-z0-9_.-]{1,100}"), "持久化命名空间无效");
        }
    }

    public TokenProperties.Token getTokenSettings() {
        return StrictJson.copy(tokenSettings, TokenProperties.Token.class);
    }

    public byte[] getKey() {
        return key == null ? null : key.clone();
    }

    public IntegrationSecurityProperties.Direction getSettings() {
        return StrictJson.copy(settings, IntegrationSecurityProperties.Direction.class);
    }

    public int maxEnvelopeBytes() {
        return (maxPlaintextBytes + 2) / 3 * 4 + 1024;
    }

    private static boolean validInstance(long instance) {
        return instance >= 0 && instance <= 0xffffffffL;
    }

}
