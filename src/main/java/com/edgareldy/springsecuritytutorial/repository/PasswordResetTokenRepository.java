package com.edgareldy.springsecuritytutorial.repository;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import com.edgareldy.springsecuritytutorial.entity.PasswordResetTokenType;
import com.edgareldy.springsecuritytutorial.entity.User;
import com.edgareldy.springsecuritytutorial.entity.PasswordResetToken;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

/**
 * Spring Data JPA repository for {@link PasswordResetToken}.
 * <p>
 * Created by edgar.muhamyangabo on 7/9/26
 * Author : edgar.muhamyangabo
 * Date : 7/9/26
 * Project : spring-security-tutorial
 */
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    /**
     * Locks the matching row for the rest of the caller's transaction, so
     * two concurrent {@code validateAndConsume} calls for the same token
     * cannot both read it before either has deleted it, which would let the
     * token be used twice.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PasswordResetToken> findByToken(String token);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PasswordResetToken> findByUserAndType(User user, PasswordResetTokenType type);

    /** Takes no lock: it only tells which account to lock before the token row. */
    @Query("select t.user.id from PasswordResetToken t where t.token = :token")
    Optional<Long> findUserIdByToken(@Param("token") String token);

    void deleteByUser(User user);

    void deleteByUserAndType(User user, PasswordResetTokenType type);

    void deleteAllByExpiryDateBefore(Instant instant);
}
