package com.retail.platform.identity;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.security.AuthorizationService;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_roles", indexes = {
    @Index(name = "idx_user_roles_user", columnList = "user_id"),
    @Index(name = "idx_user_roles_role", columnList = "role_id"),
    @Index(name = "idx_user_roles_scope", columnList = "scope_type, scope_id"),
    @Index(name = "idx_user_roles_active", columnList = "user_id, role_id, active"),
    @Index(name = "idx_user_roles_provenance", columnList = "assignment_source, keycloak_role_code, user_id")
})
@Getter
@Setter
public class UserRole extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "scope_type", nullable = false, length = 30)
    private AuthorizationService.ScopeType scopeType;

    @Column(name = "scope_id")
    private java.util.UUID scopeId;

    @NotNull
    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "assignment_source", nullable = false, length = 20)
    private AssignmentSource assignmentSource = AssignmentSource.MANUAL;

    @Column(name = "last_synced_at")
    private Instant lastSyncedAt;

    @Column(name = "keycloak_role_code", length = 100)
    private String keycloakRoleCode;

    @Column(name = "assigned_by")
    private UUID assignedBy;

    @Column(name = "assigned_at")
    private Instant assignedAt = Instant.now();

    public enum AssignmentSource {
        MANUAL,  // Admin-granted, preserved during sync
        KEYCLOAK, // Synced from Keycloak, revocable
        SYSTEM   // System-created (e.g., default roles)
    }
}