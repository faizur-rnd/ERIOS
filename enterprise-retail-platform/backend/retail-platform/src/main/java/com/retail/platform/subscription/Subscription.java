package com.retail.platform.subscription;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "subscriptions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Subscription {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private Plan plan;

    @Column(name = "status", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private SubscriptionStatus status;

    @Column(name = "billing_cycle", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private BillingCycle billingCycle;

    @Column(name = "current_period_start", nullable = false)
    private Instant currentPeriodStart;

    @Column(name = "current_period_end", nullable = false)
    private Instant currentPeriodEnd;

    @Column(name = "trial_ends_at")
    private Instant trialEndsAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "cancel_at_period_end", nullable = false)
    private Boolean cancelAtPeriodEnd = false;

    @Column(name = "quantity", nullable = false)
    private Integer quantity = 1;

    @Column(name = "price_override", precision = 15, scale = 4)
    private BigDecimal priceOverride;

    @Column(name = "currency_code", length = 3)
    private String currencyCode = "USD";

    @Column(name = "dunning_retry_count", nullable = false)
    @Builder.Default
    private Integer dunningRetryCount = 0;

    @Column(name = "grace_period_ends_at")
    private Instant gracePeriodEndsAt;

    @Column(name = "last_dunning_at")
    private Instant lastDunningAt;

    @Column(name = "external_subscription_id", length = 255)
    private String externalSubscriptionId;

    @Column(name = "metadata", columnDefinition = "jsonb")
    private String metadata = "{}";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "updated_by")
    private UUID updatedBy;

    public enum SubscriptionStatus {
        TRIALING,
        ACTIVE,
        PAST_DUE,
        CANCELLED,
        EXPIRED,
        PAUSED,
        SUSPENDED
    }

    public enum BillingCycle {
        MONTHLY,
        ANNUAL
    }

    public boolean isActive() {
        return status == SubscriptionStatus.ACTIVE || status == SubscriptionStatus.TRIALING;
    }

    public boolean isInTrial() {
        return status == SubscriptionStatus.TRIALING && trialEndsAt != null && trialEndsAt.isAfter(Instant.now());
    }

    public BigDecimal getEffectivePrice() {
        return priceOverride != null ? priceOverride :
                (billingCycle == BillingCycle.ANNUAL ? plan.getAnnualPrice() : plan.getMonthlyPrice());
    }
}