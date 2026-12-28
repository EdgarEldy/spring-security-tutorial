package com.edgareldy.springsecuritytutorial.scheduler;

import com.edgareldy.springsecuritytutorial.repository.RefreshTokenRepository;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.edgareldy.springsecuritytutorial.repository.ActivationTokenRepository;
import com.edgareldy.springsecuritytutorial.repository.BlacklistedTokenRepository;
import com.edgareldy.springsecuritytutorial.repository.PasswordResetTokenRepository;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for {@link TokenCleanupScheduler}, with every repository
 * mocked. Each purge method is verified independently, including that
 * calling one does not touch the other repositories, since they now run
 * as separate {@code @Scheduled}/{@code @Transactional} units rather than
 * one method purging all three.
 * <p>
 * Created by edgar.muhamyangabo on 7/9/26
 * Author : edgar.muhamyangabo
 * Date : 7/9/26
 * Project : spring-security-tutorial
 */
@ExtendWith(MockitoExtension.class)
class TokenCleanupSchedulerTest {

    @Mock
    private ActivationTokenRepository activationTokenRepository;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private BlacklistedTokenRepository blacklistedTokenRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @InjectMocks
    private TokenCleanupScheduler tokenCleanupScheduler;

    @Test
    void _01_ShouldOnlyTouchActivationTokenRepository_WhenExpiredActivationTokensArePurged() {
        tokenCleanupScheduler.purgeExpiredActivationTokens();

        verify(activationTokenRepository).deleteAllByExpiresAtBefore(any(Instant.class));
        verify(passwordResetTokenRepository, never()).deleteAllByExpiryDateBefore(any());
        verify(blacklistedTokenRepository, never()).deleteAllByExpiresAtBefore(any());
    }

    @Test
    void _02_ShouldOnlyTouchPasswordResetTokenRepository_WhenExpiredPasswordResetTokensArePurged() {
        tokenCleanupScheduler.purgeExpiredPasswordResetTokens();

        verify(passwordResetTokenRepository).deleteAllByExpiryDateBefore(any(Instant.class));
        verify(activationTokenRepository, never()).deleteAllByExpiresAtBefore(any());
        verify(blacklistedTokenRepository, never()).deleteAllByExpiresAtBefore(any());
    }

    @Test
    void _03_ShouldOnlyTouchBlacklistedTokenRepository_WhenExpiredBlacklistedTokensArePurged() {
        tokenCleanupScheduler.purgeExpiredBlacklistedTokens();

        verify(blacklistedTokenRepository).deleteAllByExpiresAtBefore(any(Instant.class));
        verify(activationTokenRepository, never()).deleteAllByExpiresAtBefore(any());
        verify(passwordResetTokenRepository, never()).deleteAllByExpiryDateBefore(any());
    }

    @Test
    void _04_ShouldOnlyTouchRefreshTokenRepository_WhenExpiredRefreshTokensArePurged() {
        tokenCleanupScheduler.purgeExpiredRefreshTokens();

        verify(refreshTokenRepository).deleteAllByExpiresAtBefore(any(Instant.class));
        verify(activationTokenRepository, never()).deleteAllByExpiresAtBefore(any());
    }
}
