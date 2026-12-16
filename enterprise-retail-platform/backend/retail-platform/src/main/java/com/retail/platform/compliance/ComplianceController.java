package com.retail.platform.compliance;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/grc")
@RequiredArgsConstructor
@Tag(name = "Governance & Compliance", description = "Policies, risks and compliance reporting")
public class ComplianceController {

    private final ComplianceService complianceService;

    @GetMapping("/policies")
    @Operation(summary = "List policies")
    @PreAuthorize("@authz.hasPermission('audit:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<ComplianceService.PolicyDto>>> listPolicies(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(complianceService.listPolicies(pageable))));
    }

    @PostMapping("/policies")
    @Operation(summary = "Create policy")
    @PreAuthorize("@authz.hasPermission('audit:configure', 'TENANT', null)")
    public ResponseEntity<ApiResponse<ComplianceService.PolicyDto>> createPolicy(
            @Valid @RequestBody ComplianceService.PolicyRequest request) {
        return ResponseEntity.ok(ApiResponse.success(complianceService.createPolicy(request)));
    }

    @GetMapping("/risks")
    @Operation(summary = "List risks")
    @PreAuthorize("@authz.hasPermission('audit:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<ComplianceService.RiskDto>>> listRisks(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(complianceService.listRisks(pageable))));
    }

    @PostMapping("/risks")
    @Operation(summary = "Create risk")
    @PreAuthorize("@authz.hasPermission('audit:configure', 'TENANT', null)")
    public ResponseEntity<ApiResponse<ComplianceService.RiskDto>> createRisk(
            @Valid @RequestBody ComplianceService.RiskRequest request) {
        return ResponseEntity.ok(ApiResponse.success(complianceService.createRisk(request)));
    }

    @PostMapping("/risks/{riskId}/status")
    @Operation(summary = "Update risk status")
    @PreAuthorize("@authz.hasPermission('audit:configure', 'TENANT', null)")
    public ResponseEntity<ApiResponse<ComplianceService.RiskDto>> updateRiskStatus(
            @PathVariable UUID riskId,
            @RequestBody StatusRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
            complianceService.updateRiskStatus(riskId, request.getStatus())));
    }

    @GetMapping("/summary")
    @Operation(summary = "Compliance summary")
    @PreAuthorize("@authz.hasPermission('audit:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> summary() {
        return ResponseEntity.ok(ApiResponse.success(complianceService.summary()));
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class StatusRequest {
        @jakarta.validation.constraints.NotNull
        private GrcRisk.RiskStatus status;
    }
}
