package com.edgareldy.springsecuritytutorial.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.edgareldy.springsecuritytutorial.dto.auth.AuthResponse;
import com.edgareldy.springsecuritytutorial.dto.auth.LoginRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.RegisterRequest;
import com.edgareldy.springsecuritytutorial.dto.user.UserRequest;
import com.edgareldy.springsecuritytutorial.dto.user.UserResponse;
import com.edgareldy.springsecuritytutorial.entity.User;
import com.edgareldy.springsecuritytutorial.exception.InvalidTokenException;
import com.edgareldy.springsecuritytutorial.repository.UserRepository;
import com.edgareldy.springsecuritytutorial.security.JwtService;
import com.edgareldy.springsecuritytutorial.service.ActivationTokenService;
import com.edgareldy.springsecuritytutorial.service.BlacklistedTokenService;
import com.edgareldy.springsecuritytutorial.service.EmailService;
import com.edgareldy.springsecuritytutorial.service.PasswordResetTokenService;
import com.edgareldy.springsecuritytutorial.service.RefreshTokenService;
import com.edgareldy.springsecuritytutorial.service.UserService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Unit tests for {@link AuthServiceImpl}.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    private static final String EMAIL = "jane@example.com";

    @Mock
    private UserService userService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ActivationTokenService activationTokenService;

    @Mock
    private PasswordResetTokenService passwordResetTokenService;

    @Mock
    private BlacklistedTokenService blacklistedTokenService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private EmailService emailService;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthServiceImpl authService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email(EMAIL).enabled(true).accountLocked(false).build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void _01_ShouldCreateUserAndSendTheActivationCode_WhenUserRegisters() {
        RegisterRequest request = new RegisterRequest("Jane", "Doe", EMAIL, "Str0ng-pass!", "Str0ng-pass!");
        UserResponse created = new UserResponse(1L, "Jane", "Doe", EMAIL, false, false, List.of());
        when(userService.createUser(any(UserRequest.class))).thenReturn(created);
        found();
        when(activationTokenService.generate(user)).thenReturn("123456");

        assertThat(authService.register(request)).isEqualTo(created);

        verify(emailService).sendActivationEmail(user, "123456");
    }

    @Test
    void _02_ShouldSendNothing_WhenResendingForAnActiveAccount() {
        found();

        authService.resendActivation(EMAIL);

        verifyNoInteractions(activationTokenService, emailService);
    }

    @Test
    void _03_ShouldEnableTheAccount_WhenTheCodeIsValid() {
        when(activationTokenService.validate(EMAIL, "123456")).thenReturn(user);

        authService.activateAccount(EMAIL, "123456");

        verify(userService).enableAccount(1L);
    }

    @Test
    void _04_ShouldReturnBothTokens_WhenLoginSucceeds() {
        when(authenticationManager.authenticate(any()))
                .thenReturn(new UsernamePasswordAuthenticationToken(user, null, List.of()));
        session();

        AuthResponse response = authService.login(new LoginRequest(EMAIL, "Str0ng-pass!"));

        assertThat(response).isEqualTo(new AuthResponse("jwt-token", "Bearer", "refresh-token", 3600));
    }

    @Test
    void _05_ShouldRotateTheTokens_WhenRefreshing() {
        when(refreshTokenService.consume("old")).thenReturn(user);
        session();

        assertThat(authService.refresh("old").refreshToken()).isEqualTo("refresh-token");
    }

    @Test
    void _06_ShouldRefuseRefresh_WhenTheAccountIsLocked() {
        user.setAccountLocked(true);
        when(refreshTokenService.consume("old")).thenReturn(user);

        assertThatThrownBy(() -> authService.refresh("old")).isInstanceOf(InvalidTokenException.class);

        verify(refreshTokenService, never()).generate(any());
    }

    @Test
    void _07_ShouldBlacklistAndRevoke_WhenLoggingOut() {
        Instant expiresAt = Instant.now().plusSeconds(60);
        when(jwtService.extractJti("raw-token")).thenReturn("jti-1");
        when(jwtService.extractUsername("raw-token")).thenReturn(EMAIL);
        when(jwtService.extractExpiration("raw-token")).thenReturn(expiresAt);
        found();

        authService.logout("raw-token");

        verify(blacklistedTokenService).blacklist(user, "raw-token", "jti-1", expiresAt);
        verify(refreshTokenService).revokeAll(user);
    }

    @Test
    void _08_ShouldReturnTheCurrentUser_WhenMeIsCalled() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(EMAIL, null, List.of()));
        UserResponse response = new UserResponse(1L, "Jane", "Doe", EMAIL, true, false, List.of());
        when(userService.findByEmail(EMAIL)).thenReturn(response);

        assertThat(authService.me()).isEqualTo(response);
    }

    @Test
    void _09_ShouldStaySilent_WhenTheResetEmailIsUnknown() {
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.empty());

        authService.forgotPassword(EMAIL);

        verifyNoInteractions(passwordResetTokenService, emailService);
    }

    @Test
    void _10_ShouldSendTheLink_WhenTheAccountIsActive() {
        found();
        when(passwordResetTokenService.canIssueLink(user)).thenReturn(true);
        when(passwordResetTokenService.generateLink(user)).thenReturn("reset-token");

        authService.forgotPassword(EMAIL);

        verify(emailService).sendPasswordResetEmail(user, "reset-token");
    }

    @Test
    void _11_ShouldSendNoCode_WhenOneWasJustSent() {
        found();
        when(passwordResetTokenService.canIssueOtp(user)).thenReturn(false);

        authService.forgotPasswordWithOtp(EMAIL);

        verifyNoInteractions(emailService);
    }

    @Test
    void _12_ShouldUpdateThePassword_WhenTheResetCodeIsValid() {
        when(passwordResetTokenService.validateAndConsumeOtp(EMAIL, "123456")).thenReturn(user);

        authService.resetPasswordWithOtp(EMAIL, "123456", "N3w-password!");

        verify(userService).updatePassword(1L, "N3w-password!");
    }

    private void found() {
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
    }

    private void session() {
        when(jwtService.generateToken(user)).thenReturn("jwt-token");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);
        when(refreshTokenService.generate(user)).thenReturn("refresh-token");
    }
}
