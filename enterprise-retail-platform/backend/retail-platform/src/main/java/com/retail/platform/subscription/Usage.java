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

import java.time.Instant;

@Entity
@Table(name = "usages", indexes = {
    @Index(name = "idx_usages_tenant", columnList = "tenant_id"),
    @Index(name = "idx_usages_quota", columnList = "quota_code"),
    @Index(name = "idx_usages_period", columnList = "period_start, period_end"),
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_usages_tenant_quota_period", columnNames = {"tenant_id", "quota_code", "period_start"})
})
@Getter
@Setter
public class Usage extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotNull
    @Size(max = 100)
    @Column(name = "quota_code", nullable = false, length = 100)
    private String quotaCode;

    @NotNull
    @Column(name = "period_start", nullable = false)
    private Instant periodStart;

    @NotNull
    @Column(name = "period_end", nullable = false)
    private Instant periodEnd;

    @NotNull
    @Column(name = "quantity", nullable = false)
    private Long quantity = 0L;

    @Column(name = "last_updated_at")
    private Instant lastUpdatedAt;
}