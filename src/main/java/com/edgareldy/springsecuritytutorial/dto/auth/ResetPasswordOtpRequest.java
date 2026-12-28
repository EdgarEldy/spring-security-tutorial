package com.edgareldy.springsecuritytutorial.dto.auth;

import com.edgareldy.springsecuritytutorial.validation.password.PasswordsMatch;
import com.edgareldy.springsecuritytutorial.validation.password.ValidPassword;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Chooses a new password with a reset code.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@PasswordsMatch(passwordField = "newPassword")
public record ResetPasswordOtpRequest(

        @NotBlank(message = "Email must not be blank")
        @Email(message = "Email must be a valid email address")
        String email,

        @NotBlank(message = "Code must not be blank")
        String otp,

        @JsonProperty("new_password")
        @NotBlank(message = "New password must not be blank")
        @ValidPassword
        String newPassword,

        @JsonProperty("confirm_password")
        @NotBlank(message = "Password confirmation must not be blank")
        String confirmPassword
) {
}
