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

import java.util.UUID;

@Entity
@Table(name = "oauth_scopes", indexes = {
    @Index(name = "idx_oauth_scopes_tenant", columnList = "tenant_id"),
    @Index(name = "idx_oauth_scopes_code", columnList = "code")
})
@Getter
@Setter
public class OAuthScope extends BaseEntity {

    @Column(name = "tenant_id")
    private UUID tenantId;

    @NotBlank
    @Size(max = 100)
    @Column(name = "code", nullable = false, unique = true, length = 100)
    private String code;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Size(max = 1000)
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @NotNull
    @Column(name = "is_system", nullable = false)
    private Boolean isSystem = false;
}
