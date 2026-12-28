package com.edgareldy.springsecuritytutorial.dto.auth;

import com.edgareldy.springsecuritytutorial.validation.password.PasswordsMatch;
import com.edgareldy.springsecuritytutorial.validation.password.ValidPassword;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload accepted by {@code POST /api/v1/auth/register}.
 * <p>
 * Created by edgar.muhamyangabo on 7/10/26
 * Author : edgar.muhamyangabo
 * Date : 7/10/26
 * Project : spring-security-tutorial
 */
@PasswordsMatch
public record RegisterRequest(

        @JsonProperty("first_name")
        @NotBlank(message = "First name must not be blank")
        @Size(max = 50, message = "First name must be at most 50 characters long")
        String firstName,

        @JsonProperty("last_name")
        @NotBlank(message = "Last name must not be blank")
        @Size(max = 100, message = "Last name must be at most 100 characters long")
        String lastName,

        @NotBlank(message = "Email must not be blank")
        @Email(message = "Email must be a valid email address")
        @Size(max = 100, message = "Email must be at most 100 characters long")
        String email,

        @NotBlank(message = "Password must not be blank")
        @ValidPassword
        String password,

        @JsonProperty("confirm_password")
        @NotBlank(message = "Password confirmation must not be blank")
        String confirmPassword
) {
}
