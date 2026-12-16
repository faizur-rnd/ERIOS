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
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "role_permissions", indexes = {
    @Index(name = "idx_role_permissions_role", columnList = "role_id"),
    @Index(name = "idx_role_permissions_permission", columnList = "permission_id"),
    @Index(name = "idx_role_permissions_scope", columnList = "scope_type, scope_id")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_role_permissions_role_perm_scope", columnNames = {"role_id", "permission_id", "scope_type", "scope_id"})
})
@Getter
@Setter
public class RolePermission extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "permission_id", nullable = false)
    private Permission permission;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "scope_type", nullable = false, length = 30)
    private AuthorizationService.ScopeType scopeType;

    @Column(name = "scope_id")
    private java.util.UUID scopeId;
}