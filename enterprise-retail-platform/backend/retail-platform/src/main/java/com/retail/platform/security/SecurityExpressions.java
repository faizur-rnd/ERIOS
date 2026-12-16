package com.retail.platform.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component("authz")
public class SecurityExpressions {

    private final AuthorizationService authorizationService;

    public SecurityExpressions(AuthorizationService authorizationService) {
        this.authorizationService = authorizationService;
    }

    /**
     * Check if current user has a specific permission
     * Usage: @PreAuthorize("@authz.hasPermission('stores:read', 'STORE', #storeId)")
     */
    public boolean hasPermission(String permissionCode, String scopeType, String scopeId) {
        AuthorizationService.ScopeType scope = AuthorizationService.ScopeType.valueOf(scopeType.toUpperCase());
        UUID scopeIdUuid = scopeId != null ? UUID.fromString(scopeId) : null;
        return authorizationService.hasPermission(permissionCode, scope, scopeIdUuid);
    }

    /**
     * Check if current user has a specific permission with UUID scopeId
     * Usage: @PreAuthorize("@authz.hasPermission('stores:read', 'STORE', #storeId)")
     */
    public boolean hasPermission(String permissionCode, String scopeType, UUID scopeId) {
        AuthorizationService.ScopeType scope = AuthorizationService.ScopeType.valueOf(scopeType.toUpperCase());
        return authorizationService.hasPermission(permissionCode, scope, scopeId);
    }

    /**
     * Check if current user has any of the given permissions
     * Usage: @PreAuthorize("@authz.hasAnyPermission({'stores:read', 'stores:write'}, 'STORE', #storeId)")
     */
    public boolean hasAnyPermission(String[] permissionCodes, String scopeType, String scopeId) {
        AuthorizationService.ScopeType scope = AuthorizationService.ScopeType.valueOf(scopeType.toUpperCase());
        UUID scopeIdUuid = scopeId != null ? UUID.fromString(scopeId) : null;
        return authorizationService.hasAnyPermission(List.of(permissionCodes), scope, scopeIdUuid);
    }

    /**
     * Check if current user has all of the given permissions
     * Usage: @PreAuthorize("@authz.hasAllPermissions({'stores:read', 'inventory:read'}, 'STORE', #storeId)")
     */
    public boolean hasAllPermissions(String[] permissionCodes, String scopeType, String scopeId) {
        AuthorizationService.ScopeType scope = AuthorizationService.ScopeType.valueOf(scopeType.toUpperCase());
        UUID scopeIdUuid = scopeId != null ? UUID.fromString(scopeId) : null;
        return authorizationService.hasAllPermissions(List.of(permissionCodes), scope, scopeIdUuid);
    }

    /**
     * Check if current user can access a specific store
     * Usage: @PreAuthorize("@authz.canAccessStore(#storeId)")
     */
    public boolean canAccessStore(String storeId) {
        return authorizationService.canAccessStore(UUID.fromString(storeId));
    }

    /**
     * Check if current user can access a specific store
     * Usage: @PreAuthorize("@authz.canAccessStore(#storeId)")
     */
    public boolean canAccessStore(UUID storeId) {
        return authorizationService.canAccessStore(storeId);
    }

    /**
     * Check if current user has a specific role in scope
     * Usage: @PreAuthorize("@authz.hasRole('STORE_MANAGER', 'STORE', #storeId)")
     */
    public boolean hasRole(String roleCode, String scopeType, String scopeId) {
        AuthorizationService.ScopeType scope = AuthorizationService.ScopeType.valueOf(scopeType.toUpperCase());
        UUID scopeIdUuid = scopeId != null ? UUID.fromString(scopeId) : null;
        return authorizationService.hasRoleInScope(roleCode, scope, scopeIdUuid);
    }

    /**
     * Check if current user has a specific role in scope
     * Usage: @PreAuthorize("@authz.hasRole('STORE_MANAGER', 'STORE', #storeId)")
     */
    public boolean hasRole(String roleCode, String scopeType, UUID scopeId) {
        AuthorizationService.ScopeType scope = AuthorizationService.ScopeType.valueOf(scopeType.toUpperCase());
        return authorizationService.hasRoleInScope(roleCode, scope, scopeId);
    }

