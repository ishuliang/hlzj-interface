package com.hjk.init.hems.hemsinterface.dto.token;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TokenRequest {
    @JsonProperty("grant_type")

    private String grantType;

    @JsonProperty("client_id")

    private String clientId;

    @JsonProperty("client_secret")

    private String clientSecret;
}
