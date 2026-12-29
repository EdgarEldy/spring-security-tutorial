package com.edgareldy.springsecuritytutorial.dto.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/**
 * Exchanges a refresh token for a new pair of tokens.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
public record RefreshTokenRequest(

        @JsonProperty("refresh_token")
        @NotBlank(message = "Refresh token must not be blank")
        String refreshToken
) {
}
