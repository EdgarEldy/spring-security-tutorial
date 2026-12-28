package com.edgareldy.springsecuritytutorial.repository;

import com.edgareldy.springsecuritytutorial.entity.User;
import com.edgareldy.springsecuritytutorial.entity.ActivationToken;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

/**
 * Spring Data JPA repository for {@link ActivationToken}.
 * <p>
 * Created by edgar.muhamyangabo on 7/9/26
 * Author : edgar.muhamyangabo
 * Date : 7/9/26
 * Project : spring-security-tutorial
 */
public interface ActivationTokenRepository extends JpaRepository<ActivationToken, Long> {

    /**
     * Locks the matching row for the rest of the caller's transaction, so
     * two concurrent {@code validate} calls for the same token cannot both
     * read {@code validatedAt == null} before either has set it.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ActivationToken> findByToken(String token);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ActivationToken> findByUser(User user);

    void deleteByUser(User user);

    void deleteAllByExpiresAtBefore(Instant instant);
}
