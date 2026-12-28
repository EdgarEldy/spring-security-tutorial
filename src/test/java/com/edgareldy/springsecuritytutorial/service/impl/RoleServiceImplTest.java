package com.edgareldy.springsecuritytutorial.service.impl;

import java.util.Set;
import com.edgareldy.springsecuritytutorial.dto.role.UpdateRolePermissionsRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.edgareldy.springsecuritytutorial.dto.role.RoleRequest;
import com.edgareldy.springsecuritytutorial.dto.role.RoleResponse;
import com.edgareldy.springsecuritytutorial.entity.Permission;
import com.edgareldy.springsecuritytutorial.entity.Role;
import com.edgareldy.springsecuritytutorial.exception.BusinessRuleException;
import com.edgareldy.springsecuritytutorial.exception.ResourceNotFoundException;
import com.edgareldy.springsecuritytutorial.mapper.RoleMapper;
import com.edgareldy.springsecuritytutorial.repository.PermissionRepository;
import com.edgareldy.springsecuritytutorial.repository.RoleRepository;
import com.edgareldy.springsecuritytutorial.repository.UserRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for {@link RoleServiceImpl}, with {@link RoleRepository},
 * {@link PermissionRepository}, {@link UserRepository}, and
 * {@link RoleMapper} mocked.
 * <p>
 * Created by edgar.muhamyangabo on 7/9/26
 * Author : edgar.muhamyangabo
 * Date : 7/9/26
 * Project : spring-security-tutorial
 */
@ExtendWith(MockitoExtension.class)
class RoleServiceImplTest {

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PermissionRepository permissionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleMapper roleMapper;

    @InjectMocks
    private RoleServiceImpl roleService;

    private Role role;
    private Permission permission;
    private RoleResponse roleResponse;

    @BeforeEach
    void setUp() {
        role = Role.builder().id(1L).roleName("ADMIN").permissions(new HashSet<>()).build();
        permission = Permission.builder().id(1L).resource("PRODUCT").action("WRITE").build();
        roleResponse = new RoleResponse(1L, "ADMIN", List.of());
    }

    @Test
    void _01_ShouldReturnMappedList_WhenListingRoles() {
        when(roleRepository.findAll()).thenReturn(List.of(role));
        when(roleMapper.toResponse(role)).thenReturn(roleResponse);

        assertThat(roleService.findAll()).containsExactly(roleResponse);
    }

    @Test
    void _02_ShouldSaveRole_WhenRoleNameUnused() {
        RoleRequest request = new RoleRequest("ADMIN");
        when(roleRepository.existsByRoleNameIgnoreCase("ADMIN")).thenReturn(false);
        when(roleMapper.toEntity(request)).thenReturn(role);
        when(roleRepository.save(role)).thenReturn(role);
        when(roleMapper.toResponse(role)).thenReturn(roleResponse);

        assertThat(roleService.create(request)).isEqualTo(roleResponse);
    }

    @Test
    void _03_ShouldThrowBusinessRule_WhenRoleNameAlreadyExists() {
        RoleRequest request = new RoleRequest("ADMIN");
        when(roleRepository.existsByRoleNameIgnoreCase("ADMIN")).thenReturn(true);

        assertThatThrownBy(() -> roleService.create(request))
                .isInstanceOf(BusinessRuleException.class);

        verify(roleRepository, never()).save(any());
    }

    @Test
    void _04_ShouldApplyNewName_WhenRoleNameUnused() {
        RoleRequest request = new RoleRequest("MODERATOR");
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(roleRepository.existsByRoleNameIgnoreCase("MODERATOR")).thenReturn(false);
        when(roleRepository.save(role)).thenReturn(role);
        when(roleMapper.toResponse(role)).thenReturn(new RoleResponse(1L, "MODERATOR", List.of()));

        assertThat(roleService.update(1L, request).roleName()).isEqualTo("MODERATOR");
    }

    @Test
    void _05_ShouldSkipUniquenessCheck_WhenNameUnchanged() {
        RoleRequest request = new RoleRequest("ADMIN");
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(roleRepository.save(role)).thenReturn(role);
        when(roleMapper.toResponse(role)).thenReturn(roleResponse);

        assertThat(roleService.update(1L, request)).isEqualTo(roleResponse);

        verify(roleRepository, never()).existsByRoleNameIgnoreCase(any());
    }

