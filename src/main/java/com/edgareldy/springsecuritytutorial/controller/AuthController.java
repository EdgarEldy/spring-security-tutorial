package com.edgareldy.springsecuritytutorial.controller;

import com.edgareldy.springsecuritytutorial.dto.auth.RefreshTokenRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.ResendActivationRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.ActivateAccountRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.AuthResponse;
import com.edgareldy.springsecuritytutorial.dto.auth.ForgotPasswordRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.LoginRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.RegisterRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.ResetPasswordRequest;
import com.edgareldy.springsecuritytutorial.dto.common.ApiResponse;
import com.edgareldy.springsecuritytutorial.dto.user.UserResponse;
import com.edgareldy.springsecuritytutorial.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing the authentication flow: registration, account
 * activation, login, logout, current-user profile, and password reset.
 * Delegates every operation to {@link AuthService}; no business logic lives
 * here.
 * <p>
 * Created by edgar.muhamyangabo on 7/10/26
 * Author : edgar.muhamyangabo
 * Date : 7/10/26
 * Project : spring-security-tutorial
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthService authService;

    @PostMapping("/register")
    @SecurityRequirements
    @Operation(summary = "Register a new account")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(ApiResponse.success(authService.register(request), "Account registered successfully"));
    }

    @PostMapping("/activate-account")
    @SecurityRequirements
    @Operation(summary = "Activate an account with the emailed code")
    public ResponseEntity<ApiResponse<Void>> activateAccount(@Valid @RequestBody ActivateAccountRequest request) {
        authService.activateAccount(request.email(), request.otp());
        return ResponseEntity.ok(ApiResponse.success(null, "Account activated successfully"));
    }

    @PostMapping("/resend-activation")
    @SecurityRequirements
    @Operation(summary = "Send a new activation code")
    public ResponseEntity<ApiResponse<Void>> resendActivation(@Valid @RequestBody ResendActivationRequest request) {
        authService.resendActivation(request.email());
        return ResponseEntity.ok(ApiResponse.success(null, "If the account awaits activation, a new code has been sent"));
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Authenticate and obtain a JWT")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success(authService.login(request), "Login successful"));
    }

    @PostMapping("/refresh-token")
    @SecurityRequirements
    @Operation(summary = "Exchange a refresh token for a new pair of tokens")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(ApiResponse.success(authService.refresh(request.refreshToken()), "Token refreshed"));
    }

    @PostMapping("/logout")
    @Operation(summary = "Blacklist the current JWT and revoke the refresh tokens")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request) {
        authService.logout(extractToken(request));
        return ResponseEntity.ok(ApiResponse.success(null, "Logout successful"));
    }

    @GetMapping("/me")
    @Operation(summary = "Get the authenticated user's profile")
    public ResponseEntity<ApiResponse<UserResponse>> me() {
        return ResponseEntity.ok(ApiResponse.success(authService.me(), "Current user retrieved successfully"));
    }

    @PostMapping("/forgot-password")
    @SecurityRequirements
    @Operation(summary = "Request a password reset email")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request.email());
        return ResponseEntity.ok(ApiResponse.success(null, "If the account exists, a reset email has been sent"));
    }

    @PostMapping("/reset-password")
    @SecurityRequirements
    @Operation(summary = "Reset the password using the token emailed on request")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request.token(), request.newPassword());
        return ResponseEntity.ok(ApiResponse.success(null, "Password reset successfully"));
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        return header.substring(BEARER_PREFIX.length());
    }
}
