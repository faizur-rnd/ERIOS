package com.retail.platform.tenancy;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.common.PageResponse;
import com.retail.platform.security.AuthorizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/tenants")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Tenants", description = "Tenant context, settings, branding and onboarding")
public class TenantController {

    private final TenantService tenantService;
    private final TenantOnboardingService tenantOnboardingService;

    @GetMapping("/current")
    @Operation(summary = "Get current tenant", description = "Resolve the tenant bound to the current request context, including settings and branding")
    public ResponseEntity<ApiResponse<TenantService.TenantDto>> getCurrentTenant() {
        return tenantService.resolveCurrentTenant()
            .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{tenantId}")
    @Operation(summary = "Get tenant", description = "Get tenant details by ID")
    @PreAuthorize("@authz.hasPermission('tenants:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<TenantService.TenantDto>> getTenant(@PathVariable("tenantId") UUID tenantId) {
        return tenantService.getTenant(tenantId)
            .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    @Operation(summary = "List tenants", description = "Get paginated list of tenants (platform admin)")
    @PreAuthorize("@authz.hasPermission('tenants:read', 'PLATFORM', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<TenantService.TenantDto>>> listTenants(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
            PageResponse.from(tenantService.listTenants(pageable))));
    }

    @PostMapping
    @Operation(summary = "Create tenant", description = "Create a new tenant (platform admin)")
    @PreAuthorize("@authz.hasPermission('tenants:write', 'PLATFORM', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<TenantService.TenantDto>> createTenant(
            @Valid @RequestBody TenantService.TenantCreateRequest request) {
        return ResponseEntity.ok(ApiResponse.success(tenantService.createTenant(request)));
    }

    @PostMapping("/register")
    @Operation(summary = "Register tenant", description = "Self-service tenant registration and onboarding")
    public ResponseEntity<ApiResponse<TenantOnboardingService.OnboardingResponse>> registerTenant(
            @Valid @RequestBody TenantOnboardingService.OnboardingRequest request) {
        return ResponseEntity.ok(ApiResponse.success(tenantOnboardingService.onboardTenant(request)));
    }

    @PutMapping("/{tenantId}")
    @Operation(summary = "Update tenant", description = "Update tenant details")
    @PreAuthorize("@authz.hasPermission('tenants:write', 'TENANT', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<TenantService.TenantDto>> updateTenant(
            @PathVariable("tenantId") UUID tenantId,
            @Valid @RequestBody TenantService.TenantUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success(tenantService.updateTenant(tenantId, request)));
    }

    @PatchMapping("/{tenantId}/settings")
    @Operation(summary = "Update tenant settings", description = "Update tenant settings JSON blob")
    @PreAuthorize("@authz.hasPermission('tenants:write', 'TENANT', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<TenantService.TenantDto>> updateSettings(
            @PathVariable("tenantId") UUID tenantId,
            @Valid @RequestBody TenantSettingsRequest request) {
        return ResponseEntity.ok(ApiResponse.success(tenantService.updateSettings(tenantId, request.getSettings())));
    }

    @PatchMapping("/{tenantId}/branding")
    @Operation(summary = "Update tenant branding", description = "Update tenant branding JSON blob")
    @PreAuthorize("@authz.hasPermission('tenants:write', 'TENANT', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<TenantService.TenantDto>> updateBranding(
            @PathVariable("tenantId") UUID tenantId,
            @Valid @RequestBody TenantBrandingRequest request) {
        return ResponseEntity.ok(ApiResponse.success(tenantService.updateBranding(tenantId, request.getBranding())));
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class TenantSettingsRequest {
        private Map<String, Object> settings;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class TenantBrandingRequest {
        private Map<String, Object> branding;
    }
}
