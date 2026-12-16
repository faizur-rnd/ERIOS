package com.retail.platform.security;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.identity.*;
import com.retail.platform.organization.Country;
import com.retail.platform.organization.LegalEntity;
import com.retail.platform.organization.Region;
import com.retail.platform.stores.Store;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthorizationService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRoleRepository userRoleRepository;
    private final CrossStorePermissionRepository crossStorePermissionRepository;
    private final AuditService auditService;
    private final StoreRepository storeRepository;

    /**
     * Check if user has a specific permission within a given scope
     */
    public boolean hasPermission(String permissionCode, ScopeType scopeType, UUID scopeId) {
        UUID userId = getCurrentUserId();
        UUID tenantId = getCurrentTenantId();

        if (userId == null || tenantId == null) {
            auditAuthorizationDecision(userId, tenantId, permissionCode, scopeType, scopeId, false, "No user/tenant context");
            return false;
        }

        // Check direct user role assignments
        boolean granted = checkUserRoles(userId, tenantId, permissionCode, scopeType, scopeId);

        // Check cross-store permissions
        if (!granted) {
            granted = checkCrossStorePermissions(userId, tenantId, permissionCode, scopeType, scopeId);
        }

        // Check tenant-wide roles
        if (!granted && scopeType != ScopeType.TENANT && scopeType != ScopeType.PLATFORM) {
            granted = checkUserRoles(userId, tenantId, permissionCode, ScopeType.TENANT, null);
        }

        // Check platform roles
        if (!granted) {
            granted = checkUserRoles(userId, tenantId, permissionCode, ScopeType.PLATFORM, null);
        }

        auditAuthorizationDecision(userId, tenantId, permissionCode, scopeType, scopeId, granted,
            granted ? "Permission granted" : "Permission denied");

        return granted;
    }

    /**
     * Check if user has any of the given permissions
     */
    public boolean hasAnyPermission(List<String> permissionCodes, ScopeType scopeType, UUID scopeId) {
        return permissionCodes.stream().anyMatch(code -> hasPermission(code, scopeType, scopeId));
    }

    /**
     * Check if user has all of the given permissions
     */
    public boolean hasAllPermissions(List<String> permissionCodes, ScopeType scopeType, UUID scopeId) {
        return permissionCodes.stream().allMatch(code -> hasPermission(code, scopeType, scopeId));
    }

    /**
     * Check store-level access
     */
    public boolean canAccessStore(UUID storeId) {
        UUID userId = getCurrentUserId();
        UUID tenantId = getCurrentTenantId();

        if (userId == null || tenantId == null) {
            return false;
        }

        // Resolve ownership before evaluating assignments or roles. A valid assignment
        // must never make a store from another tenant accessible.
        Store store = storeRepository.findById(storeId).orElse(null);
        if (store == null || store.getTenant() == null ||
            !Objects.equals(store.getTenant().getId(), tenantId)) {
            return false;
        }

        // Direct store assignment
        boolean assigned = userRepository.isUserAssignedToStore(userId, storeId);

        // Region-level access
        if (!assigned) {
            if (store.getRegion() != null) {
                assigned = userRepository.isUserAssignedToRegion(userId, store.getRegion().getId());
            }
        }

        // Country-level access
        if (!assigned) {
            if (store.getRegion() != null && store.getRegion().getCountry() != null) {
                assigned = userRepository.isUserAssignedToCountry(userId, store.getRegion().getCountry().getId());
            }
        }

        // Legal entity access
        if (!assigned) {
            if (store.getLegalEntity() != null) {
                assigned = userRepository.isUserAssignedToLegalEntity(userId, store.getLegalEntity().getId());
            }
        }

        // Cross-store permission
        if (!assigned) {
            assigned = crossStorePermissionRepository.existsActivePermission(
                userId, "stores:read", ScopeType.STORE, storeId);
        }

        // Role-based access
        if (!assigned) {
            assigned = hasRoleInScope("STORE_MANAGER", ScopeType.STORE, storeId) ||
                       (store.getRegion() != null && hasRoleInScope("REGIONAL_MANAGER", ScopeType.REGION, store.getRegion().getId())) ||
                       (store.getRegion() != null && store.getRegion().getCountry() != null &&
                           hasRoleInScope("COUNTRY_MANAGER", ScopeType.COUNTRY, store.getRegion().getCountry().getId())) ||
                       hasRoleInScope("TENANT_ADMIN", ScopeType.TENANT, null) ||
                       hasRoleInScope("PLATFORM_SUPER_ADMIN", ScopeType.PLATFORM, null);
        }

        return assigned;
    }

    /**
     * Get all stores user can access
     */
    public List<UUID> getAccessibleStoreIds() {
        UUID userId = getCurrentUserId();
        UUID tenantId = getCurrentTenantId();

        if (userId == null || tenantId == null) {
            return Collections.emptyList();
        }

        Set<UUID> storeIds = new HashSet<>();

        // Direct assignments
        storeIds.addAll(userRepository.getUserStoreAssignments(userId));

        // Region assignments
        List<UUID> regionIds = userRepository.getUserRegionAssignments(userId);
        for (UUID regionId : regionIds) {
            storeIds.addAll(userRepository.getStoresInRegion(regionId));
        }

        // Country assignments
        List<UUID> countryIds = userRepository.getUserCountryAssignments(userId);
        for (UUID countryId : countryIds) {
            storeIds.addAll(userRepository.getStoresInCountry(countryId));
        }

        // Legal entity assignments
        List<UUID> legalEntityIds = userRepository.getUserLegalEntityAssignments(userId);
        for (UUID legalEntityId : legalEntityIds) {
            storeIds.addAll(userRepository.getStoresInLegalEntity(legalEntityId));
        }

        // Cross-store permissions
        storeIds.addAll(crossStorePermissionRepository.getGrantedStoreIds(userId, "stores:read", ScopeType.STORE));

        // Admin roles get all stores in tenant
        if (hasRoleInScope("TENANT_ADMIN", ScopeType.TENANT, null) ||
            hasRoleInScope("PLATFORM_SUPER_ADMIN", ScopeType.PLATFORM, null)) {
            storeIds.addAll(userRepository.getAllStoresInTenant(tenantId));
        }

        return storeRepository.findAllById(storeIds).stream()
            .filter(store -> store.getTenant() != null && Objects.equals(store.getTenant().getId(), tenantId))
            .map(Store::getId)
            .collect(Collectors.toList());
    }

    /**
     * Resolve all permissions for current user
     */
    public Set<String> resolvePermissions() {
        UUID userId = getCurrentUserId();
        UUID tenantId = getCurrentTenantId();

        if (userId == null || tenantId == null) {
            return Collections.emptySet();
        }

        Set<String> permissions = new HashSet<>();

        // Get all active user roles
        List<UserRole> userRoles = userRoleRepository.findActiveByUserId(userId);
        for (UserRole ur : userRoles) {
            List<RolePermission> rolePermissions = roleRepository.getPermissionsForRole(ur.getRole().getId());
            for (RolePermission rp : rolePermissions) {
                if (matchesScope(rp, ur)) {
                    permissions.add(rp.getPermission().getCode());
                }
            }
        }

        // Get cross-store permissions
        List<CrossStorePermission> crossStorePermissions = crossStorePermissionRepository
            .findActiveByUserId(userId);
        for (CrossStorePermission csp : crossStorePermissions) {
            permissions.add(csp.getPermissionCode());
        }

        return permissions;
    }

    /**
     * Resolve all permissions for a specific user in a tenant
     */
    public Set<String> resolvePermissions(UUID userId, UUID tenantId) {
        if (userId == null || tenantId == null) {
            return Set.of();
        }

        Set<String> permissions = new HashSet<>();

        // Get all active user roles
        List<UserRole> userRoles = userRoleRepository.findActiveByUserId(userId);
        for (UserRole ur : userRoles) {
            List<RolePermission> rolePermissions = roleRepository.getPermissionsForRole(ur.getRole().getId());
            for (RolePermission rp : rolePermissions) {
                if (matchesScope(rp, ur)) {
                    permissions.add(rp.getPermission().getCode());
                }
            }
        }

        // Get cross-store permissions
        List<CrossStorePermission> crossStorePermissions = crossStorePermissionRepository
            .findActiveByUserId(userId);
        for (CrossStorePermission csp : crossStorePermissions) {
            permissions.add(csp.getPermissionCode());
        }

        return permissions;
    }

    /**
     * Get role codes for a user
     */
    public List<String> getUserRoleCodes(UUID userId) {
        if (userId == null) {
            return List.of();
        }
        return userRoleRepository.findActiveByUserId(userId).stream()
            .map(ur -> ur.getRole().getCode())
            .toList();
    }

    /**
     * Validate user membership in tenant
     * Ensures user belongs to the current tenant context
     */
    public boolean validateUserMembership(UUID userId, UUID tenantId) {
        if (userId == null || tenantId == null) {
            return false;
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return false;
        }

        // User must belong to the tenant
        if (!Objects.equals(user.getTenant().getId(), tenantId)) {
            return false;
        }

        // User must be active
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            return false;
        }

        return true;
    }

    /**
     * Validate store assignment for user
     * Ensures user has a valid, active assignment to the store
     */
    public boolean validateStoreAssignment(UUID userId, UUID storeId) {
        if (userId == null || storeId == null) {
            return false;
        }

        java.util.Optional<UserStoreAssignment> assignmentOpt = userRepository.findActiveStoreAssignment(userId, storeId);
        if (assignmentOpt.isEmpty()) {
            return false;
        }

        UserStoreAssignment assignment = assignmentOpt.get();

        // Check validity dates
        Instant now = Instant.now();
        if (assignment.getValidFrom().isAfter(now)) {
            return false;
        }
        if (assignment.getValidTo() != null && assignment.getValidTo().isBefore(now)) {
            return false;
        }

        // Must be active
        if (!assignment.getActive()) {
            return false;
        }

        return true;
    }

    /**
     * Validate tenant ownership check
     * Only tenant owners or admins can perform certain operations
     */
    public boolean isTenantOwner(UUID userId, UUID tenantId) {
        if (userId == null || tenantId == null) {
            return false;
        }

        // Check for OWNER role in tenant scope
        return userRoleRepository.existsActiveRoleForUserInScope(userId, "OWNER", ScopeType.TENANT, tenantId) ||
               userRoleRepository.existsActiveRoleForUserInScope(userId, "TENANT_ADMIN", ScopeType.TENANT, tenantId);
    }

    /**
     * Default-deny authorization check
     * Returns false for any unresolved or unauthorized scope
     */
    public boolean defaultDenyAuthorization(String permissionCode, ScopeType scopeType, UUID scopeId) {
        // Default deny - explicit grant required
        return hasPermission(permissionCode, scopeType, scopeId);
    }

    /**
     * Check if user has a specific role in scope
     */
    public boolean hasRoleInScope(String roleCode, ScopeType scopeType, UUID scopeId) {
        UUID userId = getCurrentUserId();
        UUID tenantId = getCurrentTenantId();

        if (userId == null || tenantId == null) {
            return false;
        }

        return userRoleRepository.existsActiveRoleForUserInScope(userId, roleCode, scopeType, scopeId);
    }

    private boolean checkUserRoles(UUID userId, UUID tenantId, String permissionCode,
                                   ScopeType scopeType, UUID scopeId) {
        List<UserRole> userRoles = userRoleRepository.findActiveByUserIdAndScope(userId, scopeType, scopeId);

        for (UserRole ur : userRoles) {
            List<RolePermission> rolePermissions = roleRepository.getPermissionsForRole(ur.getRole().getId());
            for (RolePermission rp : rolePermissions) {
                if (rp.getPermission().getCode().equals(permissionCode) && matchesScope(rp, ur)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean checkCrossStorePermissions(UUID userId, UUID tenantId, String permissionCode,
                                               ScopeType scopeType, UUID scopeId) {
        return crossStorePermissionRepository.existsActivePermission(userId, permissionCode, scopeType, scopeId);
    }

    private boolean matchesScope(RolePermission rp, UserRole ur) {
        // Role permission scope must match or be broader than user role scope
        if (rp.getScopeType() == ur.getScopeType() &&
            Objects.equals(rp.getScopeId(), ur.getScopeId())) {
            return true;
        }
        // Tenant-wide role permission covers all tenant scopes
        if (rp.getScopeType() == ScopeType.TENANT && rp.getScopeId() == null) {
            return true;
        }
        // Platform role permission covers everything
        if (rp.getScopeType() == ScopeType.PLATFORM && rp.getScopeId() == null) {
            return true;
        }
        return false;
    }

    private void auditAuthorizationDecision(UUID userId, UUID tenantId, String permissionCode,
                                            ScopeType scopeType, UUID scopeId, boolean granted, String reason) {
        if (auditService != null) {
            auditService.logAuthorizationEvent(userId, tenantId, permissionCode, scopeType, scopeId, granted, reason);
        }
    }

    private UUID getCurrentUserId() {
        return TenantContext.getCurrentUserIdAsUuid();
    }

    private UUID getCurrentTenantId() {
        return TenantContext.getCurrentTenantIdAsUuid();
    }

    // ============================================================================
    // Supporting Types
    // ============================================================================

    public enum ScopeType {
        PLATFORM, TENANT, COUNTRY, REGION, LEGAL_ENTITY, STORE, DEPARTMENT
    }
}
