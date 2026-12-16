package com.retail.platform.stores;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.identity.User;
import com.retail.platform.identity.UserRepository;
import com.retail.platform.organization.LegalEntity;
import com.retail.platform.organization.Region;
import com.retail.platform.security.AuditService;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class StoreContextService {

    private final StoreRepository storeRepository;
    private final UserRepository userRepository;
    private final AuthorizationService authorizationService;
    private final AuditService auditService;

    // Thread-local storage for current store context
    private static final ThreadLocal<StoreController.StoreContextDto> currentContext = new ThreadLocal<>();

    // ============================================================================
    // Context Management
    // ============================================================================

    public StoreController.StoreContextDto getCurrentContext() {
        StoreController.StoreContextDto context = currentContext.get();

        if (context == null) {
            // Try to auto-select a store for the user
            context = autoSelectStore();
            if (context != null) {
                currentContext.set(context);
            }
        }

        return context;
    }

    @Transactional
    public StoreController.StoreContextDto switchContext(UUID storeId) {
        UUID userId = TenantContext.getCurrentUserIdAsUuid();
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();

        // Verify user has access to this store
        if (!authorizationService.canAccessStore(storeId)) {
            auditService.logSecurityEvent("STORE_SWITCH", "UNAUTHORIZED_STORE_ACCESS", "DENIED",
                "User attempted to switch to unauthorized store: " + storeId);
            throw new SecurityException("User does not have access to store: " + storeId);
        }

        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new IllegalArgumentException("Store not found: " + storeId));

        StoreController.StoreContextDto context = mapToContextDto(store);
        currentContext.set(context);

        // Update TenantContext for RLS
        applyStoreScope(store);

        log.info("Switched store context to: {} ({}) for user {}", store.getCode(), storeId, userId);
        auditService.logSecurityEvent("STORE_SWITCH", "STORE_CONTEXT_CHANGED", "SUCCESS",
            "Switched to store " + store.getCode() + " (" + storeId + ")");
        return context;
    }

    public List<StoreController.StoreContextDto.AccessibleStore> getAccessibleStores() {
        UUID userId = TenantContext.getCurrentUserIdAsUuid();
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();

        if (userId == null || tenantId == null) {
            return List.of();
        }

        List<UUID> accessibleStoreIds = authorizationService.getAccessibleStoreIds();
        List<Store> stores = storeRepository.findAllById(accessibleStoreIds);

        StoreController.StoreContextDto current = currentContext.get();
        UUID currentStoreId = current != null ? current.getStoreId() : null;

        return stores.stream()
            .map(store -> {
                StoreController.StoreContextDto.AccessibleStore dto = new StoreController.StoreContextDto.AccessibleStore();
                dto.setId(store.getId());
                dto.setCode(store.getCode());
                dto.setName(store.getName());
                dto.setStoreType(store.getStoreType().name());
                dto.setStatus(store.getStatus().name());
                dto.setRegionId(store.getRegion() != null ? store.getRegion().getId() : null);
                dto.setRegionName(store.getRegion() != null ? store.getRegion().getName() : null);
                dto.setCurrent(store.getId().equals(currentStoreId));
                return dto;
            })
            .sorted((a, b) -> {
                // Current store first
                if (a.isCurrent() && !b.isCurrent()) return -1;
                if (!a.isCurrent() && b.isCurrent()) return 1;
                // Then by name
                return a.getName().compareTo(b.getName());
            })
            .collect(Collectors.toList());
    }

    public void clearContext() {
        currentContext.remove();
    }

    // ============================================================================
    // Auto-selection
    // ============================================================================

    private StoreController.StoreContextDto autoSelectStore() {
        UUID userId = TenantContext.getCurrentUserIdAsUuid();
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();

        if (userId == null || tenantId == null) {
            return null;
        }

        List<UUID> accessibleStoreIds = authorizationService.getAccessibleStoreIds();

        if (accessibleStoreIds.isEmpty()) {
            return null;
        }

        // Prefer user's assigned store (direct assignment)
        Optional<UUID> assignedStoreId = userRepository.getUserStoreAssignments(userId).stream()
            .filter(accessibleStoreIds::contains)
            .findFirst();

        UUID selectedStoreId = assignedStoreId.orElse(accessibleStoreIds.get(0));
        return storeRepository.findById(selectedStoreId)
            .map(store -> {
                StoreController.StoreContextDto context = mapToContextDto(store);
                // Set TenantContext for RLS
                applyStoreScope(store);
                return context;
            })
            .orElse(null);
    }

    // ============================================================================
    // Helpers
    // ============================================================================

    private StoreController.StoreContextDto mapToContextDto(Store store) {
        StoreController.StoreContextDto dto = new StoreController.StoreContextDto();
        dto.setStoreId(store.getId());
        dto.setStoreCode(store.getCode());
        dto.setStoreName(store.getName());
        dto.setStoreType(store.getStoreType().name());
        dto.setRegionId(store.getRegion() != null ? store.getRegion().getId() : null);
        dto.setRegionName(store.getRegion() != null ? store.getRegion().getName() : null);
        dto.setLegalEntityId(store.getLegalEntity() != null ? store.getLegalEntity().getId() : null);
        dto.setLegalEntityName(store.getLegalEntity() != null ? store.getLegalEntity().getLegalName() : null);
        dto.setTenantId(store.getTenant().getId());
        dto.setTenantCode(store.getTenant().getCode());
        dto.setTenantName(store.getTenant().getName());
        return dto;
    }

    private void applyStoreScope(Store store) {
        String countryId = store.getRegion() != null && store.getRegion().getCountry() != null
            ? store.getRegion().getCountry().getId().toString() : null;
        TenantContext.setStoreScope(
            store.getId().toString(),
            store.getRegion() != null ? store.getRegion().getId().toString() : null,
            countryId,
            store.getLegalEntity() != null ? store.getLegalEntity().getId().toString() : null
        );
    }

    // ============================================================================
    // Request-scoped context (for web requests)
    // ============================================================================

    /**
     * Set context for current request (called from filter/interceptor)
     */
    public static void setRequestContext(StoreController.StoreContextDto context) {
        currentContext.set(context);
    }

    /**
     * Get context for current request
     */
    public static StoreController.StoreContextDto getRequestContext() {
        return currentContext.get();
    }

    /**
     * Clear request context (called after request completes)
     */
    public static void clearRequestContext() {
        currentContext.remove();
    }
}
