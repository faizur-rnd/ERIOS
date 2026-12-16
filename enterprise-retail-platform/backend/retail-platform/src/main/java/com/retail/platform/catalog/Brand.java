package com.retail.platform.catalog;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.organization.LegalEntity;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

@Entity
@Table(name = "brands", indexes = {
    @Index(name = "idx_brands_tenant", columnList = "tenant_id"),
    @Index(name = "idx_brands_legal_entity", columnList = "legal_entity_id"),
    @Index(name = "idx_brands_active", columnList = "tenant_id, is_active")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_brands_tenant_legal_code", columnNames = {"tenant_id", "legal_entity_id", "code"})
})
@Getter
@Setter
public class Brand extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne
    @JoinColumn(name = "legal_entity_id")
    private LegalEntity legalEntity;

    @NotBlank
    @Size(max = 50)
    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Size(max = 500)
    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Size(max = 255)
    @Column(name = "website", length = 255)
    private String website;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "settings", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> settings = Map.of();

    @NotNull
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;
}