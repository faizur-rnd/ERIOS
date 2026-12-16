package com.retail.platform.integrations;

import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class IntegrationService {

    private final IntegrationConnectorRepository connectorRepository;
    private final WebhookSubscriptionRepository webhookRepository;
    private final TenantRepository tenantRepository;

    public Page<ConnectorDto> listConnectors(Pageable pageable) {
        UUID tenantId = requireTenantId();
        return connectorRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable).map(this::toDto);
    }

    @Transactional
    public ConnectorDto createConnector(ConnectorRequest request) {
        UUID tenantId = requireTenantId();
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + tenantId));
        IntegrationConnector connector = new IntegrationConnector();
        connector.setTenant(tenant);
        connector.setName(request.getName());
        connector.setConnectorType(request.getConnectorType());
        connector.setStatus(request.getStatus() != null ? request.getStatus() : IntegrationConnector.ConnectorStatus.DISCONNECTED);
        connector.setConfig(request.getConfig() != null ? request.getConfig() : new LinkedHashMap<>());
        connector = connectorRepository.save(connector);
        log.info("Created integration connector {} ({}) for tenant {}",
            connector.getName(), connector.getConnectorType(), tenantId);
        return toDto(connector);
    }

    @Transactional
    public ConnectorDto toggleConnector(UUID connectorId) {
        UUID tenantId = requireTenantId();
        IntegrationConnector connector = connectorRepository.findByIdAndTenantId(connectorId, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Connector not found: " + connectorId));
        boolean connected = connector.getStatus() == IntegrationConnector.ConnectorStatus.CONNECTED;
        connector.setStatus(connected
            ? IntegrationConnector.ConnectorStatus.DISCONNECTED
            : IntegrationConnector.ConnectorStatus.CONNECTED);
        if (!connected) {
            connector.setLastSyncAt(Instant.now());
        }
        return toDto(connectorRepository.save(connector));
    }

    public Page<WebhookDto> listWebhooks(Pageable pageable) {
        UUID tenantId = requireTenantId();
        return webhookRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable).map(this::toWebhookDto);
    }

    @Transactional
    public WebhookDto createWebhook(WebhookRequest request) {
        UUID tenantId = requireTenantId();
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + tenantId));
        WebhookSubscription webhook = new WebhookSubscription();
        webhook.setTenant(tenant);
        webhook.setUrl(request.getUrl());
        webhook.setEventTypes(request.getEventTypes() != null ? request.getEventTypes() : java.util.List.of());
        webhook.setSecret(request.getSecret());
        webhook.setIsActive(request.getIsActive() == null || request.getIsActive());
        webhook = webhookRepository.save(webhook);
        log.info("Created webhook subscription {} for tenant {}", webhook.getUrl(), tenantId);
        return toWebhookDto(webhook);
    }

    @Transactional
    public void deleteWebhook(UUID webhookId) {
        UUID tenantId = requireTenantId();
        WebhookSubscription webhook = webhookRepository.findByIdAndTenantId(webhookId, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Webhook not found: " + webhookId));
        webhookRepository.delete(webhook);
    }

    public Map<String, Object> summary() {
        UUID tenantId = requireTenantId();
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("connectedConnectors", connectorRepository.countByTenantIdAndStatus(
            tenantId, IntegrationConnector.ConnectorStatus.CONNECTED));
        summary.put("errorConnectors", connectorRepository.countByTenantIdAndStatus(
            tenantId, IntegrationConnector.ConnectorStatus.ERROR));
        summary.put("activeWebhooks", webhookRepository.countByTenantIdAndIsActiveTrue(tenantId));
        return summary;
    }

    private ConnectorDto toDto(IntegrationConnector c) {
        ConnectorDto dto = new ConnectorDto();
        dto.setId(c.getId());
        dto.setName(c.getName());
        dto.setConnectorType(c.getConnectorType());
        dto.setStatus(c.getStatus() != null ? c.getStatus().name() : null);
        dto.setConfig(c.getConfig());
        dto.setLastSyncAt(c.getLastSyncAt());
        dto.setCreatedAt(c.getCreatedAt());
        return dto;
    }

    private WebhookDto toWebhookDto(WebhookSubscription w) {
        WebhookDto dto = new WebhookDto();
        dto.setId(w.getId());
        dto.setUrl(w.getUrl());
        dto.setEventTypes(w.getEventTypes());
        dto.setActive(Boolean.TRUE.equals(w.getIsActive()));
        dto.setCreatedAt(w.getCreatedAt());
        return dto;
    }

    private UUID requireTenantId() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant context available");
        }
        return tenantId;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class ConnectorDto {
        private UUID id;
        private String name;
        private String connectorType;
        private String status;
        private Map<String, Object> config;
        private Instant lastSyncAt;
        private Instant createdAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class WebhookDto {
        private UUID id;
        private String url;
        private java.util.List<String> eventTypes;
        private boolean active;
        private Instant createdAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class ConnectorRequest {
        @jakarta.validation.constraints.NotBlank
        private String name;
        @jakarta.validation.constraints.NotBlank
        private String connectorType;
        private IntegrationConnector.ConnectorStatus status;
        private Map<String, Object> config;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class WebhookRequest {
        @jakarta.validation.constraints.NotBlank
        private String url;
        private java.util.List<String> eventTypes;
        private String secret;
        private Boolean isActive;
    }
}
