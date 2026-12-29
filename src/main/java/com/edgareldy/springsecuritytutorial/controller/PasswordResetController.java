package com.edgareldy.springsecuritytutorial.controller;

import com.edgareldy.springsecuritytutorial.dto.auth.ForgotPasswordRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.ResetPasswordOtpRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.VerifyOtpRequest;
import com.edgareldy.springsecuritytutorial.dto.common.ApiResponse;
import com.edgareldy.springsecuritytutorial.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Password reset with a numeric code, for clients that cannot open a link.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@RestController
@RequestMapping("/api/v1/password-reset")
@RequiredArgsConstructor
public class PasswordResetController {

    private final AuthService authService;

    @PostMapping("/mobile")
    @SecurityRequirements
    @Operation(summary = "Email a password reset code")
    public ResponseEntity<ApiResponse<Void>> sendCode(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPasswordWithOtp(request.email());
        return ResponseEntity.ok(ApiResponse.success(null, "If the account exists, a code has been sent"));
    }

    @PostMapping("/verify-otp")
    @SecurityRequirements
    @Operation(summary = "Check a reset code")
    public ResponseEntity<ApiResponse<Void>> verifyCode(@Valid @RequestBody VerifyOtpRequest request) {
        authService.verifyResetOtp(request.email(), request.otp());
        return ResponseEntity.ok(ApiResponse.success(null, "Code is valid"));
    }

    @PostMapping("/confirm-otp")
    @SecurityRequirements
    @Operation(summary = "Choose a new password with a reset code")
    public ResponseEntity<ApiResponse<Void>> confirm(@Valid @RequestBody ResetPasswordOtpRequest request) {
        authService.resetPasswordWithOtp(request.email(), request.otp(), request.newPassword());
        return ResponseEntity.ok(ApiResponse.success(null, "Password reset successfully"));
    }
}
