package com.edgareldy.springsecuritytutorial.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import static org.assertj.core.api.Assertions.assertThat;

import com.edgareldy.springsecuritytutorial.entity.Permission;
import com.edgareldy.springsecuritytutorial.entity.Role;
import com.edgareldy.springsecuritytutorial.entity.User;
import jakarta.persistence.EntityManager;
import java.util.HashSet;
import java.util.Set;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.GrantedAuthority;

/**
 * {@code @DataJpaTest} for {@link UserRepository}, backed by a real
 * PostgreSQL instance via Testcontainers.
 * <p>
 * Created by edgar.muhamyangabo on 7/9/26
 * Author : edgar.muhamyangabo
 * Date : 7/9/26
 * Project : spring-security-tutorial
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(RepositoryTestcontainersConfiguration.class)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PermissionRepository permissionRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        userRepository.save(User.builder()
                .firstName("Ada").lastName("Lovelace").email("ada@example.com")
                .password("hashed").enabled(true).accountLocked(false).build());
        userRepository.save(User.builder()
                .firstName("Grace").lastName("Hopper").email("grace@example.com")
                .password("hashed").enabled(true).accountLocked(false).build());
    }

    @Test
    void _01_ShouldReturnMatchingUser_WhenFindingByEmail() {
        assertThat(userRepository.findByEmailIgnoreCase("ada@example.com"))
                .isPresent()
                .get()
                .extracting(User::getLastName)
                .isEqualTo("Lovelace");
    }

    @Test
    void _02_ShouldMatchEmail_WhenCaseDiffers() {
        assertThat(userRepository.findByEmailIgnoreCase("GRACE@EXAMPLE.COM"))
                .isPresent()
                .get()
                .extracting(User::getFirstName)
                .isEqualTo("Grace");
    }

    @Test
    void _03_ShouldReflectCurrentData_WhenCheckingEmailExists() {
        assertThat(userRepository.existsByEmailIgnoreCase("grace@example.com")).isTrue();
        assertThat(userRepository.existsByEmailIgnoreCase("unknown@example.com")).isFalse();
    }

    @Test
    void _04_ShouldFetchRolesAndPermissionsEagerly_WhenFindingByEmailIgnoringCaseThenDetaching() {
        Permission permission = permissionRepository.save(Permission.builder().resource("REPORT").action("CREATE").build());
        Role role = roleRepository.save(Role.builder()
                .roleName("AUDITOR")
                .permissions(new HashSet<>(Set.of(permission)))
                .build());
        User admin = userRepository.save(User.builder()
                .firstName("Grace").lastName("Hopper").email("admin@example.com")
                .password("hashed").enabled(true).accountLocked(false).roles(Set.of(role)).build());
        entityManager.flush();
        entityManager.clear();

        User found = userRepository.findByEmailIgnoreCase("admin@example.com").orElseThrow();
        entityManager.clear();

        assertThat(found.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_AUDITOR", "PERMISSION_REPORT:CREATE");
    }

    @Test
    void _05_ShouldKeepRolesAndPermissionsUsable_WhenUserDetached() {
        Permission permission = permissionRepository.save(Permission.builder().resource("REPORT").action("READ").build());
        Role role = roleRepository.save(Role.builder()
                .roleName("AUDITOR")
                .permissions(new HashSet<>(Set.of(permission)))
                .build());
        User user = userRepository.findByEmailIgnoreCase("ada@example.com").orElseThrow();
        user.setRoles(new HashSet<>(Set.of(role)));
        userRepository.save(user);
        entityManager.flush();
        entityManager.clear();

        User reloaded = userRepository.findById(user.getId()).orElseThrow();

        assertThat(reloaded.getRoles()).extracting(Role::getRoleName).containsExactly("AUDITOR");
        assertThat(reloaded.getRoles().iterator().next().getPermissions())
                .extracting(Permission::getResource, Permission::getAction)
                .containsExactly(Tuple.tuple("REPORT", "READ"));
    }

    @Test
    void _05_ShouldDeleteOwnedTokens_WhenUserIsDeleted() {
        User user = userRepository.findByEmailIgnoreCase("ada@example.com").orElseThrow();
        jdbcTemplate.update("INSERT INTO activation_tokens (user_id, token, created_at) VALUES (?, 't', NOW())",
                user.getId());

        userRepository.delete(user);
        userRepository.flush();

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM activation_tokens", Long.class)).isZero();
    }
}
