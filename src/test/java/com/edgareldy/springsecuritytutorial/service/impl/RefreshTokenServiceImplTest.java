package com.edgareldy.springsecuritytutorial.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.edgareldy.springsecuritytutorial.entity.RefreshToken;
import com.edgareldy.springsecuritytutorial.entity.User;
import com.edgareldy.springsecuritytutorial.exception.InvalidTokenException;
import com.edgareldy.springsecuritytutorial.repository.RefreshTokenRepository;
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
 * Unit tests for {@link RefreshTokenServiceImpl}.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceImplTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private SecureTokenGenerator secureTokenGenerator;

    @InjectMocks
    private RefreshTokenServiceImpl service;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).build();
    }

    @Test
    void _01_ShouldStoreOnlyTheHash_WhenATokenIsGenerated() {
        when(secureTokenGenerator.generate()).thenReturn("raw-token");

        assertThat(service.generate(user)).isEqualTo("raw-token");

        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(saved.capture());
        assertThat(saved.getValue().getTokenHash()).hasSize(64).doesNotContain("raw-token");
    }

    @Test
    void _02_ShouldDeleteTheToken_WhenItIsConsumed() {
        RefreshToken token = RefreshToken.builder().user(user).expiresAt(Instant.now().plus(1, ChronoUnit.HOURS)).build();
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(token));

        assertThat(service.consume("raw-token")).isEqualTo(user);

        verify(refreshTokenRepository).delete(token);
    }

    @Test
    void _03_ShouldThrow_WhenTheTokenIsExpired() {
        RefreshToken token = RefreshToken.builder().user(user).expiresAt(Instant.now().minus(1, ChronoUnit.HOURS)).build();
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.consume("raw-token")).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void _04_ShouldThrow_WhenTheTokenIsUnknown() {
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.consume("raw-token")).isInstanceOf(InvalidTokenException.class);

        verify(refreshTokenRepository, never()).delete(any());
    }

    @Test
    void _05_ShouldThrow_WhenThePasswordChangedSinceTheTokenWasIssued() {
        user.setTokenVersion(1);
        RefreshToken token = RefreshToken.builder().user(user).expiresAt(Instant.now().plus(1, ChronoUnit.HOURS)).build();
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.consume("raw-token")).isInstanceOf(InvalidTokenException.class);
    }
}
