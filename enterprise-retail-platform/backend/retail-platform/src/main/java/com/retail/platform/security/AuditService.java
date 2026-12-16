package com.retail.platform.security;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.identity.User;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditEventRepository auditEventRepository;

    public void logAuthorizationEvent(UUID userId, UUID tenantId, String permissionCode,
                                      AuthorizationService.ScopeType scopeType, UUID scopeId,
                                      boolean granted, String reason) {
        AuditEvent event = new AuditEvent();
        if (userId != null) {
            User user = new User();
            user.setId(userId);
            event.setUser(user);
        }
        if (tenantId != null) {
            Tenant tenant = new Tenant();
            tenant.setId(tenantId);
            event.setTenant(tenant);
        }
        event.setEventType("AUTHORIZATION_CHECK");
        event.setAction(permissionCode);
        event.setScopeType(scopeType);
        event.setScopeId(scopeId);
        event.setResult(granted ? "GRANTED" : "DENIED");
        event.setReason(reason);
        event.setTimestamp(Instant.now());
        event.setIpAddress(getCurrentIpAddress());
        event.setUserAgent(getCurrentUserAgent());
        event.setCorrelationId(RequestIdFilter.getCurrentRequestId());

        auditEventRepository.save(event);
    }

    public void logSecurityEvent(String eventType, String action, String result, String reason) {
        UUID userId = TenantContext.getCurrentUserIdAsUuid();
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();

        AuditEvent event = new AuditEvent();
        if (userId != null) {
            User user = new User();
            user.setId(userId);
            event.setUser(user);
        }
        if (tenantId != null) {
            Tenant tenant = new Tenant();
            tenant.setId(tenantId);
            event.setTenant(tenant);
        }
        event.setEventType(eventType);
        event.setAction(action);
        event.setResult(result);
        event.setReason(reason);
        event.setTimestamp(Instant.now());
        event.setIpAddress(getCurrentIpAddress());
        event.setUserAgent(getCurrentUserAgent());
        event.setCorrelationId(RequestIdFilter.getCurrentRequestId());

        auditEventRepository.save(event);
    }

    public void logAuthenticationEvent(String action, String result, String reason) {
        logSecurityEvent("AUTHENTICATION", action, result, reason);
    }

    public void logDataAccessEvent(String resource, String action, String result, UUID resourceId) {
        UUID userId = TenantContext.getCurrentUserIdAsUuid();
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();

        AuditEvent event = new AuditEvent();
        if (userId != null) {
            User user = new User();
            user.setId(userId);
            event.setUser(user);
        }
        if (tenantId != null) {
            Tenant tenant = new Tenant();
            tenant.setId(tenantId);
            event.setTenant(tenant);
        }
        event.setEventType("DATA_ACCESS");
        event.setAction(action);
        event.setResourceType(resource);
        event.setResourceId(resourceId);
        event.setResult(result);
        event.setTimestamp(Instant.now());
        event.setIpAddress(getCurrentIpAddress());
        event.setUserAgent(getCurrentUserAgent());
        event.setCorrelationId(RequestIdFilter.getCurrentRequestId());

        auditEventRepository.save(event);
    }

    private String getCurrentIpAddress() {
        return null; // Implement with RequestContextHolder if needed
    }

    private String getCurrentUserAgent() {
        return null; // Implement with RequestContextHolder if needed
    }
}

@Entity
@Table(name = "audit_events", indexes = {
    @Index(name = "idx_audit_events_user", columnList = "user_id"),
    @Index(name = "idx_audit_events_tenant", columnList = "tenant_id"),
    @Index(name = "idx_audit_events_type", columnList = "event_type"),
    @Index(name = "idx_audit_events_timestamp", columnList = "timestamp"),
    @Index(name = "idx_audit_events_result", columnList = "result"),
    @Index(name = "idx_audit_events_resource", columnList = "resource_type, resource_id"),
    @Index(name = "idx_audit_events_correlation", columnList = "correlation_id")
})
@Getter
@Setter
class AuditEvent extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "tenant_id")
    private Tenant tenant;

    @NotNull
    @Size(max = 50)
    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @NotNull
    @Size(max = 100)
    @Column(name = "action", nullable = false, length = 100)
    private String action;

    @Size(max = 50)
    @Column(name = "resource_type", length = 50)
    private String resourceType;

    @Column(name = "resource_id")
    private UUID resourceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "scope_type", length = 30)
    private AuthorizationService.ScopeType scopeType;

    @Column(name = "scope_id")
    private UUID scopeId;

    @NotNull
    @Size(max = 20)
    @Column(name = "result", nullable = false, length = 20)
    private String result; // GRANTED, DENIED, SUCCESS, FAILURE

    @Size(max = 500)
    @Column(name = "reason", length = 500)
    private String reason;

    @NotNull
    @Column(name = "timestamp", nullable = false)
    private Instant timestamp;

    @Size(max = 45)
    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", columnDefinition = "TEXT")
    private String userAgent;

    @Size(max = 36)
    @Column(name = "correlation_id", length = 36)
    private String correlationId;
}