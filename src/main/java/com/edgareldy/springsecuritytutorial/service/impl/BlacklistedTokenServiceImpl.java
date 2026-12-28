package com.edgareldy.springsecuritytutorial.service.impl;

import java.util.HexFormat;
import java.security.NoSuchAlgorithmException;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import com.edgareldy.springsecuritytutorial.entity.BlacklistedToken;
import com.edgareldy.springsecuritytutorial.entity.User;
import com.edgareldy.springsecuritytutorial.repository.BlacklistedTokenRepository;
import com.edgareldy.springsecuritytutorial.service.BlacklistedTokenService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default {@link BlacklistedTokenService} implementation backed by
 * {@link BlacklistedTokenRepository}.
 * <p>
 * Created by edgar.muhamyangabo on 7/9/26
 * Author : edgar.muhamyangabo
 * Date : 7/9/26
 * Project : spring-security-tutorial
 */
@Service
@RequiredArgsConstructor
public class BlacklistedTokenServiceImpl implements BlacklistedTokenService {

    private final BlacklistedTokenRepository blacklistedTokenRepository;

    @Override
    @Transactional
    public void blacklist(User user, String rawJwt, String jti, Instant expiresAt) {
        Instant now = Instant.now();
        BlacklistedToken blacklistedToken = BlacklistedToken.builder()
                .user(user)
                // Only a digest: it fits the column whatever the JWT size, and a leaked
                // table hands out no bearer token.
                .token(sha256(rawJwt))
                .jti(jti)
                .blacklistedAt(now)
                .createdAt(now)
                .expiresAt(expiresAt)
                .build();
        blacklistedTokenRepository.save(blacklistedToken);
    }

    @Override
    public boolean isBlacklisted(String jti) {
        return blacklistedTokenRepository.existsByJti(jti);
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
