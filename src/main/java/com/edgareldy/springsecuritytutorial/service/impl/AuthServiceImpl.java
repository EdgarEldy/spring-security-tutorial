package com.edgareldy.springsecuritytutorial.service.impl;

import java.util.Optional;
import com.edgareldy.springsecuritytutorial.service.RefreshTokenService;
import com.edgareldy.springsecuritytutorial.exception.InvalidTokenException;
import com.edgareldy.springsecuritytutorial.dto.auth.AuthResponse;
import com.edgareldy.springsecuritytutorial.dto.auth.LoginRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.RegisterRequest;
import com.edgareldy.springsecuritytutorial.dto.user.UserRequest;
import com.edgareldy.springsecuritytutorial.dto.user.UserResponse;
import com.edgareldy.springsecuritytutorial.entity.User;
import com.edgareldy.springsecuritytutorial.exception.ResourceNotFoundException;
import com.edgareldy.springsecuritytutorial.repository.UserRepository;
import com.edgareldy.springsecuritytutorial.service.ActivationTokenService;
import com.edgareldy.springsecuritytutorial.service.AuthService;
import com.edgareldy.springsecuritytutorial.service.BlacklistedTokenService;
import com.edgareldy.springsecuritytutorial.service.EmailService;
import com.edgareldy.springsecuritytutorial.service.PasswordResetTokenService;
import com.edgareldy.springsecuritytutorial.service.UserService;
import com.edgareldy.springsecuritytutorial.security.JwtService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default {@link AuthService} implementation. Orchestrates
 * {@link UserService}, {@link ActivationTokenService},
 * {@link PasswordResetTokenService}, {@link BlacklistedTokenService},
 * {@link EmailService}, and {@link JwtService}; also reads
 * {@link UserRepository} directly where an actual {@link User} entity is
 * needed (the token/email services take entities, while
 * {@link UserService} only ever returns DTOs).
 * <p>
 * Created by edgar.muhamyangabo on 7/10/26
 * Author : edgar.muhamyangabo
 * Date : 7/10/26
 * Project : spring-security-tutorial
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserService userService;
    private final UserRepository userRepository;
    private final ActivationTokenService activationTokenService;
    private final PasswordResetTokenService passwordResetTokenService;
    private final BlacklistedTokenService blacklistedTokenService;
    private final RefreshTokenService refreshTokenService;
    private final EmailService emailService;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Override
    @Transactional
    public UserResponse register(RegisterRequest request) {
        UserResponse created = userService.createUser(
                new UserRequest(request.firstName(), request.lastName(), request.email(), request.password()));
        sendActivationCode(getUserOrThrow(created.email()));
        return created;
    }

    // The public endpoints below answer the same way whether or not the account
    // exists, so they cannot be used to find out who is registered.
    @Override
    @Transactional
    public void resendActivation(String email) {
        userRepository.findByEmailIgnoreCase(email)
                .filter(user -> !user.isEnabled() && user.isAccountNonLocked())
                .filter(activationTokenService::canIssue)
                .ifPresent(this::sendActivationCode);
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public void activateAccount(String email, String otp) {
        User user = activationTokenService.validate(email, otp);
        userService.enableAccount(user.getId());
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        return openSession((User) authentication.getPrincipal());
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public AuthResponse refresh(String refreshToken) {
        User user = refreshTokenService.consume(refreshToken);
        if (!user.isEnabled() || !user.isAccountNonLocked()) {
            throw new InvalidTokenException("Invalid refresh token");
        }
        return openSession(user);
    }

    @Override
    @Transactional
    public void logout(String rawToken) {
        String jti = jwtService.extractJti(rawToken);
        String email = jwtService.extractUsername(rawToken);
        Instant expiresAt = jwtService.extractExpiration(rawToken);
        User user = getUserOrThrow(email);
        blacklistedTokenService.blacklist(user, rawToken, jti, expiresAt);
        refreshTokenService.revokeAll(user);
    }

    @Override
    public UserResponse me() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userService.findByEmail(email);
    }

    @Override
    @Transactional
    public void forgotPassword(String email) {
        findActiveUser(email)
                .filter(passwordResetTokenService::canIssueLink)
                .ifPresent(user -> {
                    String token = passwordResetTokenService.generateLink(user);
                    AfterCommit.run(() -> emailService.sendPasswordResetEmail(user, token));
                });
    }

    @Override
    @Transactional
    public void forgotPasswordWithOtp(String email) {
        findActiveUser(email)
                .filter(passwordResetTokenService::canIssueOtp)
                .ifPresent(user -> {
                    String otp = passwordResetTokenService.generateOtp(user);
                    AfterCommit.run(() -> emailService.sendPasswordResetOtpEmail(user, otp));
                });
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public void verifyResetOtp(String email, String otp) {
        passwordResetTokenService.verifyOtp(email, otp);
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public void resetPassword(String token, String newPassword) {
        User user = passwordResetTokenService.validateAndConsume(token);
        userService.updatePassword(user.getId(), newPassword);
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public void resetPasswordWithOtp(String email, String otp, String newPassword) {
        User user = passwordResetTokenService.validateAndConsumeOtp(email, otp);
        userService.updatePassword(user.getId(), newPassword);
    }

    private void sendActivationCode(User user) {
        String otp = activationTokenService.generate(user);
        AfterCommit.run(() -> emailService.sendActivationEmail(user, otp));
    }

    private AuthResponse openSession(User user) {
        return new AuthResponse(jwtService.generateToken(user), "Bearer",
                refreshTokenService.generate(user), jwtService.getExpirationSeconds());
    }

    private Optional<User> findActiveUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .filter(user -> user.isEnabled() && user.isAccountNonLocked());
    }

    private User getUserOrThrow(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email " + email));
    }
}
