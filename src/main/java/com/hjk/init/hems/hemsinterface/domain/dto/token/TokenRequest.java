package com.hjk.init.hems.hemsinterface.domain.dto.token;

import com.fasterxml.jackson.annotation.JsonProperty;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TokenRequest {
    @JsonProperty("grant_type")
    @NotBlank
    @Pattern(regexp = "client_credentials")
    private String grantType;

    @JsonProperty("client_id")
    @NotBlank
    @Size(max = 256)
    private String clientId;

    @JsonProperty("client_secret")
    @NotBlank
    @Size(max = 4096)
    private String clientSecret;
}
