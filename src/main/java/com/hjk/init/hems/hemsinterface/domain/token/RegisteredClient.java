package com.hjk.init.hems.hemsinterface.domain.token;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.Getter;

/**
 * 专门用于内存中存放token分配的账号密码以及权限
 */
@Getter
public final class RegisteredClient {
    private final List<String> permissions;
    private final String clientId;
    private final boolean enabled;
    private final String encodedSecret;

    public RegisteredClient(String clientId, boolean enabled, String encodedSecret, List<String> permissions) {
        this.permissions = Collections.unmodifiableList(new ArrayList<>(permissions));
        this.clientId = clientId;
        this.enabled = enabled;
        this.encodedSecret = encodedSecret;
    }
}
