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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "role_assignment_audit", indexes = {
    @Index(name = "idx_role_assignment_audit_user", columnList = "user_id, performed_at"),
    @Index(name = "idx_role_assignment_audit_role", columnList = "role_id, performed_at"),
    @Index(name = "idx_role_assignment_audit_source", columnList = "assignment_source, performed_at")
})
@Getter
@Setter
public class RoleAssignmentAudit extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "role_id")
    private Role role;

    @Column(name = "role_code", length = 100)
    private String roleCode;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "scope_type", nullable = false, length = 30)
    private AuthorizationService.ScopeType scopeType;

    @Column(name = "scope_id")
    private UUID scopeId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 20)
    private Action action;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "assignment_source", nullable = false, length = 20)
    private UserRole.AssignmentSource assignmentSource;

    @ManyToOne
    @JoinColumn(name = "performed_by")
    private User performedBy;

    @NotNull
    @Column(name = "performed_at", nullable = false, updatable = false)
    private Instant performedAt = Instant.now();

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "previous_state", columnDefinition = "jsonb")
    private String previousState;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "new_state", columnDefinition = "jsonb")
    private String newState;

    public enum Action {
        GRANTED,
        REVOKED,
        SYNCED,
        EXPIRED
    }
}