package com.edgareldy.springsecuritytutorial.service.impl;

import com.edgareldy.springsecuritytutorial.entity.RefreshToken;
import com.edgareldy.springsecuritytutorial.entity.User;
import com.edgareldy.springsecuritytutorial.exception.InvalidTokenException;
import com.edgareldy.springsecuritytutorial.repository.RefreshTokenRepository;
import com.edgareldy.springsecuritytutorial.security.SecureTokenGenerator;
import com.edgareldy.springsecuritytutorial.service.RefreshTokenService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stores refresh tokens hashed and rotates them on every exchange.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final SecureTokenGenerator secureTokenGenerator;

    @Value("${jwt.refresh-expiration-ms}")
    private long refreshExpirationMs;

    @Override
    @Transactional
    public String generate(User user) {
        String rawToken = secureTokenGenerator.generate();
        Instant now = Instant.now();
        refreshTokenRepository.save(RefreshToken.builder()
                .user(user)
                .tokenVersion(user.getTokenVersion())
                .tokenHash(hash(rawToken))
                .createdAt(now)
                .expiresAt(now.plusMillis(refreshExpirationMs))
                .build());
        return rawToken;
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public User consume(String rawToken) {
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));
        refreshTokenRepository.delete(refreshToken);
        if (refreshToken.getExpiresAt().isBefore(Instant.now())) {
            throw new InvalidTokenException("Refresh token expired");
        }
        // A login racing a password change can save a token after the revocation.
        if (refreshToken.getTokenVersion() != refreshToken.getUser().getTokenVersion()) {
            throw new InvalidTokenException("Invalid refresh token");
        }
        return refreshToken.getUser();
    }

    @Override
    @Transactional
    public void revokeAll(User user) {
        refreshTokenRepository.deleteByUser(user);
    }

    private String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
