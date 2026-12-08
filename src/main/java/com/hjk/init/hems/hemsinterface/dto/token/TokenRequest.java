package com.hjk.init.hems.hemsinterface.dto.token;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TokenRequest {
    @JsonProperty("grant_type")
    @Schema(description = "授权类型，固定为 client_credentials", required = true, example = "client_credentials")
    private String grantType;

    @JsonProperty("client_id")
    @Schema(description = "已分配的客户端 ID", required = true, example = "your-client-id")
    private String clientId;

    @JsonProperty("client_secret")
    @Schema(description = "已分配的客户端密钥", required = true, example = "your-client-secret")
    private String clientSecret;
}
