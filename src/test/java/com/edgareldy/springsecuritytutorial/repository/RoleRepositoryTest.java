package com.edgareldy.springsecuritytutorial.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.edgareldy.springsecuritytutorial.entity.Permission;
import com.edgareldy.springsecuritytutorial.entity.Role;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

/**
 * {@code @DataJpaTest} for {@link RoleRepository}, backed by a real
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
class RoleRepositoryTest {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PermissionRepository permissionRepository;

    private Permission permission;

    @BeforeEach
    void setUp() {
        permission = permissionRepository.save(Permission.builder().resource("REPORT").action("WRITE").build());
        roleRepository.save(Role.builder()
                .roleName("AUDITOR")
                .permissions(new HashSet<>(Set.of(permission)))
                .build());
    }

    @Test
    void _01_ShouldReturnMatchingRole_WhenFindingByRoleName() {
        assertThat(roleRepository.findByRoleNameIgnoreCase("auditor"))
                .isPresent()
                .get()
                .extracting(Role::getRoleName)
                .isEqualTo("AUDITOR");
    }

    @Test
    void _02_ShouldReflectCurrentData_WhenCheckingRoleNameExists() {
        assertThat(roleRepository.existsByRoleNameIgnoreCase("AUDITOR")).isTrue();
        assertThat(roleRepository.existsByRoleNameIgnoreCase("unknown")).isFalse();
    }

    @Test
    void _03_ShouldReturnTrue_WhenPermissionIsAssignedToRole() {
        assertThat(roleRepository.existsByPermissions_Id(permission.getId())).isTrue();
    }

    @Test
    void _04_ShouldReturnFalse_WhenPermissionIsUnassigned() {
        Permission other = permissionRepository.save(Permission.builder().resource("REPORT").action("DELETE").build());

        assertThat(roleRepository.existsByPermissions_Id(other.getId())).isFalse();
    }
}
