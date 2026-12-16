package com.retail.platform.subscription;

import com.retail.platform.security.AuditService;
import com.retail.platform.tenancy.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BillingService {

    private final SubscriptionRepository subscriptionRepository;
    private final PlanRepository planRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final EntitlementService entitlementService;
    private final PlanQuotaRepository planQuotaRepository;
    private final PlanFeatureRepository planFeatureRepository;
    private final AuditService auditService;

    @Value("${app.billing.dunning.grace-days:7}")
    private int gracePeriodDays = 7;

    @Value("${app.billing.dunning.max-retries:3}")
    private int maxDunningRetries = 3;

    @Transactional
    public Subscription createSubscription(UUID planId, Subscription.BillingCycle billingCycle, Integer quantity) {
        UUID tenantId = requireTenantId();

        List<Subscription.SubscriptionStatus> activeStatuses = List.of(
                Subscription.SubscriptionStatus.ACTIVE,
                Subscription.SubscriptionStatus.TRIALING
        );
        if (subscriptionRepository.existsByTenantIdAndStatusIn(tenantId, activeStatuses)) {
            throw new IllegalStateException("Tenant already has an active subscription");
        }

        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new IllegalArgumentException("Plan not found: " + planId));

        Instant now = Instant.now();
        Instant periodEnd = addBillingCycle(now, billingCycle);

        Subscription subscription = Subscription.builder()
                .tenantId(tenantId)
                .plan(plan)
                .status(Subscription.SubscriptionStatus.TRIALING)
                .billingCycle(billingCycle)
                .currentPeriodStart(now)
                .currentPeriodEnd(periodEnd)
                .trialEndsAt(now.plus(14, ChronoUnit.DAYS))
                .quantity(quantity != null ? quantity : 1)
                .currencyCode(plan.getCurrencyCode())
                .dunningRetryCount(0)
                .build();

        Subscription saved = subscriptionRepository.save(subscription);
        provisionPlanEntitlementsAndQuotas(saved);
        generateInvoice(saved);

        log.info("Created subscription {} for tenant {} with plan {}", saved.getId(), tenantId, plan.getCode());
        return saved;
    }

    @Transactional
    public Subscription upgradeSubscription(UUID newPlanId, Subscription.BillingCycle billingCycle) {
        UUID tenantId = requireTenantId();

        Subscription current = subscriptionRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new IllegalStateException("No active subscription found"));

        if (!current.isActive()) {
            throw new IllegalStateException("Cannot upgrade inactive subscription");
        }

        Plan newPlan = planRepository.findById(newPlanId)
                .orElseThrow(() -> new IllegalArgumentException("Plan not found: " + newPlanId));

        BigDecimal prorationCredit = calculateProrationCredit(current);

        revokePlanEntitlementsAndQuotas(current);

        Instant now = Instant.now();
        current.setPlan(newPlan);
        current.setBillingCycle(billingCycle);
        current.setCurrentPeriodStart(now);
        current.setCurrentPeriodEnd(addBillingCycle(now, billingCycle));
        current.setTrialEndsAt(null);
        current.setStatus(Subscription.SubscriptionStatus.ACTIVE);
        current.setDunningRetryCount(0);
        current.setGracePeriodEndsAt(null);

        Subscription saved = subscriptionRepository.save(current);
        provisionPlanEntitlementsAndQuotas(saved);
        generateProrationInvoice(saved, prorationCredit);

        log.info("Upgraded subscription {} to plan {}", saved.getId(), newPlan.getCode());
        return saved;
    }

    @Transactional
    public Subscription cancelSubscription(boolean cancelAtPeriodEnd) {
        UUID tenantId = requireTenantId();

        Subscription subscription = subscriptionRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new IllegalStateException("No active subscription found"));

        if (cancelAtPeriodEnd) {
            subscription.setCancelAtPeriodEnd(true);
            subscription.setStatus(Subscription.SubscriptionStatus.ACTIVE);
        } else {
            subscription.setStatus(Subscription.SubscriptionStatus.CANCELLED);
            subscription.setCancelledAt(Instant.now());
            revokePlanEntitlementsAndQuotas(subscription);
        }

        Subscription saved = subscriptionRepository.save(subscription);
        log.info("Cancelled subscription {} (at period end: {})", saved.getId(), cancelAtPeriodEnd);
        return saved;
    }

    @Transactional
    public Subscription pauseSubscription() {
        UUID tenantId = requireTenantId();

        Subscription subscription = subscriptionRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new IllegalStateException("No active subscription found"));

        if (subscription.getStatus() != Subscription.SubscriptionStatus.ACTIVE) {
            throw new IllegalStateException("Can only pause active subscriptions");
        }

        subscription.setStatus(Subscription.SubscriptionStatus.PAUSED);
        Subscription saved = subscriptionRepository.save(subscription);
        log.info("Paused subscription {}", saved.getId());
        return saved;
    }

    @Transactional
    public Subscription resumeSubscription() {
        UUID tenantId = requireTenantId();

        Subscription subscription = subscriptionRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new IllegalStateException("No subscription found"));

        if (subscription.getStatus() != Subscription.SubscriptionStatus.PAUSED
                && subscription.getStatus() != Subscription.SubscriptionStatus.SUSPENDED) {
            throw new IllegalStateException("Can only resume paused or suspended subscriptions");
        }

        Instant now = Instant.now();
        subscription.setStatus(Subscription.SubscriptionStatus.ACTIVE);
        subscription.setCurrentPeriodStart(now);
        subscription.setCurrentPeriodEnd(addBillingCycle(now, subscription.getBillingCycle()));
        subscription.setDunningRetryCount(0);
        subscription.setGracePeriodEndsAt(null);

        Subscription saved = subscriptionRepository.save(subscription);
        provisionPlanEntitlementsAndQuotas(saved);

        log.info("Resumed subscription {}", saved.getId());
        return saved;
    }

    @Transactional
    public Invoice generateInvoice(Subscription subscription) {
        BigDecimal amount = subscription.getEffectivePrice()
                .multiply(BigDecimal.valueOf(subscription.getQuantity()));

        if (subscription.isInTrial()) {
            amount = BigDecimal.ZERO;
        }

        BigDecimal taxAmount = calculateTax(amount, subscription.getCurrencyCode());
        BigDecimal totalAmount = amount.add(taxAmount);

        Invoice invoice = Invoice.builder()
                .tenantId(subscription.getTenantId())
                .subscription(subscription)
                .invoiceNumber(generateInvoiceNumber())
                .status(Invoice.InvoiceStatus.OPEN)
                .billingPeriodStart(subscription.getCurrentPeriodStart())
                .billingPeriodEnd(subscription.getCurrentPeriodEnd())
                .subtotal(amount)
                .taxAmount(taxAmount)
                .totalAmount(totalAmount)
                .currencyCode(subscription.getCurrencyCode())
                .dueDate(Instant.now().plus(30, ChronoUnit.DAYS))
                .build();

        Invoice saved = invoiceRepository.save(invoice);
        log.info("Generated invoice {} for subscription {}", saved.getId(), subscription.getId());
        return saved;
    }

    @Transactional
    public Invoice generateProrationInvoice(Subscription subscription, BigDecimal credit) {
        if (credit.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }

        Invoice invoice = Invoice.builder()
                .tenantId(subscription.getTenantId())
                .subscription(subscription)
                .invoiceNumber(generateInvoiceNumber())
                .status(Invoice.InvoiceStatus.OPEN)
                .billingPeriodStart(Instant.now())
                .billingPeriodEnd(subscription.getCurrentPeriodEnd())
                .subtotal(credit.negate())
                .taxAmount(BigDecimal.ZERO)
                .totalAmount(credit.negate())
                .currencyCode(subscription.getCurrencyCode())
                .dueDate(Instant.now().plus(30, ChronoUnit.DAYS))
                .build();

        return invoiceRepository.save(invoice);
    }

    @Transactional
    public Payment processPayment(UUID invoiceId, String paymentMethod, String paymentProvider) {
        UUID tenantId = requireTenantId();

        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found: " + invoiceId));

        if (!invoice.getTenantId().equals(tenantId)) {
            throw new SecurityException("Invoice does not belong to current tenant");
        }

        if (invoice.getStatus() == Invoice.InvoiceStatus.PAID) {
            throw new IllegalStateException("Invoice already paid");
        }

        Payment payment = Payment.builder()
                .tenantId(tenantId)
                .invoice(invoice)
                .amount(invoice.getTotalAmount())
                .currencyCode(invoice.getCurrencyCode())
                .status(Payment.PaymentStatus.PROCESSING)
                .paymentMethod(paymentMethod)
                .paymentProvider(paymentProvider)
                .build();

        Payment saved = paymentRepository.save(payment);

        try {
            String providerPaymentId = chargePaymentProvider(saved);

            saved.setProviderPaymentId(providerPaymentId);
            saved.setStatus(Payment.PaymentStatus.SUCCEEDED);
            saved.setProcessedAt(Instant.now());
            paymentRepository.save(saved);

            invoice.setStatus(Invoice.InvoiceStatus.PAID);
            invoice.setPaidAt(Instant.now());
            invoiceRepository.save(invoice);

            Subscription sub = invoice.getSubscription();
            if (sub != null) {
                boolean wasRecovering = sub.getStatus() == Subscription.SubscriptionStatus.PAST_DUE
                        || sub.getStatus() == Subscription.SubscriptionStatus.SUSPENDED;
                if (wasRecovering
                        || (sub.getStatus() == Subscription.SubscriptionStatus.TRIALING && !sub.isInTrial())) {
                    sub.setStatus(Subscription.SubscriptionStatus.ACTIVE);
                    sub.setDunningRetryCount(0);
                    sub.setGracePeriodEndsAt(null);
                    subscriptionRepository.save(sub);
                    if (wasRecovering) {
                        provisionPlanEntitlementsAndQuotas(sub);
                    }
                }
            }

            log.info("Payment {} succeeded for invoice {}", saved.getId(), invoiceId);
            return saved;

        } catch (Exception e) {
            saved.setStatus(Payment.PaymentStatus.FAILED);
            saved.setFailureCode("PROVIDER_ERROR");
            saved.setFailureMessage(e.getMessage());
            paymentRepository.save(saved);

            log.error("Payment {} failed for invoice {}: {}", saved.getId(), invoiceId, e.getMessage());
            throw new RuntimeException("Payment failed: " + e.getMessage(), e);
        }
    }

    @Transactional
    public void handleFailedPayment(UUID invoiceId) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found: " + invoiceId));

        if (invoice.getSubscription() != null) {
            markSubscriptionPastDue(invoice.getSubscription(), "Failed payment for invoice " + invoice.getInvoiceNumber());
        }

        log.warn("Payment failed for invoice {}, dunning grace period initiated", invoiceId);
    }

    @Transactional
    public Subscription markSubscriptionPastDue(Subscription subscription, String reason) {
        Instant now = Instant.now();
        subscription.setStatus(Subscription.SubscriptionStatus.PAST_DUE);
        int currentRetries = subscription.getDunningRetryCount() != null ? subscription.getDunningRetryCount() : 0;
        subscription.setDunningRetryCount(currentRetries + 1);
        subscription.setLastDunningAt(now);
        if (subscription.getGracePeriodEndsAt() == null) {
            subscription.setGracePeriodEndsAt(now.plus(Math.max(1, gracePeriodDays), ChronoUnit.DAYS));
        }
        Subscription saved = subscriptionRepository.save(subscription);
        auditService.logSecurityEvent(
                "BILLING_SUBSCRIPTION_PAST_DUE",
                saved.getId().toString(),
                "WARN",
                reason + " (retry=" + saved.getDunningRetryCount() + ", graceEndsAt=" + saved.getGracePeriodEndsAt() + ")"
        );
        return saved;
    }

    @Transactional
    public int processDunningCycle(Instant now) {
        List<Subscription> pastDueSubs = subscriptionRepository.findByStatus(Subscription.SubscriptionStatus.PAST_DUE);
        int updated = 0;

        for (Subscription sub : pastDueSubs) {
            String previousTenantId = TenantContext.getCurrentTenantId();
            try {
                TenantContext.setCurrentTenantId(sub.getTenantId().toString());
                List<Invoice> openInvoices = invoiceRepository.findByTenantIdAndStatusIn(
                        sub.getTenantId(), List.of(Invoice.InvoiceStatus.OPEN));
                if (openInvoices.isEmpty()) {
                    sub.setStatus(Subscription.SubscriptionStatus.ACTIVE);
                    sub.setDunningRetryCount(0);
                    sub.setGracePeriodEndsAt(null);
                    subscriptionRepository.save(sub);
                    provisionPlanEntitlementsAndQuotas(sub);
                    updated++;
                    continue;
                }

                int retries = sub.getDunningRetryCount() != null ? sub.getDunningRetryCount() : 0;
                boolean graceExpired = sub.getGracePeriodEndsAt() != null && !sub.getGracePeriodEndsAt().isAfter(now);
                if (graceExpired || retries >= Math.max(1, maxDunningRetries)) {
                    sub.setStatus(Subscription.SubscriptionStatus.SUSPENDED);
                    sub.setLastDunningAt(now);
                    subscriptionRepository.save(sub);
                    revokePlanEntitlementsAndQuotas(sub);
                    auditService.logSecurityEvent(
                            "BILLING_SUBSCRIPTION_SUSPENDED",
                            sub.getId().toString(),
                            "SUSPENDED",
                            "Subscription suspended after grace period expiry or max dunning retries"
                    );
                    updated++;
                } else {
                    sub.setDunningRetryCount(retries + 1);
                    sub.setLastDunningAt(now);
                    subscriptionRepository.save(sub);
                    updated++;
                }
            } finally {
                if (previousTenantId != null) {
                    TenantContext.setCurrentTenantId(previousTenantId);
                } else {
                    TenantContext.clear();
                }
            }
        }
        return updated;
    }

    @Transactional(readOnly = true)
    public Optional<Subscription> getCurrentSubscription() {
        UUID tenantId = requireTenantId();
        return subscriptionRepository.findByTenantId(tenantId);
    }

    @Transactional(readOnly = true)
    public Page<Invoice> getInvoices(Pageable pageable) {
        UUID tenantId = requireTenantId();
        return invoiceRepository.findByTenantId(tenantId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Payment> getPayments(Pageable pageable) {
        UUID tenantId = requireTenantId();
        return paymentRepository.findByTenantId(tenantId, pageable);
    }

    @Transactional
    public void processSubscriptionRenewals() {
        Instant now = Instant.now();
        List<Subscription> expiring = subscriptionRepository.findByCurrentPeriodEndBefore(now);

        for (Subscription sub : expiring) {
            if (sub.getStatus() == Subscription.SubscriptionStatus.CANCELLED) {
                sub.setStatus(Subscription.SubscriptionStatus.EXPIRED);
                revokePlanEntitlementsAndQuotas(sub);
                subscriptionRepository.save(sub);
                continue;
            }

            if (Boolean.TRUE.equals(sub.getCancelAtPeriodEnd())) {
                sub.setStatus(Subscription.SubscriptionStatus.CANCELLED);
                sub.setCancelledAt(now);
                revokePlanEntitlementsAndQuotas(sub);
                subscriptionRepository.save(sub);
                continue;
            }

            Instant newPeriodStart = sub.getCurrentPeriodEnd();
            Instant newPeriodEnd = addBillingCycle(newPeriodStart, sub.getBillingCycle());

            sub.setCurrentPeriodStart(newPeriodStart);
            sub.setCurrentPeriodEnd(newPeriodEnd);
            sub.setStatus(Subscription.SubscriptionStatus.ACTIVE);
            subscriptionRepository.save(sub);

            generateInvoice(sub);

            log.info("Renewed subscription {} for period {} to {}", sub.getId(), newPeriodStart, newPeriodEnd);
        }
    }

    public void provisionPlanEntitlementsAndQuotas(Subscription subscription) {
        if (subscription == null || subscription.getPlan() == null) {
            return;
        }
        List<PlanFeature> features = planFeatureRepository.findByPlanId(subscription.getPlan().getId());
        for (PlanFeature feature : features) {
            if (Boolean.TRUE.equals(feature.getIncluded())) {
                entitlementService.grantEntitlement(new EntitlementService.EntitlementRequest(
                        feature.getFeatureCode(),
                        feature.getFeatureName(),
                        true,
                        null,
                        feature.getMetadata()
                ));
            }
        }

        List<PlanQuota> quotas = planQuotaRepository.findByPlanId(subscription.getPlan().getId());
        for (PlanQuota quota : quotas) {
            entitlementService.setQuota(new EntitlementService.QuotaRequest(
                    quota.getQuotaCode(),
                    quota.getQuotaName(),
                    quota.getLimitValue(),
                    EntitlementService.PeriodType.valueOf(quota.getPeriodType().name()),
                    quota.getPeriodValue(),
                    quota.getResetDayOfMonth(),
                    quota.getMetadata(),
                    EntitlementService.EnforcementAction.valueOf(quota.getEnforcementAction().name())
            ));
        }
    }

    public void revokePlanEntitlementsAndQuotas(Subscription subscription) {
        if (subscription == null || subscription.getPlan() == null) {
            return;
        }
        List<PlanFeature> features = planFeatureRepository.findByPlanId(subscription.getPlan().getId());
        for (PlanFeature feature : features) {
            entitlementService.revokeEntitlement(feature.getFeatureCode());
            entitlementService.revokeEntitlement(subscription.getPlan().getCode() + "_" + feature.getFeatureCode());
        }

        List<PlanQuota> quotas = planQuotaRepository.findByPlanId(subscription.getPlan().getId());
        for (PlanQuota quota : quotas) {
            entitlementService.setQuota(new EntitlementService.QuotaRequest(
                    quota.getQuotaCode(),
                    quota.getQuotaName(),
                    0L,
                    EntitlementService.PeriodType.valueOf(quota.getPeriodType().name()),
                    quota.getPeriodValue(),
                    quota.getResetDayOfMonth(),
                    quota.getMetadata(),
                    EntitlementService.EnforcementAction.valueOf(quota.getEnforcementAction().name())
            ));
        }
    }

    private Instant addBillingCycle(Instant base, Subscription.BillingCycle cycle) {
        var utc = base.atZone(ZoneOffset.UTC);
        return (cycle == Subscription.BillingCycle.ANNUAL ? utc.plusYears(1) : utc.plusMonths(1)).toInstant();
    }

    private BigDecimal calculateProrationCredit(Subscription current) {
        Instant now = Instant.now();
        long totalPeriodSeconds = ChronoUnit.SECONDS.between(current.getCurrentPeriodStart(), current.getCurrentPeriodEnd());
        long usedSeconds = ChronoUnit.SECONDS.between(current.getCurrentPeriodStart(), now);
        long remainingSeconds = totalPeriodSeconds - usedSeconds;

        if (remainingSeconds <= 0 || totalPeriodSeconds <= 0) {
            return BigDecimal.ZERO;
        }

        long totalDays = Math.max(1L, totalPeriodSeconds / 86400L);
        long remainingDays = Math.max(0L, remainingSeconds / 86400L);
        BigDecimal dailyRate = current.getEffectivePrice().divide(BigDecimal.valueOf(totalDays), 4, RoundingMode.HALF_UP);
        return dailyRate.multiply(BigDecimal.valueOf(remainingDays));
    }

    private BigDecimal calculateTax(BigDecimal amount, String currencyCode) {
        if ("USD".equals(currencyCode)) {
            return amount.multiply(new BigDecimal("0.08")).setScale(4, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO;
    }

    private String generateInvoiceNumber() {
        return "INV-" + Instant.now().toEpochMilli() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private String chargePaymentProvider(Payment payment) {
        return "pay_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
    }

    private UUID requireTenantId() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant context available");
        }
        return tenantId;
    }
}