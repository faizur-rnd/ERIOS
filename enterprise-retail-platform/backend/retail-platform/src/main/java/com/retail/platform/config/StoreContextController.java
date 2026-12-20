package com.retail.platform.config;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.identity.User;
import com.retail.platform.identity.UserRepository;
import com.retail.platform.stores.Store;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.security.AuthorizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/user/store-context")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Store Context", description = "Endpoints for managing user store context selection")
public class StoreContextController {

    private final UserRepository userRepository;
    private final StoreRepository storeRepository;
    private final AuthorizationService authorizationService;

    @GetMapping("/authorized-stores")
    @Operation(summary = "Get authorized stores", description = "Returns a list of stores the current user is authorized to access")
    public ResponseEntity<ApiResponse<List<StoreDto>>> getAuthorizedStores() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String userIdStr = TenantContext.getCurrentUserId();
        if (userIdStr == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<UUID> accessibleStoreIds = authorizationService.getAccessibleStoreIds();
        List<Store> stores = accessibleStoreIds.isEmpty()
                ? Collections.emptyList()
                : storeRepository.findAllById(accessibleStoreIds).stream()
                        .filter(store -> store.getTenant() != null && Objects.equals(store.getTenant().getId(), tenantId))
                        .collect(Collectors.toList());

        List<StoreDto> dtos = stores.stream()
                .map(store -> StoreDto.builder()
                        .storeId(store.getId())
                        .storeCode(store.getCode())
                        .storeName(store.getName())
                        .regionId(store.getRegion() != null ? store.getRegion().getId() : null)
                        .countryId(store.getRegion() != null && store.getRegion().getCountry() != null ? store.getRegion().getCountry().getId() : null)
                        .build())
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.success(dtos));
    }

    @PostMapping("/select")
    @Operation(summary = "Select store context", description = "Sets the current store context for the user session")
    public ResponseEntity<ApiResponse<StoreContextDto>> selectStore(@RequestBody StoreSelectionRequest request) {
        String userIdStr = TenantContext.getCurrentUserId();
        if (userIdStr == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        UUID storeId = request != null ? request.getStoreId() : null;
        if (tenantId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (storeId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiResponse.error("BAD_REQUEST", "storeId is required"));
        }

        // Enforce store-level authorization and tenant ownership before updating context
        if (!authorizationService.canAccessStore(storeId)) {
            log.warn("Unauthorized store context selection attempt by user {} for store {}", userIdStr, storeId);
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("FORBIDDEN", "Access denied to the requested store"));
        }

        Store store = storeRepository.findById(storeId)
                .filter(s -> s.getTenant() != null && Objects.equals(s.getTenant().getId(), tenantId))
                .orElseThrow(() -> new IllegalArgumentException("Store not found"));

        TenantContext.setCurrentStoreId(storeId.toString());
        if (store.getRegion() != null) {
            TenantContext.setCurrentRegionId(store.getRegion().getId().toString());
            if (store.getRegion().getCountry() != null) {
                TenantContext.setCurrentCountryId(store.getRegion().getCountry().getId().toString());
            }
        }
        if (store.getLegalEntity() != null) {
            TenantContext.setCurrentLegalEntityId(store.getLegalEntity().getId().toString());
        }

        StoreContextDto context = StoreContextDto.builder()
                .storeId(store.getId())
                .storeCode(store.getCode())
                .storeName(store.getName())
                .regionId(store.getRegion() != null ? store.getRegion().getId() : null)
                .countryId(store.getRegion() != null && store.getRegion().getCountry() != null ? store.getRegion().getCountry().getId() : null)
                .legalEntityId(store.getLegalEntity() != null ? store.getLegalEntity().getId() : null)
                .build();

        return ResponseEntity.ok(ApiResponse.success(context));
    }

    @GetMapping("/current")
    @Operation(summary = "Get current store context", description = "Returns the currently active store context")
    public ResponseEntity<ApiResponse<StoreContextDto>> getCurrent() {
        UUID storeId = TenantContext.getCurrentStoreIdAsUuid();
        if (storeId == null) {
            return ResponseEntity.ok(ApiResponse.success(null));
        }

        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null || !authorizationService.canAccessStore(storeId)) {
            return ResponseEntity.ok(ApiResponse.success(null));
        }

        Store store = storeRepository.findById(storeId)
                .filter(s -> s.getTenant() != null && Objects.equals(s.getTenant().getId(), tenantId))
                .orElse(null);
        if (store == null) {
            return ResponseEntity.ok(ApiResponse.success(null));
        }

        StoreContextDto context = StoreContextDto.builder()
                .storeId(store.getId())
                .storeCode(store.getCode())
                .storeName(store.getName())
                .regionId(store.getRegion() != null ? store.getRegion().getId() : null)
                .countryId(store.getRegion() != null && store.getRegion().getCountry() != null ? store.getRegion().getCountry().getId() : null)
                .legalEntityId(store.getLegalEntity() != null ? store.getLegalEntity().getId() : null)
                .build();

        return ResponseEntity.ok(ApiResponse.success(context));
    }

    @PostMapping("/clear")
    @Operation(summary = "Clear store context", description = "Clears the current store context")
    public ResponseEntity<ApiResponse<Void>> clear() {
        TenantContext.setCurrentStoreId(null);
        TenantContext.setCurrentRegionId(null);
        TenantContext.setCurrentCountryId(null);
        TenantContext.setCurrentLegalEntityId(null);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @Data
    @Builder
    public static class StoreDto {
        private UUID storeId;
        private String storeCode;
        private String storeName;
        private UUID regionId;
        private UUID countryId;
    }

    @Data
    @Builder
    public static class StoreContextDto {
        private UUID storeId;
        private String storeCode;
        private String storeName;
        private UUID regionId;
        private UUID countryId;
        private UUID legalEntityId;
    }

    @Data
    public static class StoreSelectionRequest {
        private UUID storeId;
    }
}