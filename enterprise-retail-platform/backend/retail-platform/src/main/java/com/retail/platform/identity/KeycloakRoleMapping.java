package com.retail.platform.identity;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.tenancy.Tenant;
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
@Table(name = "keycloak_role_mappings", indexes = {
    @Index(name = "idx_keycloak_role_mappings_tenant", columnList = "tenant_id"),
    @Index(name = "idx_keycloak_role_mappings_keycloak", columnList = "keycloak_role_code, keycloak_client_id")
})
@Getter
@Setter
public class KeycloakRoleMapping extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotNull
    @Column(name = "keycloak_role_code", nullable = false, length = 100)
    private String keycloakRoleCode;

    @Column(name = "keycloak_client_id", length = 100)
    private String keycloakClientId; // NULL for realm roles

    @NotNull
    @ManyToOne
    @JoinColumn(name = "local_role_id", nullable = false)
    private Role localRole;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "scope_type", nullable = false, length = 30)
    private AuthorizationService.ScopeType scopeType = AuthorizationService.ScopeType.TENANT;

    @NotNull
    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    @NotNull
    @Column(name = "priority", nullable = false)
    private Integer priority = 100;
}
