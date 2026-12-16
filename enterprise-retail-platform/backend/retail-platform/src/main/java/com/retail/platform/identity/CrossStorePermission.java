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
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "cross_store_permissions", indexes = {
    @Index(name = "idx_cross_store_permissions_user", columnList = "user_id"),
    @Index(name = "idx_cross_store_permissions_permission", columnList = "permission_code"),
    @Index(name = "idx_cross_store_permissions_scope", columnList = "scope_type, scope_id"),
    @Index(name = "idx_cross_store_permissions_active", columnList = "user_id, is_active")
})
@Getter
@Setter
public class CrossStorePermission extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @NotNull
    @Size(max = 100)
    @Column(name = "permission_code", nullable = false, length = 100)
    private String permissionCode;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "scope_type", nullable = false, length = 30)
    private AuthorizationService.ScopeType scopeType;

    @NotNull
    @Column(name = "scope_id", nullable = false)
    private java.util.UUID scopeId;

    @NotNull
    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    @Column(name = "expires_at")
    private Instant expiresAt;
}