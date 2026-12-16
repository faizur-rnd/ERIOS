package com.retail.platform.application;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.security.AuthorizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Applications", description = "OAuth2 client registration and scope catalog")
public class ApplicationController {

    private final ApplicationService applicationService;

    @GetMapping
    @Operation(summary = "List applications", description = "Get OAuth2 clients registered in the current tenant")
    @PreAuthorize("@authz.hasPermission('tenants:read', 'TENANT', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<List<ApplicationService.ClientDto>>> listApplications() {
        return ResponseEntity.ok(ApiResponse.success(applicationService.listClients()));
    }

    @GetMapping("/{clientId}")
    @Operation(summary = "Get application", description = "Get an OAuth2 client by ID")
    @PreAuthorize("@authz.hasPermission('tenants:read', 'TENANT', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<ApplicationService.ClientDto>> getApplication(@PathVariable("clientId") UUID clientId) {
        return applicationService.getClient(clientId)
            .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/by-client-id/{clientId}")
    @Operation(summary = "Get application by client_id", description = "Get an OAuth2 client by its public client_id")
    @PreAuthorize("@authz.hasPermission('tenants:read', 'TENANT', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<ApplicationService.ClientDto>> getApplicationByClientId(
            @PathVariable("clientId") String clientId) {
        return applicationService.getClientByClientId(clientId)
            .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Operation(summary = "Register application", description = "Register a new OAuth2 client application")
    @PreAuthorize("@authz.hasPermission('tenants:write', 'TENANT', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<ApplicationService.ClientDto>> registerApplication(
            @Valid @RequestBody ApplicationService.ClientRegisterRequest request) {
        return ResponseEntity.ok(ApiResponse.success(applicationService.registerClient(request)));
    }

    @PutMapping("/{clientId}")
    @Operation(summary = "Update application", description = "Update an OAuth2 client application")
    @PreAuthorize("@authz.hasPermission('tenants:write', 'TENANT', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<ApplicationService.ClientDto>> updateApplication(
            @PathVariable("clientId") UUID clientId,
            @Valid @RequestBody ApplicationService.ClientUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success(applicationService.updateClient(clientId, request)));
    }

    @DeleteMapping("/{clientId}")
    @Operation(summary = "Delete application", description = "Delete an OAuth2 client application")
    @PreAuthorize("@authz.hasPermission('tenants:write', 'TENANT', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Void>> deleteApplication(@PathVariable("clientId") UUID clientId) {
        applicationService.deleteClient(clientId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/scopes")
    @Operation(summary = "List scopes", description = "Get OAuth2 scopes visible to the current tenant")
    public ResponseEntity<ApiResponse<List<ApplicationService.ScopeDto>>> listScopes() {
        return ResponseEntity.ok(ApiResponse.success(applicationService.listScopes()));
    }

    @GetMapping("/scopes/{scopeId}")
    @Operation(summary = "Get scope", description = "Get an OAuth2 scope by ID")
    public ResponseEntity<ApiResponse<ApplicationService.ScopeDto>> getScope(@PathVariable("scopeId") UUID scopeId) {
        return applicationService.getScope(scopeId)
            .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/scopes")
    @Operation(summary = "Register scope", description = "Register a new OAuth2 scope")
    @PreAuthorize("@authz.hasPermission('tenants:write', 'TENANT', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<ApplicationService.ScopeDto>> registerScope(
            @Valid @RequestBody ApplicationService.ScopeRegisterRequest request) {
        return ResponseEntity.ok(ApiResponse.success(applicationService.registerScope(request)));
    }

    @PutMapping("/scopes/{scopeId}")
    @Operation(summary = "Update scope", description = "Update an OAuth2 scope")
    @PreAuthorize("@authz.hasPermission('tenants:write', 'TENANT', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<ApplicationService.ScopeDto>> updateScope(
            @PathVariable("scopeId") UUID scopeId,
            @Valid @RequestBody ApplicationService.ScopeUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success(applicationService.updateScope(scopeId, request)));
    }

    @DeleteMapping("/scopes/{scopeId}")
    @Operation(summary = "Delete scope", description = "Delete an OAuth2 scope")
    @PreAuthorize("@authz.hasPermission('tenants:write', 'TENANT', null) or @authz.hasRole('TENANT_ADMIN', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Void>> deleteScope(@PathVariable("scopeId") UUID scopeId) {
        applicationService.deleteScope(scopeId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
