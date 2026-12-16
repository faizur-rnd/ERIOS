package com.retail.platform.subscription;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.tenancy.Tenant;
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
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

@Entity
@Table(name = "quotas", indexes = {
    @Index(name = "idx_quotas_tenant", columnList = "tenant_id"),
    @Index(name = "idx_quotas_code", columnList = "quota_code"),
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_quotas_tenant_code", columnNames = {"tenant_id", "quota_code"})
})
@Getter
@Setter
public class Quota extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotNull
    @Size(max = 100)
    @Column(name = "quota_code", nullable = false, length = 100)
    private String quotaCode;

    @Size(max = 255)
    @Column(name = "quota_name", length = 255)
    private String quotaName;

    @NotNull
    @Column(name = "limit_value", nullable = false)
    private Long limitValue = 0L;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "period_type", nullable = false, length = 20)
    private PeriodType periodType = PeriodType.MONTHLY;

    @NotNull
    @Column(name = "period_value", nullable = false)
    private Integer periodValue = 1;

    @Column(name = "reset_day_of_month")
    private Integer resetDayOfMonth = 1;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", columnDefinition = "JSONB")
    private Map<String, Object> metadata;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "enforcement_action", nullable = false, length = 20)
    private EnforcementAction enforcementAction = EnforcementAction.DENY;

    public enum PeriodType {
        HOURLY, DAILY, WEEKLY, MONTHLY, YEARLY
    }

    public enum EnforcementAction {
        DENY, WARN, ALLOW_OVERAGE
    }
}