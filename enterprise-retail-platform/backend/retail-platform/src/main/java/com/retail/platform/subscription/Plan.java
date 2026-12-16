package com.retail.platform.subscription;

import com.retail.platform.common.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "subscription_plans", indexes = {
    @Index(name = "idx_plans_code", columnList = "code"),
    @Index(name = "idx_plans_active", columnList = "active"),
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_plans_code", columnNames = {"code"})
})
@Getter
@Setter
public class Plan extends BaseEntity {

    @NotBlank
    @Size(max = 50)
    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Size(max = 1000)
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "plan_type", nullable = false, length = 30)
    private PlanType planType = PlanType.SAAS;

    @NotNull
    @Column(name = "active", nullable = false)
    private Boolean active = true;

    @Column(name = "monthly_price", precision = 15, scale = 4)
    private BigDecimal monthlyPrice = BigDecimal.ZERO;

    @Column(name = "annual_price", precision = 15, scale = 4)
    private BigDecimal annualPrice = BigDecimal.ZERO;

    @Size(max = 3)
    @Column(name = "currency_code", length = 3)
    private String currencyCode = "USD";

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PlanFeature> features = new ArrayList<>();

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PlanQuota> quotas = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", columnDefinition = "JSONB")
    private Map<String, Object> metadata;

    public enum PlanType {
        TRIAL, STARTER, PROFESSIONAL, ENTERPRISE, CUSTOM, SAAS
    }
}