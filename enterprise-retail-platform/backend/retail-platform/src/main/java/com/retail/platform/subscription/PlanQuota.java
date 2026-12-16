package com.retail.platform.subscription;

import com.retail.platform.common.BaseEntity;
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
@Table(name = "plan_quotas", indexes = {
    @Index(name = "idx_plan_quotas_plan", columnList = "plan_id"),
    @Index(name = "idx_plan_quotas_code", columnList = "quota_code"),
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_plan_quotas_plan_code", columnNames = {"plan_id", "quota_code"})
})
@Getter
@Setter
public class PlanQuota extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "plan_id", nullable = false)
    private Plan plan;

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
    private Quota.PeriodType periodType = Quota.PeriodType.MONTHLY;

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
    private Quota.EnforcementAction enforcementAction = Quota.EnforcementAction.DENY;
}