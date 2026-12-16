package com.retail.platform.subscription;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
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

    @Transactional
    public Subscription createSubscription(UUID planId, Subscription.BillingCycle billingCycle, Integer quantity) {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();

        // Check if tenant already has an active subscription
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
        Instant periodEnd = billingCycle == Subscription.BillingCycle.MONTHLY ?
                now.plus(1, ChronoUnit.MONTHS) : now.plus(1, ChronoUnit.YEARS);

        Subscription subscription = Subscription.builder()
                .tenantId(tenantId)
                .plan(plan)
                .status(Subscription.SubscriptionStatus.TRIALING)
                .billingCycle(billingCycle)
                .currentPeriodStart(now)
                .currentPeriodEnd(periodEnd)
                .trialEndsAt(now.plus(14, ChronoUnit.DAYS)) // 14-day trial
                .quantity(quantity != null ? quantity : 1)
                .currencyCode(plan.getCurrencyCode())
                .build();

        Subscription saved = subscriptionRepository.save(subscription);

        // Grant entitlements and quotas from plan
        provisionPlanEntitlementsAndQuotas(saved);

        // Generate first invoice (for trial it will be $0)
        generateInvoice(saved);

        log.info("Created subscription {} for tenant {} with plan {}", saved.getId(), tenantId, plan.getCode());
        return saved;
    }

    @Transactional
    public Subscription upgradeSubscription(UUID newPlanId, Subscription.BillingCycle billingCycle) {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();

        Subscription current = subscriptionRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new IllegalStateException("No active subscription found"));

        if (!current.isActive()) {
            throw new IllegalStateException("Cannot upgrade inactive subscription");
        }

        Plan newPlan = planRepository.findById(newPlanId)
                .orElseThrow(() -> new IllegalArgumentException("Plan not found: " + newPlanId));

        // Calculate proration
        BigDecimal prorationCredit = calculateProrationCredit(current);

        // Update subscription
        current.setPlan(newPlan);
        current.setBillingCycle(billingCycle);
        current.setCurrentPeriodStart(Instant.now());
        current.setCurrentPeriodEnd(billingCycle == Subscription.BillingCycle.MONTHLY ?
                Instant.now().plus(1, ChronoUnit.MONTHS) : Instant.now().plus(1, ChronoUnit.YEARS));
        current.setTrialEndsAt(null); // No trial on upgrades
        current.setStatus(Subscription.SubscriptionStatus.ACTIVE);

        Subscription saved = subscriptionRepository.save(current);

        // Re-provision entitlements and quotas
        revokePlanEntitlementsAndQuotas(current);
        provisionPlanEntitlementsAndQuotas(saved);

        // Generate proration invoice
        generateProrationInvoice(saved, prorationCredit);

        log.info("Upgraded subscription {} to plan {}", saved.getId(), newPlan.getCode());
        return saved;
    }

    @Transactional
    public Subscription cancelSubscription(boolean cancelAtPeriodEnd) {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();

        Subscription subscription = subscriptionRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new IllegalStateException("No active subscription found"));

        if (cancelAtPeriodEnd) {
            subscription.setCancelAtPeriodEnd(true);
            subscription.setStatus(Subscription.SubscriptionStatus.ACTIVE);
        } else {
            subscription.setStatus(Subscription.SubscriptionStatus.CANCELLED);
            subscription.setCancelledAt(Instant.now());
            // Revoke entitlements immediately
            revokePlanEntitlementsAndQuotas(subscription);
        }

        Subscription saved = subscriptionRepository.save(subscription);
        log.info("Cancelled subscription {} (at period end: {})", saved.getId(), cancelAtPeriodEnd);
        return saved;
    }

    @Transactional
    public Subscription pauseSubscription() {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();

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
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();

        Subscription subscription = subscriptionRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new IllegalStateException("No subscription found"));

        if (subscription.getStatus() != Subscription.SubscriptionStatus.PAUSED) {
            throw new IllegalStateException("Can only resume paused subscriptions");
        }

        subscription.setStatus(Subscription.SubscriptionStatus.ACTIVE);
        subscription.setCurrentPeriodStart(Instant.now());
        subscription.setCurrentPeriodEnd(subscription.getBillingCycle() == Subscription.BillingCycle.MONTHLY ?
                Instant.now().plus(1, ChronoUnit.MONTHS) : Instant.now().plus(1, ChronoUnit.YEARS));

        Subscription saved = subscriptionRepository.save(subscription);
        provisionPlanEntitlementsAndQuotas(saved);

        log.info("Resumed subscription {}", saved.getId());
        return saved;
    }

    @Transactional
    public Invoice generateInvoice(Subscription subscription) {
        BigDecimal amount = subscription.getEffectivePrice()
                .multiply(BigDecimal.valueOf(subscription.getQuantity()));

        // Trial period - no charge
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
                .subtotal(credit.negate()) // Negative for credit
                .taxAmount(BigDecimal.ZERO)
                .totalAmount(credit.negate())
                .currencyCode(subscription.getCurrencyCode())
                .dueDate(Instant.now().plus(30, ChronoUnit.DAYS))
                .build();

        return invoiceRepository.save(invoice);
    }

    @Transactional
    public Payment processPayment(UUID invoiceId, String paymentMethod, String paymentProvider) {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();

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
            // Simulate payment provider call
            String providerPaymentId = chargePaymentProvider(saved);

            saved.setProviderPaymentId(providerPaymentId);
            saved.setStatus(Payment.PaymentStatus.SUCCEEDED);
            saved.setProcessedAt(Instant.now());
            paymentRepository.save(saved);

            // Mark invoice as paid
            invoice.setStatus(Invoice.InvoiceStatus.PAID);
            invoice.setPaidAt(Instant.now());
            invoiceRepository.save(invoice);

            // If this was the first payment on a trial subscription, activate it
            if (invoice.getSubscription() != null &&
                invoice.getSubscription().getStatus() == Subscription.SubscriptionStatus.TRIALING &&
                !invoice.getSubscription().isInTrial()) {
                invoice.getSubscription().setStatus(Subscription.SubscriptionStatus.ACTIVE);
                subscriptionRepository.save(invoice.getSubscription());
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

        // Move subscription to past_due
        if (invoice.getSubscription() != null) {
            Subscription subscription = invoice.getSubscription();
            subscription.setStatus(Subscription.SubscriptionStatus.PAST_DUE);
            subscriptionRepository.save(subscription);
        }

        // Retry logic would go here (dunning)
        log.warn("Payment failed for invoice {}, subscription moved to PAST_DUE", invoiceId);
    }

    @Transactional(readOnly = true)
    public Optional<Subscription> getCurrentSubscription() {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();
        return subscriptionRepository.findByTenantId(tenantId);
    }

    @Transactional(readOnly = true)
    public Page<Invoice> getInvoices(Pageable pageable) {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();
        return invoiceRepository.findByTenantId(tenantId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Payment> getPayments(Pageable pageable) {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();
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

            if (sub.getCancelAtPeriodEnd()) {
                sub.setStatus(Subscription.SubscriptionStatus.CANCELLED);
                sub.setCancelledAt(now);
                revokePlanEntitlementsAndQuotas(sub);
                subscriptionRepository.save(sub);
                continue;
            }

            // Renew subscription
            Instant newPeriodStart = sub.getCurrentPeriodEnd();
            Instant newPeriodEnd = sub.getBillingCycle() == Subscription.BillingCycle.MONTHLY ?
                    newPeriodStart.plus(1, ChronoUnit.MONTHS) : newPeriodStart.plus(1, ChronoUnit.YEARS);

            sub.setCurrentPeriodStart(newPeriodStart);
            sub.setCurrentPeriodEnd(newPeriodEnd);
            sub.setStatus(Subscription.SubscriptionStatus.ACTIVE);
            subscriptionRepository.save(sub);

            // Generate renewal invoice
            generateInvoice(sub);

            log.info("Renewed subscription {} for period {} to {}", sub.getId(), newPeriodStart, newPeriodEnd);
        }
    }

    private void provisionPlanEntitlementsAndQuotas(Subscription subscription) {
        // Grant features
        List<PlanFeature> features = planFeatureRepository.findByPlanId(subscription.getPlan().getId());
        for (PlanFeature feature : features) {
            if (feature.getIncluded()) {
                entitlementService.grantEntitlement(new EntitlementService.EntitlementRequest(
                        subscription.getPlan().getCode() + "_" + feature.getFeatureCode(),
                        feature.getFeatureName(),
                        true,
                        null,
                        feature.getMetadata()
                ));
            }
        }

        // Set quotas
        List<PlanQuota> quotas = planQuotaRepository.findByPlanId(subscription.getPlan().getId());
        for (PlanQuota quota : quotas) {
            entitlementService.setQuota(new EntitlementService.QuotaRequest(
                    subscription.getPlan().getCode() + "_" + quota.getQuotaCode(),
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

    private void revokePlanEntitlementsAndQuotas(Subscription subscription) {
        List<PlanFeature> features = planFeatureRepository.findByPlanId(subscription.getPlan().getId());
        for (PlanFeature feature : features) {
            entitlementService.revokeEntitlement(subscription.getPlan().getCode() + "_" + feature.getFeatureCode());
        }

        List<PlanQuota> quotas = planQuotaRepository.findByPlanId(subscription.getPlan().getId());
        for (PlanQuota quota : quotas) {
            // Set quota to 0 effectively revokes it
            entitlementService.setQuota(new EntitlementService.QuotaRequest(
                    subscription.getPlan().getCode() + "_" + quota.getQuotaCode(),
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

    private BigDecimal calculateProrationCredit(Subscription current) {
        Instant now = Instant.now();
        long totalPeriodSeconds = ChronoUnit.SECONDS.between(current.getCurrentPeriodStart(), current.getCurrentPeriodEnd());
        long usedSeconds = ChronoUnit.SECONDS.between(current.getCurrentPeriodStart(), now);
        long remainingSeconds = totalPeriodSeconds - usedSeconds;

        if (remainingSeconds <= 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal dailyRate = current.getEffectivePrice().divide(BigDecimal.valueOf(totalPeriodSeconds / 86400), 4, RoundingMode.HALF_UP);
        return dailyRate.multiply(BigDecimal.valueOf(remainingSeconds / 86400));
    }

    private BigDecimal calculateTax(BigDecimal amount, String currencyCode) {
        // Simplified tax calculation - in production integrate with tax service
        if ("USD".equals(currencyCode)) {
            return amount.multiply(new BigDecimal("0.08")).setScale(4, RoundingMode.HALF_UP); // 8% tax
        }
        return BigDecimal.ZERO;
    }

    private String generateInvoiceNumber() {
        return "INV-" + Instant.now().toEpochMilli() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private String chargePaymentProvider(Payment payment) {
        // In production, integrate with Stripe, Braintree, etc.
        // For now, simulate successful payment
        return "pay_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
    }
}