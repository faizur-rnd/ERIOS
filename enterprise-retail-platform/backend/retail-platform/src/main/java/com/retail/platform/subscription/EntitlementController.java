package com.retail.platform.subscription;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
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
import java.util.UUID;

@RestController
@RequestMapping("/api/entitlements")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Entitlements & Quotas", description = "Feature entitlements, usage quotas, and limit enforcement")
public class EntitlementController {

    private final EntitlementService entitlementService;
    private final PlanRepository planRepository;

    // ============================================================================
    // Entitlements
    // ============================================================================

    @GetMapping
    @Operation(summary = "List entitlements", description = "Get all feature entitlements for the current tenant")
    @PreAuthorize("@authz.hasPermission('entitlements:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<List<EntitlementService.EntitlementDto>>> listEntitlements() {
        return ResponseEntity.ok(ApiResponse.success(entitlementService.listEntitlements()));
    }

    @GetMapping("/{featureCode}")
    @Operation(summary = "Get entitlement", description = "Get a specific entitlement by feature code")
    @PreAuthorize("@authz.hasPermission('entitlements:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<EntitlementService.EntitlementDto>> getEntitlement(@PathVariable("featureCode") String featureCode) {
        return entitlementService.getEntitlement(featureCode)
            .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Operation(summary = "Grant entitlement", description = "Grant or update a feature entitlement")
    @PreAuthorize("@authz.hasPermission('entitlements:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<EntitlementService.EntitlementDto>> grantEntitlement(
            @Valid @RequestBody EntitlementService.EntitlementRequest request) {
        return ResponseEntity.ok(ApiResponse.success(entitlementService.grantEntitlement(request)));
    }

    @DeleteMapping("/{featureCode}")
    @Operation(summary = "Revoke entitlement", description = "Revoke a feature entitlement")
    @PreAuthorize("@authz.hasPermission('entitlements:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Void>> revokeEntitlement(@PathVariable("featureCode") String featureCode) {
        entitlementService.revokeEntitlement(featureCode);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    // ============================================================================
    // Quotas
    // ============================================================================

    @GetMapping("/quotas")
    @Operation(summary = "List quotas", description = "Get all usage quotas for the current tenant")
    @PreAuthorize("@authz.hasPermission('quotas:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<List<EntitlementService.QuotaDto>>> listQuotas() {
        return ResponseEntity.ok(ApiResponse.success(entitlementService.listQuotas()));
    }

    @GetMapping("/quotas/{quotaCode}")
    @Operation(summary = "Get quota", description = "Get a specific quota by code")
    @PreAuthorize("@authz.hasPermission('quotas:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<EntitlementService.QuotaDto>> getQuota(@PathVariable("quotaCode") String quotaCode) {
        return entitlementService.getQuota(quotaCode)
            .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/quotas")
    @Operation(summary = "Set quota", description = "Create or update a usage quota")
    @PreAuthorize("@authz.hasPermission('quotas:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<EntitlementService.QuotaDto>> setQuota(
            @Valid @RequestBody EntitlementService.QuotaRequest request) {
        return ResponseEntity.ok(ApiResponse.success(entitlementService.setQuota(request)));
    }

    @DeleteMapping("/quotas/{quotaCode}")
    @Operation(summary = "Delete quota", description = "Delete a usage quota")
    @PreAuthorize("@authz.hasPermission('quotas:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Void>> deleteQuota(@PathVariable("quotaCode") String quotaCode) {
        entitlementService.deleteQuota(quotaCode);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    // ============================================================================
    // Usage
    // ============================================================================

    @PostMapping("/quotas/{quotaCode}/check")
    @Operation(summary = "Check and consume quota", description = "Check if quota allows consumption and record usage")
    @PreAuthorize("@authz.hasPermission('quotas:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<EntitlementService.UsageCheckResult>> checkAndConsume(
            @PathVariable("quotaCode") String quotaCode,
            @RequestParam(defaultValue = "1") long quantity) {
        return ResponseEntity.ok(ApiResponse.success(entitlementService.checkAndConsume(quotaCode, quantity)));
    }

    @PostMapping("/quotas/{quotaCode}/record")
    @Operation(summary = "Record usage", description = "Record usage against a quota without checking limits")
    @PreAuthorize("@authz.hasPermission('quotas:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Void>> recordUsage(
            @PathVariable("quotaCode") String quotaCode,
            @RequestParam(defaultValue = "1") long quantity) {
        entitlementService.recordUsage(quotaCode, quantity);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/quotas/{quotaCode}/usage")
    @Operation(summary = "Get usage summary", description = "Get current usage summary for a quota")
    @PreAuthorize("@authz.hasPermission('quotas:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<EntitlementService.UsageSummary>> getUsageSummary(@PathVariable("quotaCode") String quotaCode) {
        return ResponseEntity.ok(ApiResponse.success(entitlementService.getUsageSummary(quotaCode)));
    }

    // ============================================================================
    // Plan Provisioning
    // ============================================================================

    @PostMapping("/provision/{planCode}")
    @Operation(summary = "Provision from plan", description = "Provision entitlements and quotas from a subscription plan")
    @PreAuthorize("@authz.hasPermission('entitlements:write', 'TENANT', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Void>> provisionFromPlan(@PathVariable("planCode") String planCode) {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            return ResponseEntity.badRequest().build();
        }
        entitlementService.provisionFromPlan(tenantId, planCode);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/plans")
    @Operation(summary = "List plans", description = "Get all available subscription plans")
    public ResponseEntity<ApiResponse<List<Plan>>> listPlans() {
        return ResponseEntity.ok(ApiResponse.success(planRepository.findByActiveTrue()));
    }
}