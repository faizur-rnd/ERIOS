package com.retail.platform.featureflags;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(
    name = "tenant_feature_flags",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_tenant_feature_flags_tenant_flag", columnNames = {"tenant_id", "flag_id"})
    },
    indexes = {
        @Index(name = "idx_tenant_feature_flags_tenant", columnList = "tenant_id"),
        @Index(name = "idx_tenant_feature_flags_flag", columnList = "flag_id")
    }
)
@Getter
@Setter
public class TenantFeatureFlag extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flag_id", nullable = false)
    private FeatureFlag flag;

    @NotNull
    @Column(name = "enabled", nullable = false)
    private Boolean enabled = Boolean.FALSE;

    @Min(0)
    @Max(100)
    @Column(name = "rollout_percentage")
    private Integer rolloutPercentage;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @Size(max = 500)
    @Column(name = "reason", length = 500)
    private String reason;
}
