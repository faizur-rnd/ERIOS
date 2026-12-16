package com.retail.platform.tenancy;

import java.util.UUID;

public final class TenantContext {

    private static final ThreadLocal<String> currentTenantId = new ThreadLocal<>();
    private static final ThreadLocal<String> currentUserId = new ThreadLocal<>();
    private static final ThreadLocal<String> currentStoreId = new ThreadLocal<>();
    private static final ThreadLocal<String> currentRegionId = new ThreadLocal<>();
    private static final ThreadLocal<String> currentCountryId = new ThreadLocal<>();
    private static final ThreadLocal<String> currentLegalEntityId = new ThreadLocal<>();
    private static final ThreadLocal<String> currentUserRoles = new ThreadLocal<>();
    private static final ThreadLocal<String> currentUserPermissions = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> currentCrossStoreRequest = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> currentBootstrapMode = new ThreadLocal<>();

    private TenantContext() {
    }

    // Bootstrap mode (strictly for controlled startup bootstrap transactions)
    public static void setBootstrapMode(boolean bootstrapMode) {
        if (bootstrapMode) {
            currentBootstrapMode.set(Boolean.TRUE);
        } else {
            currentBootstrapMode.remove();
        }
    }

    public static boolean isBootstrapMode() {
        return Boolean.TRUE.equals(currentBootstrapMode.get());
    }

    // Tenant ID
    public static void setCurrentTenantId(String tenantId) {
        currentTenantId.set(tenantId);
    }

    public static String getCurrentTenantId() {
        return currentTenantId.get();
    }

    public static UUID getCurrentTenantIdAsUuid() {
        String tenantId = currentTenantId.get();
        return tenantId != null ? UUID.fromString(tenantId) : null;
    }

    // User ID
    public static void setCurrentUserId(String userId) {
        currentUserId.set(userId);
    }

    public static String getCurrentUserId() {
        return currentUserId.get();
    }

    public static UUID getCurrentUserIdAsUuid() {
        String userId = currentUserId.get();
        return userId != null ? UUID.fromString(userId) : null;
    }

    // Store ID
    public static void setCurrentStoreId(String storeId) {
        currentStoreId.set(storeId);
    }

    /** Replace the complete organizational scope for a selected store. */
    public static void setStoreScope(String storeId, String regionId, String countryId, String legalEntityId) {
        setCurrentStoreId(storeId);
        setCurrentRegionId(regionId);
        setCurrentCountryId(countryId);
        setCurrentLegalEntityId(legalEntityId);
    }

    public static String getCurrentStoreId() {
        return currentStoreId.get();
    }

    public static UUID getCurrentStoreIdAsUuid() {
        String storeId = currentStoreId.get();
        return storeId != null ? UUID.fromString(storeId) : null;
    }

    // Region ID
    public static void setCurrentRegionId(String regionId) {
        currentRegionId.set(regionId);
    }

    public static String getCurrentRegionId() {
        return currentRegionId.get();
    }

    public static UUID getCurrentRegionIdAsUuid() {
        String regionId = currentRegionId.get();
        return regionId != null ? UUID.fromString(regionId) : null;
    }

    // Country ID
    public static void setCurrentCountryId(String countryId) {
        currentCountryId.set(countryId);
    }

    public static String getCurrentCountryId() {
        return currentCountryId.get();
    }

    public static UUID getCurrentCountryIdAsUuid() {
        String countryId = currentCountryId.get();
        return countryId != null ? UUID.fromString(countryId) : null;
    }

    // Legal Entity ID
    public static void setCurrentLegalEntityId(String legalEntityId) {
        currentLegalEntityId.set(legalEntityId);
    }

    public static String getCurrentLegalEntityId() {
        return currentLegalEntityId.get();
    }

    public static UUID getCurrentLegalEntityIdAsUuid() {
        String legalEntityId = currentLegalEntityId.get();
        return legalEntityId != null ? UUID.fromString(legalEntityId) : null;
    }

    // User Roles (comma-separated)
    public static void setCurrentUserRoles(String roles) {
        currentUserRoles.set(roles);
    }

    public static String getCurrentUserRoles() {
        return currentUserRoles.get();
    }

    // User Permissions (comma-separated)
    public static void setCurrentUserPermissions(String permissions) {
        currentUserPermissions.set(permissions);
    }

    public static String getCurrentUserPermissions() {
        return currentUserPermissions.get();
    }

    // Cross-store request flag
    public static void setCurrentCrossStoreRequest(boolean isCrossStore) {
        currentCrossStoreRequest.set(isCrossStore);
    }

    public static boolean isCurrentCrossStoreRequest() {
        Boolean val = currentCrossStoreRequest.get();
        return val != null && val;
    }

    // Clear all
    public static void clear() {
        currentTenantId.remove();
        currentUserId.remove();
        currentStoreId.remove();
        currentRegionId.remove();
        currentCountryId.remove();
        currentLegalEntityId.remove();
        currentUserRoles.remove();
        currentUserPermissions.remove();
        currentCrossStoreRequest.remove();
        currentBootstrapMode.remove();
    }

    public static boolean hasTenant() {
        return currentTenantId.get() != null;
    }

    public static boolean hasUser() {
        return currentUserId.get() != null;
    }

    public static boolean hasStore() {
        return currentStoreId.get() != null;
    }

    public static boolean hasRegion() {
        return currentRegionId.get() != null;
    }

    public static boolean hasCountry() {
        return currentCountryId.get() != null;
    }

    public static boolean hasLegalEntity() {
        return currentLegalEntityId.get() != null;
    }
}
