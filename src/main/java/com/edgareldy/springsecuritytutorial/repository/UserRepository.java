package com.edgareldy.springsecuritytutorial.repository;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import com.edgareldy.springsecuritytutorial.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link User}.
 * <p>
 * Created by edgar.muhamyangabo on 7/9/26
 * Author : edgar.muhamyangabo
 * Date : 7/9/26
 * Project : spring-security-tutorial
 */
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Overrides the base single-entity find to eagerly fetch the user's
     * roles and each role's permissions, needed by
     * {@code UserServiceImpl.toDetailResponse} (used by {@code findById},
     * {@code assignRole}, and {@code removeRole}) so those lazy
     * associations are still accessible once the read completes, without
     * relying on {@code spring.jpa.open-in-view} to keep the session open.
     */
    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    @Override
    Optional<User> findById(Long id);

    /**
     * Eagerly fetches roles and their permissions, so a {@link User}
     * returned by this method has a fully usable
     * {@link User#getAuthorities()} even after the transaction/session
     * that loaded it has closed (e.g. once {@code UserDetailsServiceImpl}
     * hands it back to {@code JwtAuthFilter}).
     */
    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRoles_Id(Long roleId);

    /** Serialises token issuing for one account. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> lockById(@Param("id") Long id);
}
