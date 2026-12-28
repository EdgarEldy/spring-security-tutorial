package com.edgareldy.springsecuritytutorial.service.impl;

import static org.mockito.Mockito.inOrder;
import org.mockito.InOrder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.edgareldy.springsecuritytutorial.entity.PasswordResetToken;
import com.edgareldy.springsecuritytutorial.entity.PasswordResetTokenType;
import com.edgareldy.springsecuritytutorial.entity.User;
import com.edgareldy.springsecuritytutorial.exception.InvalidTokenException;
import com.edgareldy.springsecuritytutorial.repository.PasswordResetTokenRepository;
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
 * Unit tests for {@link PasswordResetTokenServiceImpl}.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@ExtendWith(MockitoExtension.class)
class PasswordResetTokenServiceImplTest {

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SecureTokenGenerator secureTokenGenerator;

    @InjectMocks
    private PasswordResetTokenServiceImpl service;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email("ada@example.com").build();
    }

    @Test
    void _01_ShouldReplaceThePreviousLink_WhenALinkIsGenerated() {
        when(secureTokenGenerator.generate()).thenReturn("raw-token");

        assertThat(service.generateLink(user)).isEqualTo("raw-token");

        ArgumentCaptor<PasswordResetToken> saved = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(passwordResetTokenRepository).save(saved.capture());
        assertThat(saved.getValue().getType()).isEqualTo(PasswordResetTokenType.LINK);
    }

    @Test
    void _02_ShouldConsumeEveryResetToken_WhenTheLinkIsValid() {
        linkFound(Instant.now().plus(1, ChronoUnit.HOURS));

        assertThat(service.validateAndConsume("raw-token")).isEqualTo(user);

        verify(passwordResetTokenRepository).deleteByUser(user);
    }

    @Test
    void _03_ShouldDeleteAndThrow_WhenTheLinkIsExpired() {
        linkFound(Instant.now().minus(1, ChronoUnit.HOURS));

        assertThatThrownBy(() -> service.validateAndConsume("raw-token"))
                .isInstanceOf(InvalidTokenException.class);

        verify(passwordResetTokenRepository).deleteByUser(user);
    }

    @Test
    void _04_ShouldRejectACodeUsedAsALink_WhenConsuming() {
        when(passwordResetTokenRepository.findByToken("123456"))
                .thenReturn(Optional.of(code(0)));

        assertThatThrownBy(() -> service.validateAndConsume("123456"))
                .isInstanceOf(InvalidTokenException.class);

        verify(passwordResetTokenRepository, never()).deleteByUser(any());
    }

    @Test
    void _05_ShouldCountTheAttempt_WhenTheCodeIsWrong() {
        PasswordResetToken token = code(0);
        codeFound(token);

        assertThatThrownBy(() -> service.verifyOtp("ada@example.com", "000000"))
                .isInstanceOf(InvalidTokenException.class);

        assertThat(token.getAttempts()).isEqualTo(1);
    }

    @Test
    void _06_ShouldRejectTheRightCode_WhenAttemptsAreExhausted() {
        codeFound(code(5));

        assertThatThrownBy(() -> service.validateAndConsumeOtp("ada@example.com", "123456"))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void _07_ShouldConsumeTheCode_WhenItIsCorrect() {
        codeFound(code(0));

        assertThat(service.validateAndConsumeOtp("ada@example.com", "123456")).isEqualTo(user);

        verify(passwordResetTokenRepository).deleteByUser(user);
    }

    @Test
    void _08_ShouldRefuseANewCode_WhenAttemptsAreExhausted() {
        PasswordResetToken token = code(5);
        token.setCreatedAt(Instant.now().minus(10, ChronoUnit.MINUTES));
        when(passwordResetTokenRepository.findByUserAndType(user, PasswordResetTokenType.OTP))
                .thenReturn(Optional.of(token));

        assertThat(service.canIssueOtp(user)).isFalse();
    }

    @Test
    void _09_ShouldLockTheAccountFirst_WhenACodeIsChecked() {
        codeFound(code(0));

        service.verifyOtp("ada@example.com", "123456");

        InOrder order = inOrder(userRepository, passwordResetTokenRepository);
        order.verify(userRepository).lockById(1L);
        order.verify(passwordResetTokenRepository).findByUserAndType(user, PasswordResetTokenType.OTP);
    }

    @Test
    void _10_ShouldLockTheAccountFirst_WhenALinkIsConsumed() {
        linkFound(Instant.now().plus(1, ChronoUnit.HOURS));
        when(passwordResetTokenRepository.findUserIdByToken("raw-token")).thenReturn(Optional.of(1L));

        service.validateAndConsume("raw-token");

        InOrder order = inOrder(userRepository, passwordResetTokenRepository);
        order.verify(userRepository).lockById(1L);
        order.verify(passwordResetTokenRepository).findByToken("raw-token");
    }

    private PasswordResetToken code(int attempts) {
        return PasswordResetToken.builder()
                .user(user).token("123456").type(PasswordResetTokenType.OTP).attempts(attempts)
                .createdAt(Instant.now()).expiryDate(Instant.now().plus(5, ChronoUnit.MINUTES))
                .build();
    }

    private void codeFound(PasswordResetToken token) {
        when(userRepository.findByEmailIgnoreCase("ada@example.com")).thenReturn(Optional.of(user));
        when(passwordResetTokenRepository.findByUserAndType(user, PasswordResetTokenType.OTP))
                .thenReturn(Optional.of(token));
    }

    private void linkFound(Instant expiry) {
        when(passwordResetTokenRepository.findByToken("raw-token")).thenReturn(Optional.of(PasswordResetToken.builder()
                .user(user).token("raw-token").type(PasswordResetTokenType.LINK)
                .createdAt(Instant.now()).expiryDate(expiry).build()));
    }
}
