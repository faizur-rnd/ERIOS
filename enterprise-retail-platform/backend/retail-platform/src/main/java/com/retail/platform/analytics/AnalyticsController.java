package com.retail.platform.analytics;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.tenancy.TenantContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics", description = "Executive dashboards and cross-store metrics computed from operational data")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/dashboard")
    @Operation(summary = "Operational dashboard summary")
    @PreAuthorize("@authz.hasPermission('analytics:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> dashboard() {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.dashboard()));
    }

    @GetMapping("/executive-summary")
    @Operation(summary = "Executive summary dashboard")
    @PreAuthorize("@authz.hasPermission('executive:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> executiveSummary() {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.executiveSummary()));
    }

    @GetMapping("/sales-overview")
    @Operation(summary = "Sales overview")
    @PreAuthorize("@authz.hasPermission('analytics:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> salesOverview(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.salesOverview(startDate, endDate)));
    }

    @GetMapping("/sales-trend")
    @Operation(summary = "Daily sales trend")
    @PreAuthorize("@authz.hasPermission('analytics:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<java.util.List<Map<String, Object>>>> salesTrend(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        AnalyticsService.Period period = AnalyticsService.Period.parse(startDate, endDate);
        return ResponseEntity.ok(ApiResponse.success(
            analyticsService.salesTrend(TenantContext.getCurrentTenantIdAsUuid(), period)));
    }

    @GetMapping("/inventory-intelligence")
    @Operation(summary = "Inventory intelligence summary")
    @PreAuthorize("@authz.hasPermission('analytics:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> inventoryIntelligence() {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.inventoryIntelligence()));
    }

    @GetMapping("/procurement-overview")
    @Operation(summary = "Procurement overview")
    @PreAuthorize("@authz.hasPermission('analytics:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> procurementOverview() {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.procurementOverview()));
    }

    @GetMapping("/forecasting-status")
    @Operation(summary = "Forecasting status")
    @PreAuthorize("@authz.hasPermission('forecasting:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> forecastingStatus() {
        Map<String, Object> forecasting = new LinkedHashMap<>();
        forecasting.put("modelsActive", 0);
        forecasting.put("accuracyRate", 0.0);
        forecasting.put("status", "NOT_CONFIGURED");
        return ResponseEntity.ok(ApiResponse.success(forecasting));
    }

    @GetMapping("/org-scopes")
    @Operation(summary = "List accessible organizational scopes for analytics drilldown")
    @PreAuthorize("@authz.hasPermission('analytics:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> orgHierarchyOptions() {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.orgHierarchyOptions()));
    }

    @GetMapping("/scoped-summary")
    @Operation(summary = "Org-scoped analytics summary across country, region, legal entity, or store")
    @PreAuthorize("@authz.hasPermission('analytics:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> scopedSummary(
            @RequestParam(defaultValue = "TENANT") AnalyticsService.OrgScopeType scopeType,
            @RequestParam(required = false) java.util.UUID scopeId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return ResponseEntity.ok(ApiResponse.success(
            analyticsService.scopedSummary(scopeType, scopeId, startDate, endDate)));
    }

    @GetMapping("/health")
    @Operation(summary = "Analytics health check")
    @PreAuthorize("@authz.hasPermission('analytics:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        Map<String, Object> health = new LinkedHashMap<>();
        health.put("status", "operational");
        health.put("source", "operational-database");
        return ResponseEntity.ok(ApiResponse.success(health));
    }
}
