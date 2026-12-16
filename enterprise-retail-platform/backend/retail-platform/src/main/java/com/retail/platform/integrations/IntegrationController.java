package com.retail.platform.integrations;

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
@RequestMapping("/api/integrations")
@RequiredArgsConstructor
@Tag(name = "Integrations", description = "Connectors, webhooks and external integration management")
public class IntegrationController {

    private final IntegrationService integrationService;

    @GetMapping("/connectors")
    @Operation(summary = "List integration connectors")
    @PreAuthorize("@authz.hasPermission('integrations:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<IntegrationService.ConnectorDto>>> listConnectors(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(integrationService.listConnectors(pageable))));
    }

    @PostMapping("/connectors")
    @Operation(summary = "Create integration connector")
    @PreAuthorize("@authz.hasPermission('integrations:configure', 'TENANT', null)")
    public ResponseEntity<ApiResponse<IntegrationService.ConnectorDto>> createConnector(
            @Valid @RequestBody IntegrationService.ConnectorRequest request) {
        return ResponseEntity.ok(ApiResponse.success(integrationService.createConnector(request)));
    }

    @PostMapping("/connectors/{connectorId}/toggle")
    @Operation(summary = "Connect or disconnect a connector")
    @PreAuthorize("@authz.hasPermission('integrations:configure', 'TENANT', null)")
    public ResponseEntity<ApiResponse<IntegrationService.ConnectorDto>> toggleConnector(
            @PathVariable UUID connectorId) {
        return ResponseEntity.ok(ApiResponse.success(integrationService.toggleConnector(connectorId)));
    }

    @GetMapping("/webhooks")
    @Operation(summary = "List webhook subscriptions")
    @PreAuthorize("@authz.hasPermission('integrations:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<IntegrationService.WebhookDto>>> listWebhooks(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(integrationService.listWebhooks(pageable))));
    }

    @PostMapping("/webhooks")
    @Operation(summary = "Create webhook subscription")
    @PreAuthorize("@authz.hasPermission('integrations:configure', 'TENANT', null)")
    public ResponseEntity<ApiResponse<IntegrationService.WebhookDto>> createWebhook(
            @Valid @RequestBody IntegrationService.WebhookRequest request) {
        return ResponseEntity.ok(ApiResponse.success(integrationService.createWebhook(request)));
    }

    @DeleteMapping("/webhooks/{webhookId}")
    @Operation(summary = "Delete webhook subscription")
    @PreAuthorize("@authz.hasPermission('integrations:configure', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Void>> deleteWebhook(@PathVariable UUID webhookId) {
        integrationService.deleteWebhook(webhookId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/summary")
    @Operation(summary = "Integration summary")
    @PreAuthorize("@authz.hasPermission('integrations:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> summary() {
        return ResponseEntity.ok(ApiResponse.success(integrationService.summary()));
    }
}
