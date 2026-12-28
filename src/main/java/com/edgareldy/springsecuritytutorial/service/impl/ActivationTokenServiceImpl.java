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
    private static final int OTP_LENGTH = 6;
    private static final int MAX_ATTEMPTS = 5;
    private static final String INVALID_CODE = "Invalid activation code";

    private final ActivationTokenRepository activationTokenRepository;
    private final UserRepository userRepository;
    private final SecureTokenGenerator secureTokenGenerator;

    @Override
    @Transactional
    public String generate(User user) {
        activationTokenRepository.deleteByUser(user);
        String otp = secureTokenGenerator.generateOtp(OTP_LENGTH);
        Instant now = Instant.now();
        activationTokenRepository.save(ActivationToken.builder()
                .user(user)
                .token(otp)
                .createdAt(now)
                .expiresAt(now.plus(EXPIRATION))
                .build());
        return otp;
    }

    @Override
    @Transactional
    public boolean canIssue(User user) {
        Instant now = Instant.now();
        // An exhausted code blocks new ones until it expires, which caps guessing.
        return activationTokenRepository.findByUser(user)
                .map(pending -> pending.getExpiresAt().isBefore(now)
                        || pending.getAttempts() < MAX_ATTEMPTS
                        && pending.getCreatedAt().plus(COOLDOWN).isBefore(now))
                .orElse(true);
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public User validate(String email, String otp) {
        // Unknown address and wrong code answer alike, so accounts cannot be probed.
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new InvalidTokenException(INVALID_CODE));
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
