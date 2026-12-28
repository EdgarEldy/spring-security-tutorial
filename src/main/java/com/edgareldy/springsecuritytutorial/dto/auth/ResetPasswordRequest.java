package com.edgareldy.springsecuritytutorial.dto.auth;

import com.edgareldy.springsecuritytutorial.validation.password.PasswordsMatch;
import com.edgareldy.springsecuritytutorial.validation.password.ValidPassword;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/**
 * Payload accepted by {@code POST /api/v1/auth/reset-password}.
 * <p>
 * Created by edgar.muhamyangabo on 7/10/26
 * Author : edgar.muhamyangabo
 * Date : 7/10/26
 * Project : spring-security-tutorial
 */
@PasswordsMatch(passwordField = "newPassword")
public record ResetPasswordRequest(

        @NotBlank(message = "Token must not be blank")
        String token,

        @JsonProperty("new_password")
        @NotBlank(message = "New password must not be blank")
        @ValidPassword
        String newPassword,

        @JsonProperty("confirm_password")
        @NotBlank(message = "Password confirmation must not be blank")
        String confirmPassword
) {
}
