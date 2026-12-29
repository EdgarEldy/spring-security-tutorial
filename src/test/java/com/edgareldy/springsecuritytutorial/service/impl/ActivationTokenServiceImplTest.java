package com.edgareldy.springsecuritytutorial.service.impl;

import static org.mockito.Mockito.inOrder;
import org.mockito.InOrder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.edgareldy.springsecuritytutorial.entity.ActivationToken;
import com.edgareldy.springsecuritytutorial.entity.User;
import com.edgareldy.springsecuritytutorial.exception.InvalidTokenException;
import com.edgareldy.springsecuritytutorial.repository.ActivationTokenRepository;
import com.edgareldy.springsecuritytutorial.repository.UserRepository;
import com.edgareldy.springsecuritytutorial.security.SecureTokenGenerator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for {@link ActivationTokenServiceImpl}.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@ExtendWith(MockitoExtension.class)
class ActivationTokenServiceImplTest {

    @Mock
    private ActivationTokenRepository activationTokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SecureTokenGenerator secureTokenGenerator;

    @InjectMocks
    private ActivationTokenServiceImpl service;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email("ada@example.com").build();
    }

    @Test
    void _01_ShouldReplaceThePreviousCode_WhenACodeIsGenerated() {
        when(secureTokenGenerator.generateOtp(6)).thenReturn("123456");

        assertThat(service.generate(user)).isEqualTo("123456");

        ArgumentCaptor<ActivationToken> saved = ArgumentCaptor.forClass(ActivationToken.class);
        verify(activationTokenRepository).save(saved.capture());
        assertThat(saved.getValue().getExpiresAt()).isAfter(Instant.now());
    }

    @Test
    void _02_ShouldMarkTheCodeValidated_WhenItIsCorrect() {
        ActivationToken token = pending(0);
        found(token);

        assertThat(service.validate("ada@example.com", "123456")).isEqualTo(user);

        assertThat(token.getValidatedAt()).isNotNull();
    }

    @Test
    void _03_ShouldCountTheAttempt_WhenTheCodeIsWrong() {
        ActivationToken token = pending(0);
        found(token);

        assertThatThrownBy(() -> service.validate("ada@example.com", "000000"))
                .isInstanceOf(InvalidTokenException.class);

        assertThat(token.getAttempts()).isEqualTo(1);
    }

    @Test
    void _04_ShouldRejectTheRightCode_WhenAttemptsAreExhausted() {
        found(pending(5));

        assertThatThrownBy(() -> service.validate("ada@example.com", "123456"))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void _05_ShouldThrowInvalidToken_WhenTheEmailIsUnknown() {
        when(userRepository.findByEmailIgnoreCase("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.validate("nobody@example.com", "123456"))
                .isInstanceOf(InvalidTokenException.class);

        verify(activationTokenRepository, never()).save(any());
    }

    @Test
    void _06_ShouldRefuseANewCode_WhenOneWasJustSent() {
        when(activationTokenRepository.findByUser(user)).thenReturn(Optional.of(pending(0)));

        assertThat(service.canIssue(user)).isFalse();
    }

    @Test
    void _07_ShouldKeepTheFailedAttempts_WhenANewCodeReplacesARecentOne() {
        ActivationToken token = pending(3);
        when(activationTokenRepository.findByUser(user)).thenReturn(Optional.of(token));
        when(secureTokenGenerator.generateOtp(6)).thenReturn("654321");

        service.generate(user);

        assertThat(token.getAttempts()).isEqualTo(3);
        assertThat(token.getToken()).isEqualTo("654321");
    }

    @Test
    void _08_ShouldLockTheAccountFirst_WhenACodeIsValidated() {
        found(pending(0));

        service.validate("ada@example.com", "123456");

        InOrder order = inOrder(userRepository, activationTokenRepository);
        order.verify(userRepository).lockById(1L);
        order.verify(activationTokenRepository).findByUser(user);
    }

    private ActivationToken pending(int attempts) {
        return ActivationToken.builder()
                .user(user).token("123456").attempts(attempts)
                .createdAt(Instant.now()).expiresAt(Instant.now().plus(10, ChronoUnit.MINUTES))
                .build();
    }

    private void found(ActivationToken token) {
        when(userRepository.findByEmailIgnoreCase("ada@example.com")).thenReturn(Optional.of(user));
        when(activationTokenRepository.findByUser(user)).thenReturn(Optional.of(token));
    }
}
