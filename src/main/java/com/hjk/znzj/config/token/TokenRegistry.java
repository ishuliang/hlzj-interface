package com.hjk.znzj.config.token;

import com.hjk.znzj.model.token.RegisteredClient;
import com.hjk.znzj.util.integration.SecretValues;
import com.hjk.znzj.util.integration.SecurityChecks;
import com.hjk.znzj.util.integration.StrictJson;
import java.util.Map;
import java.util.HashMap;
import java.util.Collections;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

public final class TokenRegistry {
    private final TokenProperties properties;
    private final Map<String, RegisteredClient> clients = new HashMap<>();
    private final PasswordEncoder passwords = new BCryptPasswordEncoder();

    public TokenRegistry(TokenProperties source) {
        properties = StrictJson.copy(source, TokenProperties.class);
        properties.getClients().forEach(this::registerClient);
    }

    private void registerClient(TokenProperties.IssuedClient settings) {
        // 校验分配的账号密码以及权限配置
        SecurityChecks.require(settings.getPermissions() != null && settings.getPermissions().stream().allMatch(
                permission -> permission != null && permission.matches("[A-Za-z][A-Za-z0-9_.:-]{0,199}")),
                "账号权限标识无效");
        SecurityChecks.require(settings.getClientId() != null && !settings.getClientId().trim().isEmpty(), "入站账号未配置");
        String secret = SecretValues.require(settings.getClientSecret());
        SecurityChecks.require(SecretValues.utf8(secret).length <= 72, "客户端凭证不能超过 72 个 UTF-8 字节");
        // 对密钥做 BCrypt 哈希处理
        String encodedSecret = passwords.encode(secret);
        // 放到内存RegisteredClient
        RegisteredClient client = new RegisteredClient(settings.getClientId(), settings.isEnabled(),
                encodedSecret, settings.getPermissions());
        SecurityChecks.require(clients.put(settings.getClientId(), client) == null, "入站 clientId 必须全局唯一");
    }

    public TokenProperties snapshot() {
        return StrictJson.copy(properties, TokenProperties.class);
    }

    public Map<String, RegisteredClient> clients() {
        return Collections.unmodifiableMap(clients);
    }
}
