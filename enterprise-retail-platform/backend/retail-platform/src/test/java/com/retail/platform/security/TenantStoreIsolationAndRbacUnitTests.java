package com.retail.platform.security;

import com.retail.platform.identity.*;
import com.retail.platform.organization.Country;
import com.retail.platform.organization.LegalEntity;
import com.retail.platform.organization.Region;
import com.retail.platform.stores.Store;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantStoreIsolationAndRbacUnitTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PermissionRepository permissionRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    @Mock
    private CrossStorePermissionRepository crossStorePermissionRepository;

    @Mock
    private AuditService auditService;

    @Mock
    private StoreRepository storeRepository;

    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void validateUserMembership_returnsTrueForActiveUserInTenant() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();

        Tenant tenant = new Tenant();
        tenant.setId(tenantId);

        User user = new User();
        user.setId(userId);
        user.setTenant(tenant);
        user.setStatus("ACTIVE");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        AuthorizationService service = new AuthorizationService(
            userRepository, roleRepository, permissionRepository, userRoleRepository,
            crossStorePermissionRepository, auditService, storeRepository
        );

        boolean result = service.validateUserMembership(userId, tenantId);
        assertThat(result).isTrue();
    }

    @Test
    void validateUserMembership_returnsFalseForInactiveUser() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();

        Tenant tenant = new Tenant();
        tenant.setId(tenantId);

        User user = new User();
        user.setId(userId);
        user.setTenant(tenant);
        user.setStatus("INACTIVE");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        AuthorizationService service = new AuthorizationService(
            userRepository, roleRepository, permissionRepository, userRoleRepository,
            crossStorePermissionRepository, auditService, storeRepository
        );

        boolean result = service.validateUserMembership(userId, tenantId);
        assertThat(result).isFalse();
    }

    @Test
    void validateUserMembership_returnsFalseForCrossTenantUser() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        UUID otherTenantId = UUID.randomUUID();

        Tenant otherTenant = new Tenant();
        otherTenant.setId(otherTenantId);

        User user = new User();
        user.setId(userId);
        user.setTenant(otherTenant);
        user.setStatus("ACTIVE");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        AuthorizationService service = new AuthorizationService(
            userRepository, roleRepository, permissionRepository, userRoleRepository,
            crossStorePermissionRepository, auditService, storeRepository
        );

        boolean result = service.validateUserMembership(userId, tenantId);
        assertThat(result).isFalse();
    }

    @Test
    void validateStoreAssignment_returnsTrueForValidActiveAssignment() {
        UUID userId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        UserStoreAssignment assignment = new UserStoreAssignment();
        assignment.setActive(true);
        assignment.setValidFrom(Instant.now().minusSeconds(3600));
        assignment.setValidTo(Instant.now().plusSeconds(3600));

        when(userRepository.findActiveStoreAssignment(userId, storeId)).thenReturn(Optional.of(assignment));

        AuthorizationService service = new AuthorizationService(
            userRepository, roleRepository, permissionRepository, userRoleRepository,
            crossStorePermissionRepository, auditService, storeRepository
        );

        boolean result = service.validateStoreAssignment(userId, storeId);
        assertThat(result).isTrue();
    }

    @Test
    void validateStoreAssignment_returnsFalseForInactiveAssignment() {
        UUID userId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        UserStoreAssignment assignment = new UserStoreAssignment();
        assignment.setActive(false);
        assignment.setValidFrom(Instant.now().minusSeconds(3600));

        when(userRepository.findActiveStoreAssignment(userId, storeId)).thenReturn(Optional.of(assignment));

        AuthorizationService service = new AuthorizationService(
            userRepository, roleRepository, permissionRepository, userRoleRepository,
            crossStorePermissionRepository, auditService, storeRepository
        );

        boolean result = service.validateStoreAssignment(userId, storeId);
        assertThat(result).isFalse();
    }

    @Test
    void validateStoreAssignment_returnsFalseForExpiredAssignment() {
        UUID userId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        UserStoreAssignment assignment = new UserStoreAssignment();
        assignment.setActive(true);
        assignment.setValidFrom(Instant.now().minusSeconds(7200));
        assignment.setValidTo(Instant.now().minusSeconds(3600));

        when(userRepository.findActiveStoreAssignment(userId, storeId)).thenReturn(Optional.of(assignment));

        AuthorizationService service = new AuthorizationService(
            userRepository, roleRepository, permissionRepository, userRoleRepository,
            crossStorePermissionRepository, auditService, storeRepository
        );

        boolean result = service.validateStoreAssignment(userId, storeId);
        assertThat(result).isFalse();
    }

    @Test
    void isTenantOwner_returnsTrueForOwnerRole() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();

        when(userRoleRepository.existsActiveRoleForUserInScope(userId, "OWNER",
            AuthorizationService.ScopeType.TENANT, tenantId)).thenReturn(true);

        AuthorizationService service = new AuthorizationService(
            userRepository, roleRepository, permissionRepository, userRoleRepository,
            crossStorePermissionRepository, auditService, storeRepository
        );

        boolean result = service.isTenantOwner(userId, tenantId);
        assertThat(result).isTrue();
    }

    @Test
    void isTenantOwner_returnsTrueForTenantAdminRole() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();

        when(userRoleRepository.existsActiveRoleForUserInScope(userId, "OWNER",
            AuthorizationService.ScopeType.TENANT, tenantId)).thenReturn(false);
        when(userRoleRepository.existsActiveRoleForUserInScope(userId, "TENANT_ADMIN",
            AuthorizationService.ScopeType.TENANT, tenantId)).thenReturn(true);

        AuthorizationService service = new AuthorizationService(
            userRepository, roleRepository, permissionRepository, userRoleRepository,
            crossStorePermissionRepository, auditService, storeRepository
        );

        boolean result = service.isTenantOwner(userId, tenantId);
        assertThat(result).isTrue();
    }

    @Test
    void isTenantOwner_returnsFalseForRegularMember() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();

        when(userRoleRepository.existsActiveRoleForUserInScope(userId, "OWNER",
            AuthorizationService.ScopeType.TENANT, tenantId)).thenReturn(false);
        when(userRoleRepository.existsActiveRoleForUserInScope(userId, "TENANT_ADMIN",
            AuthorizationService.ScopeType.TENANT, tenantId)).thenReturn(false);

        AuthorizationService service = new AuthorizationService(
            userRepository, roleRepository, permissionRepository, userRoleRepository,
            crossStorePermissionRepository, auditService, storeRepository
        );

        boolean result = service.isTenantOwner(userId, tenantId);
        assertThat(result).isFalse();
    }

    @Test
    void defaultDenyAuthorization_returnsFalseWhenNoPermission() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        TenantContext.setCurrentUserId(userId.toString());
        TenantContext.setCurrentTenantId(tenantId.toString());

        lenient().when(userRoleRepository.findActiveByUserId(any())).thenReturn(List.of());
        lenient().when(userRoleRepository.findActiveByUserIdAndScope(any(), any(), any())).thenReturn(List.of());
        lenient().when(crossStorePermissionRepository.findActiveByUserId(any())).thenReturn(List.of());
        lenient().when(crossStorePermissionRepository.existsActivePermission(any(), any(), any(), any())).thenReturn(false);

        AuthorizationService service = new AuthorizationService(
            userRepository, roleRepository, permissionRepository, userRoleRepository,
            crossStorePermissionRepository, auditService, storeRepository
        );

        boolean result = service.defaultDenyAuthorization("stores:read",
            AuthorizationService.ScopeType.STORE, storeId);
        assertThat(result).isFalse();
    }

    @Test
    void canAccessStore_deniesStoreOwnedByAnotherTenantBeforeCheckingAssignments() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        UUID otherTenantId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();
        TenantContext.setCurrentUserId(userId.toString());
        TenantContext.setCurrentTenantId(tenantId.toString());
        Tenant foreignTenant = new Tenant();
        foreignTenant.setId(otherTenantId);
        Store foreignStore = new Store();
        foreignStore.setId(storeId);
        foreignStore.setTenant(foreignTenant);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(foreignStore));

        AuthorizationService service = new AuthorizationService(
            userRepository, roleRepository, permissionRepository, userRoleRepository,
            crossStorePermissionRepository, auditService, storeRepository
        );

        assertThat(service.canAccessStore(storeId)).isFalse();
        verify(userRepository, never()).isUserAssignedToStore(userId, storeId);
        verify(crossStorePermissionRepository, never()).existsActivePermission(
            userId, "stores:read", AuthorizationService.ScopeType.STORE, storeId);
    }
}
