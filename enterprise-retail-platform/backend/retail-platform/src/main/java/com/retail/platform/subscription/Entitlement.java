package com.retail.platform.subscription;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "entitlements", indexes = {
    @Index(name = "idx_entitlements_tenant", columnList = "tenant_id"),
    @Index(name = "idx_entitlements_feature", columnList = "feature_code"),
    @Index(name = "idx_entitlements_granted", columnList = "granted")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_entitlements_tenant_feature", columnNames = {"tenant_id", "feature_code"})
})
@Getter
@Setter
public class Entitlement extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotNull
    @Size(max = 100)
    @Column(name = "feature_code", nullable = false, length = 100)
    private String featureCode;

    @Size(max = 255)
    @Column(name = "feature_name", length = 255)
    private String featureName;

    @NotNull
    @Column(name = "granted", nullable = false)
    private Boolean granted = true;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", columnDefinition = "JSONB")
    private Map<String, Object> metadata;
}