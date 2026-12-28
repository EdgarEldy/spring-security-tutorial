package com.edgareldy.springsecuritytutorial.dto.auth;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response returned by {@code POST /api/v1/auth/login} on success.
 * <p>
 * Created by edgar.muhamyangabo on 7/10/26
 * Author : edgar.muhamyangabo
 * Date : 7/10/26
 * Project : spring-security-tutorial
 */
public record AuthResponse(
        String token,
        @JsonProperty("token_type") String tokenType,
        @JsonProperty("refresh_token") String refreshToken,
        @JsonProperty("expires_in") long expiresIn
) {
}
