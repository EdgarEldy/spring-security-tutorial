package com.edgareldy.springsecuritytutorial.repository;

import com.edgareldy.springsecuritytutorial.entity.RefreshToken;
import com.edgareldy.springsecuritytutorial.entity.User;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

/**
 * Persistence for {@link RefreshToken}. The lookup locks the row so that one
 * token cannot be exchanged twice by concurrent requests.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    void deleteByUser(User user);

    void deleteAllByExpiresAtBefore(Instant instant);
}
