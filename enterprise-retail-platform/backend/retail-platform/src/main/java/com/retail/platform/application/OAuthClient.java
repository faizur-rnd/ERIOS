package com.retail.platform.application;

import com.retail.platform.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "oauth_clients", indexes = {
    @Index(name = "idx_oauth_clients_tenant", columnList = "tenant_id"),
    @Index(name = "idx_oauth_clients_client_id", columnList = "client_id"),
    @Index(name = "idx_oauth_clients_status", columnList = "status")
})
@Getter
@Setter
public class OAuthClient extends BaseEntity {

    @NotNull
    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @NotBlank
    @Size(max = 100)
    @Column(name = "client_id", nullable = false, unique = true, length = 100)
    private String clientId;

    @NotNull
    @Size(max = 255)
    @Column(name = "client_secret", nullable = false, length = 255)
    private String clientSecret;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Size(max = 1000)
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @NotNull
    @Size(max = 20)
    @Column(name = "status", nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "is_system", nullable = false)
    private Boolean isSystem = false;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "redirect_uris", columnDefinition = "JSONB", nullable = false)
    private List<String> redirectUris = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "grant_types", columnDefinition = "JSONB", nullable = false)
    private List<String> grantTypes = List.of("client_credentials");

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "scopes", columnDefinition = "JSONB", nullable = false)
    private List<String> scopes = List.of();

    @Column(name = "access_token_validity_seconds", nullable = false)
    private Integer accessTokenValiditySeconds = 3600;

    @Column(name = "refresh_token_validity_seconds", nullable = false)
    private Integer refreshTokenValiditySeconds = 604800;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "scope_role_mappings", columnDefinition = "JSONB")
    private Map<String, List<String>> scopeRoleMappings; // scopeCode -> list of roleIds

    public enum Status {
        ACTIVE, INACTIVE, REVOKED
    }

    public void addScopeRoleMapping(UUID roleId, String scopeCode) {
        if (scopeRoleMappings == null) {
            scopeRoleMappings = new java.util.HashMap<>();
        }
        scopeRoleMappings.computeIfAbsent(scopeCode, k -> new java.util.ArrayList<>())
            .add(roleId.toString());
    }

    public boolean hasScopeRoleMapping(UUID roleId, String scopeCode) {
        if (scopeRoleMappings == null) {
            return false;
        }
        List<String> roleIds = scopeRoleMappings.get(scopeCode);
        return roleIds != null && roleIds.contains(roleId.toString());
    }
}
