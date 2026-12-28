package com.edgareldy.springsecuritytutorial.service.impl;

import com.edgareldy.springsecuritytutorial.entity.PasswordResetToken;
import com.edgareldy.springsecuritytutorial.entity.PasswordResetTokenType;
import com.edgareldy.springsecuritytutorial.entity.User;
import com.edgareldy.springsecuritytutorial.exception.InvalidTokenException;
import com.edgareldy.springsecuritytutorial.repository.PasswordResetTokenRepository;
import com.edgareldy.springsecuritytutorial.repository.UserRepository;
import com.edgareldy.springsecuritytutorial.security.SecureTokenGenerator;
import com.edgareldy.springsecuritytutorial.service.PasswordResetTokenService;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Single-use password reset secrets. A link token is long enough to be used on
 * its own; a numeric code is only accepted with its owner email and has a
 * limited number of attempts.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@Service
@RequiredArgsConstructor
public class PasswordResetTokenServiceImpl implements PasswordResetTokenService {

    private static final Duration LINK_EXPIRATION = Duration.ofHours(1);
    private static final Duration OTP_EXPIRATION = Duration.ofMinutes(5);
    private static final Duration COOLDOWN = Duration.ofMinutes(1);
    private static final Duration ATTEMPT_WINDOW = Duration.ofHours(1);
    private static final int OTP_LENGTH = 6;
    private static final int MAX_ATTEMPTS = 5;
    private static final String INVALID_CODE = "Invalid reset code";

    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UserRepository userRepository;
    private final SecureTokenGenerator secureTokenGenerator;

    @Override
    @Transactional
    public String generateLink(User user) {
        return save(user, PasswordResetTokenType.LINK, secureTokenGenerator.generate(), LINK_EXPIRATION);
    }

    @Override
    @Transactional
    public String generateOtp(User user) {
        return save(user, PasswordResetTokenType.OTP, secureTokenGenerator.generateOtp(OTP_LENGTH), OTP_EXPIRATION);
    }

    @Override
    @Transactional
    public boolean canIssueLink(User user) {
        return canIssue(user, PasswordResetTokenType.LINK);
    }

    @Override
    @Transactional
    public boolean canIssueOtp(User user) {
        return canIssue(user, PasswordResetTokenType.OTP);
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public User validateAndConsume(String token) {
        // Lock order is always the account, then its token, as when a token is issued.
        // The opposite order lets the two requests deadlock.
        passwordResetTokenRepository.findUserIdByToken(token).ifPresent(userRepository::lockById);
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(token)
                .filter(found -> found.getType() == PasswordResetTokenType.LINK)
                .orElseThrow(() -> new InvalidTokenException("Invalid password reset token"));
        passwordResetTokenRepository.deleteByUser(resetToken.getUser());
        if (resetToken.getExpiryDate().isBefore(Instant.now())) {
            throw new InvalidTokenException("Password reset token expired");
        }
        return resetToken.getUser();
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public User verifyOtp(String email, String otp) {
        return checkOtp(email, otp).getUser();
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public User validateAndConsumeOtp(String email, String otp) {
        User user = checkOtp(email, otp).getUser();
        passwordResetTokenRepository.deleteByUser(user);
        return user;
    }

    private boolean canIssue(User user, PasswordResetTokenType type) {
        userRepository.lockById(user.getId());
        Instant now = Instant.now();
        return passwordResetTokenRepository.findByUserAndType(user, type)
                .map(pending -> pending.getCreatedAt()
                        .plus(pending.getAttempts() < MAX_ATTEMPTS ? COOLDOWN : ATTEMPT_WINDOW)
                        .isBefore(now))
                .orElse(true);
    }

    private String save(User user, PasswordResetTokenType type, String rawToken, Duration lifetime) {
        userRepository.lockById(user.getId());
        Instant now = Instant.now();
        PasswordResetToken token = passwordResetTokenRepository.findByUserAndType(user, type)
                .orElseGet(() -> PasswordResetToken.builder().user(user).type(type).build());
        // Failed attempts survive a new code, otherwise asking again would reset the limit.
        if (token.getCreatedAt() == null || token.getCreatedAt().plus(ATTEMPT_WINDOW).isBefore(now)) {
            token.setAttempts(0);
        }
        token.setToken(rawToken);
        token.setCreatedAt(now);
        token.setExpiryDate(now.plus(lifetime));
        passwordResetTokenRepository.save(token);
        return rawToken;
    }

    private PasswordResetToken checkOtp(String email, String otp) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new InvalidTokenException(INVALID_CODE));
        userRepository.lockById(user.getId());
        PasswordResetToken resetToken = passwordResetTokenRepository
                .findByUserAndType(user, PasswordResetTokenType.OTP)
                .orElseThrow(() -> new InvalidTokenException(INVALID_CODE));
        if (resetToken.getExpiryDate().isBefore(Instant.now()) || resetToken.getAttempts() >= MAX_ATTEMPTS) {
            throw new InvalidTokenException(INVALID_CODE);
        }
        if (!resetToken.getToken().equals(otp)) {
            resetToken.setAttempts(resetToken.getAttempts() + 1);
            passwordResetTokenRepository.save(resetToken);
            throw new InvalidTokenException(INVALID_CODE);
        }
        return resetToken;
    }
}
