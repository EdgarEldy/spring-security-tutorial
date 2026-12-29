package com.edgareldy.springsecuritytutorial.service.impl;

import com.edgareldy.springsecuritytutorial.entity.ActivationToken;
import com.edgareldy.springsecuritytutorial.entity.User;
import com.edgareldy.springsecuritytutorial.exception.InvalidTokenException;
import com.edgareldy.springsecuritytutorial.repository.ActivationTokenRepository;
import com.edgareldy.springsecuritytutorial.repository.UserRepository;
import com.edgareldy.springsecuritytutorial.security.SecureTokenGenerator;
import com.edgareldy.springsecuritytutorial.service.ActivationTokenService;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Six digit activation codes: short lived, limited attempts, one per account.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@Service
@RequiredArgsConstructor
public class ActivationTokenServiceImpl implements ActivationTokenService {

    private static final Duration EXPIRATION = Duration.ofMinutes(15);
    private static final Duration COOLDOWN = Duration.ofMinutes(1);
    private static final Duration ATTEMPT_WINDOW = Duration.ofHours(1);
    private static final int OTP_LENGTH = 6;
    private static final int MAX_ATTEMPTS = 5;
    private static final String INVALID_CODE = "Invalid activation code";

    private final ActivationTokenRepository activationTokenRepository;
    private final UserRepository userRepository;
    private final SecureTokenGenerator secureTokenGenerator;

    @Override
    @Transactional
    public String generate(User user) {
        userRepository.lockById(user.getId());
        Instant now = Instant.now();
        ActivationToken token = activationTokenRepository.findByUser(user)
                .orElseGet(() -> ActivationToken.builder().user(user).build());
        // Failed attempts survive a new code, otherwise asking again would reset the limit.
        if (token.getCreatedAt() == null || token.getCreatedAt().plus(ATTEMPT_WINDOW).isBefore(now)) {
            token.setAttempts(0);
        }
        String otp = secureTokenGenerator.generateOtp(OTP_LENGTH);
        token.setToken(otp);
        token.setCreatedAt(now);
        token.setExpiresAt(now.plus(EXPIRATION));
        token.setValidatedAt(null);
        activationTokenRepository.save(token);
        return otp;
    }

    @Override
    @Transactional
    public boolean canIssue(User user) {
        userRepository.lockById(user.getId());
        Instant now = Instant.now();
        return activationTokenRepository.findByUser(user)
                .map(pending -> pending.getCreatedAt()
                        .plus(pending.getAttempts() < MAX_ATTEMPTS ? COOLDOWN : ATTEMPT_WINDOW)
                        .isBefore(now))
                .orElse(true);
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public User validate(String email, String otp) {
        // Unknown address and wrong code answer alike, so accounts cannot be probed.
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new InvalidTokenException(INVALID_CODE));
        // Same order as when a code is issued, so the two cannot deadlock.
        userRepository.lockById(user.getId());
        ActivationToken activationToken = activationTokenRepository.findByUser(user)
                .orElseThrow(() -> new InvalidTokenException(INVALID_CODE));
        if (activationToken.getValidatedAt() != null
                || activationToken.getExpiresAt().isBefore(Instant.now())
                || activationToken.getAttempts() >= MAX_ATTEMPTS) {
            throw new InvalidTokenException(INVALID_CODE);
        }
        if (!activationToken.getToken().equals(otp)) {
            activationToken.setAttempts(activationToken.getAttempts() + 1);
            activationTokenRepository.save(activationToken);
            throw new InvalidTokenException(INVALID_CODE);
        }
        activationToken.setValidatedAt(Instant.now());
        activationTokenRepository.save(activationToken);
        return user;
    }
}