    @Test
    void _06_ShouldThrowBusinessRule_WhenNewNameUsedByAnotherRole() {
        RoleRequest request = new RoleRequest("MODERATOR");
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(roleRepository.existsByRoleNameIgnoreCase("MODERATOR")).thenReturn(true);

        assertThatThrownBy(() -> roleService.update(1L, request))
                .isInstanceOf(BusinessRuleException.class);

        verify(roleRepository, never()).save(any());
    }

    @Test
    void _07_ShouldRemoveRole_WhenRoleIsUnassigned() {
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(userRepository.existsByRoles_Id(1L)).thenReturn(false);

        roleService.delete(1L);

        verify(roleRepository).delete(role);
    }

    @Test
    void _08_ShouldThrowBusinessRule_WhenRoleAssignedToUser() {
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(userRepository.existsByRoles_Id(1L)).thenReturn(true);

        assertThatThrownBy(() -> roleService.delete(1L))
                .isInstanceOf(BusinessRuleException.class);

        verify(roleRepository, never()).delete(any());
    }

    @Test
    void _09_ShouldThrowNotFound_WhenDeletingMissingRole() {
        when(roleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> roleService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void _10_ShouldAddPermission_WhenPermissionNotAlreadyAssigned() {
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(permissionRepository.findById(1L)).thenReturn(Optional.of(permission));
        when(roleRepository.save(role)).thenReturn(role);
        when(roleMapper.toResponse(role)).thenReturn(roleResponse);

        roleService.assignPermission(1L, 1L);

        assertThat(role.getPermissions()).contains(permission);
    }

    @Test
    void _11_ShouldThrowBusinessRule_WhenPermissionAlreadyAssigned() {
        role.getPermissions().add(permission);
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(permissionRepository.findById(1L)).thenReturn(Optional.of(permission));

        assertThatThrownBy(() -> roleService.assignPermission(1L, 1L))
                .isInstanceOf(BusinessRuleException.class);

        verify(roleRepository, never()).save(any());
    }

    @Test
    void _12_ShouldThrowNotFound_WhenAssigningMissingPermission() {
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(permissionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> roleService.assignPermission(1L, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void _13_ShouldThrowNotFound_WhenAssigningPermissionToMissingRole() {
        when(roleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> roleService.assignPermission(99L, 1L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(permissionRepository, never()).findById(any());
    }

    @Test
    void _14_ShouldRemovePermission_WhenPermissionIsAssigned() {
        role.getPermissions().add(permission);
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(permissionRepository.findById(1L)).thenReturn(Optional.of(permission));
        when(roleRepository.save(role)).thenReturn(role);
        when(roleMapper.toResponse(role)).thenReturn(roleResponse);

        roleService.removePermission(1L, 1L);

        assertThat(role.getPermissions()).doesNotContain(permission);
    }

    @Test
    void _15_ShouldThrowBusinessRule_WhenPermissionNotAssigned() {
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(permissionRepository.findById(1L)).thenReturn(Optional.of(permission));

        assertThatThrownBy(() -> roleService.removePermission(1L, 1L))
                .isInstanceOf(BusinessRuleException.class);

        verify(roleRepository, never()).save(any());
    }

    @Test
    void _16_ShouldThrowNotFound_WhenRemovingPermissionFromMissingRole() {
        when(roleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> roleService.removePermission(99L, 1L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(permissionRepository, never()).findById(any());
    }

    @Test
    void _17_ShouldAddAndRemovePermissions_WhenUpdatingInBatch() {
        Permission old = Permission.builder().id(2L).resource("REPORT").action("READ").build();
        role.getPermissions().add(old);
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(permissionRepository.findAllById(Set.of(1L, 2L))).thenReturn(List.of(permission, old));
        when(roleRepository.save(role)).thenReturn(role);
        when(roleMapper.toResponse(role)).thenReturn(roleResponse);

        roleService.updatePermissions(1L, new UpdateRolePermissionsRequest(Set.of(1L), Set.of(2L)));

        assertThat(role.getPermissions()).containsExactly(permission);
    }

    @Test
    void _18_ShouldChangeNothing_WhenABatchNamesAMissingPermission() {
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(permissionRepository.findAllById(Set.of(9L))).thenReturn(List.of());

        assertThatThrownBy(() -> roleService.updatePermissions(1L, new UpdateRolePermissionsRequest(Set.of(9L), null)))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(roleRepository, never()).save(any());
    }
}
