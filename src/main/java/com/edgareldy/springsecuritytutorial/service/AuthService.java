package com.edgareldy.springsecuritytutorial.service;

import com.edgareldy.springsecuritytutorial.dto.auth.AuthResponse;
import com.edgareldy.springsecuritytutorial.dto.auth.LoginRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.RegisterRequest;
import com.edgareldy.springsecuritytutorial.dto.user.UserResponse;
import com.edgareldy.springsecuritytutorial.security.JwtService;

/**
 * Contract orchestrating the full authentication flow: registration,
 * account activation, login, logout, current-user profile, and password
 * reset. Delegates the actual work to {@link UserService},
 * {@link ActivationTokenService}, {@link PasswordResetTokenService},
 * {@link BlacklistedTokenService}, {@link EmailService}, and
 * {@link JwtService}; this interface is the only thing
 * {@code AuthController} depends on.
 * <p>
 * Created by edgar.muhamyangabo on 7/10/26
 * Author : edgar.muhamyangabo
 * Date : 7/10/26
 * Project : spring-security-tutorial
 */
public interface AuthService {

    UserResponse register(RegisterRequest request);

    void resendActivation(String email);

    void activateAccount(String email, String otp);

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(String refreshToken);

    void logout(String rawToken);

    UserResponse me();

    void forgotPassword(String email);

    void forgotPasswordWithOtp(String email);

    void verifyResetOtp(String email, String otp);

    void resetPassword(String token, String newPassword);

    void resetPasswordWithOtp(String email, String otp, String newPassword);
}
