package com.retail.platform.stores;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.common.PageResponse;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.tenancy.TenantContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/stores")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Stores", description = "Store management and context endpoints")
public class StoreController {

    private final StoreService storeService;
    private final StoreContextService storeContextService;
    private final AuthorizationService authorizationService;

    @GetMapping
    @Operation(summary = "List stores", description = "Get paginated list of stores accessible to current user")
    @PreAuthorize("@authz.hasPermission('stores:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<StoreDto>>> listStores(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String storeType,
            @RequestParam(required = false) UUID regionId,
            @RequestParam(required = false) UUID legalEntityId,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {

        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        Page<StoreDto> stores = storeService.findAccessibleStores(tenantId, status, storeType, regionId, legalEntityId, search, pageable);
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(stores)));
    }

    @GetMapping("/{storeId}")
    @Operation(summary = "Get store", description = "Get store details by ID")
    @PreAuthorize("@authz.canAccessStore(#storeId)")
    public ResponseEntity<ApiResponse<StoreDto>> getStore(@PathVariable UUID storeId) {
        StoreDto store = storeService.getStoreDto(storeId);
        return ResponseEntity.ok(ApiResponse.success(store));
    }

    @PostMapping
    @Operation(summary = "Create store", description = "Create a new store")
    @PreAuthorize("@authz.hasPermission('stores:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<StoreDto>> createStore(@Valid @RequestBody CreateStoreRequest request) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        StoreDto store = storeService.createStore(tenantId, request);
        return ResponseEntity.ok(ApiResponse.success(store));
    }

    @PutMapping("/{storeId}")
    @Operation(summary = "Update store", description = "Update store details")
    @PreAuthorize("@authz.canAccessStore(#storeId) and @authz.hasPermission('stores:write', 'STORE', #storeId)")
    public ResponseEntity<ApiResponse<StoreDto>> updateStore(@PathVariable UUID storeId, @Valid @RequestBody UpdateStoreRequest request) {
        StoreDto store = storeService.updateStore(storeId, request);
        return ResponseEntity.ok(ApiResponse.success(store));
    }

    @PatchMapping("/{storeId}/status")
    @Operation(summary = "Update store status", description = "Update store status (ACTIVE, INACTIVE, etc.)")
    @PreAuthorize("@authz.canAccessStore(#storeId) and @authz.hasPermission('stores:write', 'STORE', #storeId)")
    public ResponseEntity<ApiResponse<StoreDto>> updateStoreStatus(
            @PathVariable UUID storeId,
            @Valid @RequestBody UpdateStatusRequest request) {
        StoreDto store = storeService.updateStoreStatus(storeId, request.getStatus());
        return ResponseEntity.ok(ApiResponse.success(store));
    }

    @DeleteMapping("/{storeId}")
    @Operation(summary = "Delete store", description = "Soft delete a store")
    @PreAuthorize("@authz.hasPermission('stores:delete', 'TENANT', null) and @authz.canAccessStore(#storeId)")
    public ResponseEntity<ApiResponse<Void>> deleteStore(@PathVariable UUID storeId) {
        storeService.deleteStore(storeId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    // ============================================================================
    // Store Context Management
    // ============================================================================

    @GetMapping("/context/current")
    @Operation(summary = "Get current store context", description = "Get the currently selected store context")
    public ResponseEntity<ApiResponse<StoreContextDto>> getCurrentContext() {
        StoreContextDto context = storeContextService.getCurrentContext();
        return ResponseEntity.ok(ApiResponse.success(context));
    }

    @PostMapping("/context/switch")
    @Operation(summary = "Switch store context", description = "Switch to a different store context")
    public ResponseEntity<ApiResponse<StoreContextDto>> switchContext(@Valid @RequestBody SwitchContextRequest request) {
        StoreContextDto context = storeContextService.switchContext(request.getStoreId());
        return ResponseEntity.ok(ApiResponse.success(context));
    }

    @GetMapping("/context/accessible")
    @Operation(summary = "Get accessible stores for context switching", description = "Get list of stores user can switch to")
    public ResponseEntity<ApiResponse<List<StoreContextDto.AccessibleStore>>> getAccessibleStores() {
        List<StoreContextDto.AccessibleStore> stores = storeContextService.getAccessibleStores();
        return ResponseEntity.ok(ApiResponse.success(stores));
    }

    // ============================================================================
    // Store Assignments
    // ============================================================================

    @GetMapping("/{storeId}/assignments")
    @Operation(summary = "Get store assignments", description = "Get user assignments for a store")
    @PreAuthorize("@authz.canAccessStore(#storeId) and @authz.hasPermission('users:read', 'STORE', #storeId)")
    public ResponseEntity<ApiResponse<List<UserStoreAssignmentDto>>> getStoreAssignments(@PathVariable UUID storeId) {
        List<UserStoreAssignmentDto> assignments = storeService.getStoreAssignments(storeId);
        return ResponseEntity.ok(ApiResponse.success(assignments));
    }

    @PostMapping("/{storeId}/assignments")
    @Operation(summary = "Assign user to store", description = "Assign a user to a store with a specific role")
    @PreAuthorize("@authz.canAccessStore(#storeId) and @authz.hasPermission('users:write', 'STORE', #storeId)")
    public ResponseEntity<ApiResponse<UserStoreAssignmentDto>> assignUserToStore(
            @PathVariable UUID storeId,
            @Valid @RequestBody AssignUserRequest request) {
        UserStoreAssignmentDto assignment = storeService.assignUserToStore(storeId, request);
        return ResponseEntity.ok(ApiResponse.success(assignment));
    }

    @DeleteMapping("/{storeId}/assignments/{assignmentId}")
    @Operation(summary = "Remove store assignment", description = "Remove a user assignment from a store")
    @PreAuthorize("@authz.canAccessStore(#storeId) and @authz.hasPermission('users:write', 'STORE', #storeId)")
    public ResponseEntity<ApiResponse<Void>> removeStoreAssignment(
            @PathVariable UUID storeId,
            @PathVariable UUID assignmentId) {
        storeService.removeStoreAssignment(assignmentId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    // ============================================================================
    // Store AI Configuration
    // ============================================================================

    @GetMapping("/{storeId}/ai-config")
    @Operation(summary = "Get store AI configuration", description = "Get AI configuration for a specific store")
    @PreAuthorize("@authz.canAccessStore(#storeId) and @authz.hasPermission('ai:read', 'STORE', #storeId)")
    public ResponseEntity<ApiResponse<StoreAiConfigDto>> getStoreAiConfig(@PathVariable UUID storeId) {
        StoreAiConfigDto config = storeService.getStoreAiConfig(storeId);
        return ResponseEntity.ok(ApiResponse.success(config));
    }

    @PutMapping("/{storeId}/ai-config")
    @Operation(summary = "Update store AI configuration", description = "Update AI configuration for a specific store")
    @PreAuthorize("@authz.canAccessStore(#storeId) and @authz.hasPermission('ai:write', 'STORE', #storeId)")
    public ResponseEntity<ApiResponse<StoreAiConfigDto>> updateStoreAiConfig(
            @PathVariable UUID storeId,
            @Valid @RequestBody StoreAiConfigDto config) {
        StoreAiConfigDto updated = storeService.updateStoreAiConfig(storeId, config);
        return ResponseEntity.ok(ApiResponse.success(updated));
    }

    @PostMapping("/{storeId}/ai-config/reset")
    @Operation(summary = "Reset store AI configuration", description = "Reset store AI configuration to tenant defaults")
    @PreAuthorize("@authz.canAccessStore(#storeId) and @authz.hasPermission('ai:write', 'STORE', #storeId)")
    public ResponseEntity<ApiResponse<StoreAiConfigDto>> resetStoreAiConfig(@PathVariable UUID storeId) {
        StoreAiConfigDto config = storeService.resetStoreAiConfig(storeId);
        return ResponseEntity.ok(ApiResponse.success(config));
    }

    // ============================================================================
    // DTOs
    // ============================================================================

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class StoreDto {
        private UUID id;
        private String code;
        private String name;
        private String displayName;
        private String storeType;
        private String status;
        private String addressLine1;
        private String addressLine2;
        private String city;
        private String stateProvince;
        private String postalCode;
        private String countryCode;
        private String phone;
        private String email;
        private UUID regionId;
        private String regionName;
        private UUID legalEntityId;
        private String legalEntityName;
        private UUID managerUserId;
        private String managerName;
        private java.time.LocalDate openedAt;
        private java.time.LocalDate closedAt;
        private boolean aiAssistantEnabled;
        private boolean forecastingEnabled;
        private boolean inventoryIntelligenceEnabled;
        private boolean procurementIntelligenceEnabled;
        private boolean executiveIntelligenceEnabled;
        private boolean storeOpsEnabled;
        private boolean aiAgentsEnabled;
        private boolean integrationsEnabled;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class CreateStoreRequest {
        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(max = 50)
        private String code;

        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(max = 255)
        private String name;

        @jakarta.validation.constraints.Size(max = 255)
        private String displayName;

        @jakarta.validation.constraints.NotNull
        private Store.StoreType storeType = Store.StoreType.PHYSICAL;

        @jakarta.validation.constraints.NotNull
        private UUID legalEntityId;

        private UUID regionId;

        @jakarta.validation.constraints.Size(max = 255)
        private String addressLine1;

        @jakarta.validation.constraints.Size(max = 255)
        private String addressLine2;

        @jakarta.validation.constraints.Size(max = 100)
        private String city;

        @jakarta.validation.constraints.Size(max = 100)
        private String stateProvince;

        @jakarta.validation.constraints.Size(max = 20)
        private String postalCode;

        @jakarta.validation.constraints.Size(max = 2)
        private String countryCode;

        @jakarta.validation.constraints.Size(max = 50)
        private String phone;

        @jakarta.validation.constraints.Size(max = 255)
        @jakarta.validation.constraints.Email
        private String email;

        private UUID managerUserId;

        private java.time.LocalDate openedAt;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class UpdateStoreRequest {
        @jakarta.validation.constraints.Size(max = 255)
        private String name;

        @jakarta.validation.constraints.Size(max = 255)
        private String displayName;

        private Store.StoreType storeType;

        private UUID regionId;

        @jakarta.validation.constraints.Size(max = 255)
        private String addressLine1;

        @jakarta.validation.constraints.Size(max = 255)
        private String addressLine2;

        @jakarta.validation.constraints.Size(max = 100)
        private String city;

        @jakarta.validation.constraints.Size(max = 100)
        private String stateProvince;

        @jakarta.validation.constraints.Size(max = 20)
        private String postalCode;

        @jakarta.validation.constraints.Size(max = 2)
        private String countryCode;

        @jakarta.validation.constraints.Size(max = 50)
        private String phone;

        @jakarta.validation.constraints.Size(max = 255)
        @jakarta.validation.constraints.Email
        private String email;

        private UUID managerUserId;

        private java.time.LocalDate openedAt;

        private java.time.LocalDate closedAt;

        private Map<String, Object> settings;
        private Map<String, Object> openingHours;
        private Map<String, Object> taxConfig;
        private Map<String, Object> posConfig;
        private Map<String, Object> erpConfig;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class UpdateStatusRequest {
        @jakarta.validation.constraints.NotNull
        private Store.StoreStatus status;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class StoreContextDto {
        private UUID storeId;
        private String storeCode;
        private String storeName;
        private String storeType;
        private UUID regionId;
        private String regionName;
        private UUID legalEntityId;
        private String legalEntityName;
        private UUID tenantId;
        private String tenantCode;
        private String tenantName;

        @lombok.Data
        @lombok.Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class AccessibleStore {
            private UUID id;
            private String code;
            private String name;
            private String storeType;
            private String status;
            private UUID regionId;
            private String regionName;
            private boolean isCurrent;
        }
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class SwitchContextRequest {
        @jakarta.validation.constraints.NotNull
        private UUID storeId;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class UserStoreAssignmentDto {
        private UUID id;
        private UUID userId;
        private String username;
        private String email;
        private String firstName;
        private String lastName;
        private String roleCode;
        private String roleName;
        private java.time.Instant validFrom;
        private java.time.Instant validTo;
        private boolean active;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class AssignUserRequest {
        @jakarta.validation.constraints.NotNull
        private UUID userId;

        @jakarta.validation.constraints.NotBlank
        private String roleCode;

        private java.time.Instant validFrom;

        private java.time.Instant validTo;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class StoreAiConfigDto {
        private UUID storeId;

        // AI Assistant
        private Boolean aiAssistantEnabled;
        private String aiAssistantModel;
        private String aiAssistantCustomInstructions;

        // Knowledge Hub
        private Boolean knowledgeHubEnabled;
        private List<Object> knowledgeHubCategories;

        // Forecasting
        private Boolean forecastingEnabled;
        private String forecastingModel;
        private Integer forecastingHorizonDays;
        private Map<String, Object> forecastingCustomSeasonality;

        // Inventory Intelligence
        private Boolean inventoryIntelligenceEnabled;
        private String inventoryReorderPointMethod;
        private Boolean inventoryAutoReorder;
        private Integer inventoryTransferPriority;

        // Procurement Intelligence
        private Boolean procurementIntelligenceEnabled;
        private List<Object> procurementPreferredSuppliers;
        private java.math.BigDecimal procurementAutoPoThreshold;

        // Executive Intelligence
        private Boolean executiveIntelligenceEnabled;
        private List<Object> executiveCustomKpis;

        // Store Operations
        private Boolean storeOpsEnabled;
        private UUID storeOpsShiftTemplateId;
        private List<Object> storeOpsTaskTemplates;

        // AI Agents
        private Boolean aiAgentsEnabled;
        private String aiAgentsAutonomyLevel;
        private List<Object> aiAgentsAllowedTypes;

        // Integrations
        private Boolean integrationsEnabled;
        private Map<String, Object> integrationsPosConfig;
        private Map<String, Object> integrationsErpConfig;
        private Map<String, Object> integrationsWmsConfig;

        // Audit & Compliance
        private Boolean auditEnhancedLogging;
        private Integer auditDataRetentionOverrideDays;

        // General Override
        private String aiProviderOverride;
        private Map<String, Object> aiModelOverrides;
        private Integer aiRateLimitRpmOverride;
        private Boolean aiPrivacyModeOverride;
    }
}