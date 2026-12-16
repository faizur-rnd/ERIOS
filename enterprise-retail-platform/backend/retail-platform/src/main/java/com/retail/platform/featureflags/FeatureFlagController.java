package com.retail.platform.featureflags;

import com.retail.platform.common.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/feature-flags")
@RequiredArgsConstructor
public class FeatureFlagController {

    private final FeatureFlagService featureFlagService;

    @GetMapping
    @PreAuthorize("@authz.hasPermission('feature-flags:read', 'TENANT', null) or hasRole('PLATFORM_SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<List<FeatureFlagService.FeatureFlagView>>> listFlags(
        @RequestParam(required = false) UUID tenantId
    ) {
        return ResponseEntity.ok(ApiResponse.success(featureFlagService.listFlagsForTenant(tenantId)));
    }

    @GetMapping("/evaluate")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> evaluateAll() {
        return ResponseEntity.ok(ApiResponse.success(featureFlagService.evaluateAllForCurrentTenant()));
    }

    @GetMapping("/evaluate/{flagKey}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> evaluateOne(@PathVariable String flagKey) {
        boolean enabled = featureFlagService.isEnabled(flagKey);
        return ResponseEntity.ok(ApiResponse.success(Map.of(
            "flagKey", flagKey,
            "enabled", enabled
        )));
    }

    @PostMapping
    @PreAuthorize("hasRole('PLATFORM_SUPER_ADMIN') or @authz.hasPermission('platform:admin', 'PLATFORM', null)")
    public ResponseEntity<ApiResponse<FeatureFlag>> createGlobalFlag(
        @Valid @RequestBody CreateFeatureFlagRequest request
    ) {
        FeatureFlag created = featureFlagService.createGlobalFlag(
            request.flagKey(),
            request.name(),
            request.description(),
            request.category(),
            request.defaultEnabled(),
            request.rolloutPercentage(),
            request.environmentScope()
        );
        return ResponseEntity.ok(ApiResponse.success(created, "Feature flag created"));
    }

    @PutMapping("/{flagKey}/tenant")
    @PreAuthorize("@authz.hasPermission('feature-flags:write', 'TENANT', null) or hasRole('PLATFORM_SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<FeatureFlagService.FeatureFlagView>> setTenantOverride(
        @PathVariable String flagKey,
        @RequestParam(required = false) UUID tenantId,
        @Valid @RequestBody UpdateTenantFeatureFlagRequest request
    ) {
        FeatureFlagService.FeatureFlagView view = featureFlagService.setTenantOverride(
            tenantId,
            flagKey,
            Boolean.TRUE.equals(request.enabled()),
            request.rolloutPercentage(),
            request.reason()
        );
        return ResponseEntity.ok(ApiResponse.success(view, "Tenant feature flag updated"));
    }

    @DeleteMapping("/{flagKey}/tenant")
    @PreAuthorize("@authz.hasPermission('feature-flags:write', 'TENANT', null) or hasRole('PLATFORM_SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> clearTenantOverride(
        @PathVariable String flagKey,
        @RequestParam(required = false) UUID tenantId
    ) {
        featureFlagService.clearTenantOverride(tenantId, flagKey);
        return ResponseEntity.ok(ApiResponse.success(null, "Tenant feature flag override cleared"));
    }

    public record CreateFeatureFlagRequest(
        @NotBlank
        @Pattern(regexp = "^[a-z0-9][a-z0-9._-]{1,98}[a-z0-9]$", message = "flagKey must use lowercase letters, digits, dots, hyphens, or underscores")
        String flagKey,
        @NotBlank @Size(max = 200) String name,
        @Size(max = 2000) String description,
        @Size(max = 50) String category,
        Boolean defaultEnabled,
        @Min(0) @Max(100) Integer rolloutPercentage,
        @Size(max = 50) String environmentScope
    ) {}

    public record UpdateTenantFeatureFlagRequest(
        @NotNull Boolean enabled,
        @Min(0) @Max(100) Integer rolloutPercentage,
        @Size(max = 500) String reason
    ) {}
}
