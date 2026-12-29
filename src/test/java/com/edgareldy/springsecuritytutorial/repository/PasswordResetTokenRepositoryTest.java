package com.edgareldy.springsecuritytutorial.repository;

import com.edgareldy.springsecuritytutorial.entity.PasswordResetTokenType;
import static org.assertj.core.api.Assertions.assertThat;

import com.edgareldy.springsecuritytutorial.entity.PasswordResetToken;
import com.edgareldy.springsecuritytutorial.entity.User;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

/**
 * {@code @DataJpaTest} for {@link PasswordResetTokenRepository}, backed by a
 * real PostgreSQL instance via Testcontainers.
 * <p>
 * Created by edgar.muhamyangabo on 7/9/26
 * Author : edgar.muhamyangabo
 * Date : 7/9/26
 * Project : spring-security-tutorial
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(RepositoryTestcontainersConfiguration.class)
class PasswordResetTokenRepositoryTest {

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private UserRepository userRepository;

    private User user;

    @BeforeEach
    void setUp() {
        user = userRepository.save(User.builder()
                .firstName("Ada").lastName("Lovelace").email("ada@example.com")
                .password("hashed").enabled(true).accountLocked(false).build());
    }

    @Test
    void _01_ShouldReturnMatchingToken_WhenFindingByToken() {
        passwordResetTokenRepository.save(PasswordResetToken.builder()
                .user(user).token("raw-token").type(PasswordResetTokenType.LINK).createdAt(Instant.now())
                .expiryDate(Instant.now().plus(1, ChronoUnit.HOURS))
                .build());

        assertThat(passwordResetTokenRepository.findByToken("raw-token"))
                .isPresent()
                .get()
                .extracting(PasswordResetToken::getUser)
                .isEqualTo(user);
    }

    @Test
    void _02_ShouldReturnEmpty_WhenTokenIsMissing() {
        assertThat(passwordResetTokenRepository.findByToken("unknown")).isEmpty();
    }

    @Test
    void _03_ShouldRemoveOnlyExpiredTokens_WhenDeletingByExpiryDateBefore() {
        PasswordResetToken expired = passwordResetTokenRepository.save(PasswordResetToken.builder()
                .user(user).token("expired-token").type(PasswordResetTokenType.LINK).createdAt(Instant.now())
                .expiryDate(Instant.now().minus(1, ChronoUnit.HOURS))
                .build());
        PasswordResetToken active = passwordResetTokenRepository.save(PasswordResetToken.builder()
                .user(userRepository.save(User.builder()
                        .firstName("Grace").lastName("Hopper").email("grace@example.com")
                        .password("hashed").enabled(false).accountLocked(false).build())).token("active-token").type(PasswordResetTokenType.LINK).createdAt(Instant.now())
                .expiryDate(Instant.now().plus(1, ChronoUnit.HOURS))
                .build());

        passwordResetTokenRepository.deleteAllByExpiryDateBefore(Instant.now());

        assertThat(passwordResetTokenRepository.findById(expired.getId())).isEmpty();
        assertThat(passwordResetTokenRepository.findById(active.getId())).isPresent();
    }
}