    /**
     * Check if current user has any of the given roles in scope
     * Usage: @PreAuthorize("@authz.hasAnyRole({'STORE_MANAGER', 'REGIONAL_MANAGER'}, 'STORE', #storeId)")
     */
    public boolean hasAnyRole(String[] roleCodes, String scopeType, String scopeId) {
        AuthorizationService.ScopeType scope = AuthorizationService.ScopeType.valueOf(scopeType.toUpperCase());
        UUID scopeIdUuid = scopeId != null ? UUID.fromString(scopeId) : null;

        for (String roleCode : roleCodes) {
            if (authorizationService.hasRoleInScope(roleCode, scope, scopeIdUuid)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Check if current user is a platform super admin
     * Usage: @PreAuthorize("@authz.isPlatformSuperAdmin()")
     */
    public boolean isPlatformSuperAdmin() {
        return authorizationService.hasRoleInScope("PLATFORM_SUPER_ADMIN", AuthorizationService.ScopeType.PLATFORM, null);
    }

    /**
     * Check if current user is a tenant admin
     * Usage: @PreAuthorize("@authz.isTenantAdmin()")
     */
    public boolean isTenantAdmin() {
        return authorizationService.hasRoleInScope("TENANT_ADMIN", AuthorizationService.ScopeType.TENANT, null) ||
               isPlatformSuperAdmin();
    }

    /**
     * Check if current user is a country manager
     * Usage: @PreAuthorize("@authz.isCountryManager(#countryId)")
     */
    public boolean isCountryManager(String countryId) {
        return authorizationService.hasRoleInScope("COUNTRY_MANAGER", AuthorizationService.ScopeType.COUNTRY,
            countryId != null ? UUID.fromString(countryId) : null) || isTenantAdmin();
    }

    /**
     * Check if current user is a regional manager
     * Usage: @PreAuthorize("@authz.isRegionalManager(#regionId)")
     */
    public boolean isRegionalManager(String regionId) {
        return authorizationService.hasRoleInScope("REGIONAL_MANAGER", AuthorizationService.ScopeType.REGION,
            regionId != null ? UUID.fromString(regionId) : null) || isTenantAdmin();
    }

    /**
     * Check if current user is a store manager
     * Usage: @PreAuthorize("@authz.isStoreManager(#storeId)")
     */
    public boolean isStoreManager(String storeId) {
        return authorizationService.hasRoleInScope("STORE_MANAGER", AuthorizationService.ScopeType.STORE,
            storeId != null ? UUID.fromString(storeId) : null) || isTenantAdmin();
    }

    /**
     * Check if current user has access to current tenant
     * Usage: @PreAuthorize("@authz.isCurrentTenant(#tenantId)")
     */
    public boolean isCurrentTenant(String tenantId) {
        String currentTenantId = getCurrentTenantId();
        return currentTenantId != null && currentTenantId.equals(tenantId);
    }

    /**
     * Check if current user has access to current store
     * Usage: @PreAuthorize("@authz.isCurrentStore(#storeId)")
     */
    public boolean isCurrentStore(String storeId) {
        String currentStoreId = getCurrentStoreId();
        return currentStoreId != null && currentStoreId.equals(storeId);
    }

    /**
     * Get all permissions for current user
     * Usage: @ModelAttribute("permissions") Set<String> permissions = @authz.getPermissions()
     */
    public Set<String> getPermissions() {
        return authorizationService.resolvePermissions();
    }

    /**
     * Get all accessible store IDs for current user
     * Usage: @ModelAttribute("accessibleStores") List<UUID> stores = @authz.getAccessibleStoreIds()
     */
    public List<UUID> getAccessibleStoreIds() {
        return authorizationService.getAccessibleStoreIds();
    }

    /**
     * Check if request is for current user's own resources
     * Usage: @PreAuthorize("@authz.isSelf(#userId)")
     */
    public boolean isSelf(String userId) {
        String currentUserId = getCurrentUserId();
        return currentUserId != null && currentUserId.equals(userId);
    }

    /**
     * Check if request is for current user's own resources
     * Usage: @PreAuthorize("@authz.isSelf(#userId)")
     */
    public boolean isSelf(UUID userId) {
        String currentUserId = getCurrentUserId();
        return currentUserId != null && currentUserId.equals(userId.toString());
    }

    /**
     * Check if user has permission on any store in a region
     * Usage: @PreAuthorize("@authz.hasPermissionInRegion('stores:read', #regionId)")
     */
    public boolean hasPermissionInRegion(String permissionCode, String regionId) {
        UUID regionIdUuid = regionId != null ? UUID.fromString(regionId) : null;
        return authorizationService.hasPermission(permissionCode, AuthorizationService.ScopeType.REGION, regionIdUuid);
    }

    /**
     * Check if user has permission on any store in a country
     * Usage: @PreAuthorize("@authz.hasPermissionInCountry('stores:read', #countryId)")
     */
    public boolean hasPermissionInCountry(String permissionCode, String countryId) {
        UUID countryIdUuid = countryId != null ? UUID.fromString(countryId) : null;
        return authorizationService.hasPermission(permissionCode, AuthorizationService.ScopeType.COUNTRY, countryIdUuid);
    }

    /**
     * Check if user has permission on any store in a legal entity
     * Usage: @PreAuthorize("@authz.hasPermissionInLegalEntity('stores:read', #legalEntityId)")
     */
    public boolean hasPermissionInLegalEntity(String permissionCode, String legalEntityId) {
        UUID legalEntityIdUuid = legalEntityId != null ? UUID.fromString(legalEntityId) : null;
        return authorizationService.hasPermission(permissionCode, AuthorizationService.ScopeType.LEGAL_ENTITY, legalEntityIdUuid);
    }

    // ============================================================================
    // Helper methods to get context from SecurityContext
    // ============================================================================

    private String getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        JwtAuthenticationConverter.JwtPrincipal principal = JwtAuthenticationConverter.extractJwtPrincipal(auth);
        if (principal != null) {
            return principal.userId();
        }
        // Fallback to tenant context
        return org.springframework.util.StringUtils.hasText(
            com.retail.platform.tenancy.TenantContext.getCurrentUserId()) ?
            com.retail.platform.tenancy.TenantContext.getCurrentUserId() : null;
    }

    private String getCurrentTenantId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        JwtAuthenticationConverter.JwtPrincipal principal = JwtAuthenticationConverter.extractJwtPrincipal(auth);
        if (principal != null) {
            return principal.tenantId();
        }
        return com.retail.platform.tenancy.TenantContext.getCurrentTenantId();
    }

    private String getCurrentStoreId() {
        return com.retail.platform.tenancy.TenantContext.getCurrentStoreId();
    }
}