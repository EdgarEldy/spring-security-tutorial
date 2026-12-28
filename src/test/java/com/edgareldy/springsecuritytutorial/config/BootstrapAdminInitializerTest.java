package com.edgareldy.springsecuritytutorial.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.edgareldy.springsecuritytutorial.entity.Role;
import com.edgareldy.springsecuritytutorial.entity.User;
import com.edgareldy.springsecuritytutorial.repository.RoleRepository;
import com.edgareldy.springsecuritytutorial.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Unit tests for {@link BootstrapAdminInitializer}.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@ExtendWith(MockitoExtension.class)
class BootstrapAdminInitializerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    void _01_ShouldDoNothing_WhenCredentialsAreNotConfigured() {
        initializer("", "").run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    void _02_ShouldDoNothing_WhenTheAccountExists() {
        when(userRepository.existsByEmailIgnoreCase("admin@example.com")).thenReturn(true);

        initializer("admin@example.com", "Test-only-1").run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    void _03_ShouldCreateAnEnabledAdmin_WhenConfigured() {
        when(roleRepository.findByRoleNameIgnoreCase("ADMIN"))
                .thenReturn(Optional.of(Role.builder().id(1L).roleName("ADMIN").build()));
        when(passwordEncoder.encode("Test-only-1")).thenReturn("hashed");

        initializer("admin@example.com", "Test-only-1").run(null);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().isEnabled()).isTrue();
        assertThat(saved.getValue().getPassword()).isEqualTo("hashed");
        assertThat(saved.getValue().getRoles()).extracting(Role::getRoleName).containsExactly("ADMIN");
    }

    private BootstrapAdminInitializer initializer(String email, String password) {
        return new BootstrapAdminInitializer(userRepository, roleRepository, passwordEncoder, email, password);
    }
}
