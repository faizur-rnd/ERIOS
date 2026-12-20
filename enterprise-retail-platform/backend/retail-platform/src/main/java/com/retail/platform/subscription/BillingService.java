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

    @Value("${app.billing.stripe.secret-key:}")
    private String stripeSecretKey = "";

    @Value("${app.billing.stripe.api-base-url:https://api.stripe.com}")
    private String stripeApiBaseUrl = "https://api.stripe.com";

    private static final java.util.Set<String> ZERO_DECIMAL_CURRENCIES = java.util.Set.of(
            "BIF", "CLP", "DJF", "GNF", "JPY", "KMF", "KRW", "MGA",
            "PYG", "RWF", "UGX", "VND", "VUV", "XAF", "XOF", "XPF"
    );

    private static final java.net.http.HttpClient STRIPE_HTTP_CLIENT = java.net.http.HttpClient.newBuilder()
            .connectTimeout(java.time.Duration.ofSeconds(10))
            .build();

    private static final com.fasterxml.jackson.databind.ObjectMapper JSON_MAPPER =
            new com.fasterxml.jackson.databind.ObjectMapper();

    public void setStripeSecretKeyForTesting(String secretKey) {
        this.stripeSecretKey = secretKey != null ? secretKey : "";
    }

    public void setStripeApiBaseUrlForTesting(String apiBaseUrl) {
        this.stripeApiBaseUrl = apiBaseUrl != null && !apiBaseUrl.isBlank()
                ? apiBaseUrl : "https://api.stripe.com";
    }

    @Transactional
    public Subscription createSubscription(UUID planId, Subscription.BillingCycle billingCycle, Integer quantity) {
        UUID tenantId = requireTenantId();

        List<Subscription.SubscriptionStatus> blockingStatuses = List.of(
                Subscription.SubscriptionStatus.ACTIVE,
                Subscription.SubscriptionStatus.TRIALING,
                Subscription.SubscriptionStatus.PAST_DUE,
                Subscription.SubscriptionStatus.SUSPENDED,
                Subscription.SubscriptionStatus.PAUSED
        );
        if (subscriptionRepository.existsByTenantIdAndStatusIn(tenantId, blockingStatuses)) {
            throw new IllegalStateException("Tenant already has an existing subscription; manage or settle it before creating a new one");
        }

        int resolvedQuantity = quantity != null ? quantity : 1;
        if (resolvedQuantity < 1) {
            throw new IllegalArgumentException("Subscription quantity must be at least 1");
        }

        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new IllegalArgumentException("Plan not found: " + planId));
        if (!Boolean.TRUE.equals(plan.getActive())) {
            throw new IllegalStateException("Cannot subscribe to an inactive plan: " + plan.getCode());
        }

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
                .quantity(resolvedQuantity)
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
            throw new IllegalStateException("Cannot change inactive subscription");
        }

        Plan newPlan = planRepository.findById(newPlanId)
                .orElseThrow(() -> new IllegalArgumentException("Plan not found: " + newPlanId));
        if (!Boolean.TRUE.equals(newPlan.getActive())) {
            throw new IllegalStateException("Cannot switch to an inactive plan: " + newPlan.getCode());
        }

        String previousPlanCode = current.getPlan() != null ? current.getPlan().getCode() : "NONE";
        int quantity = current.getQuantity() != null && current.getQuantity() > 0 ? current.getQuantity() : 1;
        BigDecimal prorationCredit = current.isInTrial()
                ? BigDecimal.ZERO
                : calculateProrationCredit(current).multiply(BigDecimal.valueOf(quantity));

        revokePlanEntitlementsAndQuotas(current);

        Instant now = Instant.now();
        current.setPlan(newPlan);
        current.setPriceOverride(null);
        current.setBillingCycle(billingCycle);
        current.setCurrencyCode(newPlan.getCurrencyCode());
        current.setCurrentPeriodStart(now);
        current.setCurrentPeriodEnd(addBillingCycle(now, billingCycle));
        current.setTrialEndsAt(null);
        current.setStatus(Subscription.SubscriptionStatus.ACTIVE);
        current.setDunningRetryCount(0);
        current.setGracePeriodEndsAt(null);

        Subscription saved = subscriptionRepository.save(current);
        provisionPlanEntitlementsAndQuotas(saved);
        generatePlanChangeInvoice(saved, previousPlanCode, prorationCredit);

        log.info("Changed subscription {} from plan {} to {} (cycle={}, credit={})",
                saved.getId(), previousPlanCode, newPlan.getCode(), billingCycle, prorationCredit);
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
    public Invoice generatePlanChangeInvoice(Subscription subscription, String previousPlanCode, BigDecimal prorationCredit) {
        BigDecimal credit = prorationCredit != null ? prorationCredit.max(BigDecimal.ZERO) : BigDecimal.ZERO;
        int quantity = subscription.getQuantity() != null && subscription.getQuantity() > 0 ? subscription.getQuantity() : 1;
        BigDecimal newCycleCharge = subscription.getEffectivePrice()
                .multiply(BigDecimal.valueOf(quantity));
        BigDecimal netSubtotal = newCycleCharge.subtract(credit).setScale(4, RoundingMode.HALF_UP);

        if (netSubtotal.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }

        BigDecimal taxAmount = netSubtotal.compareTo(BigDecimal.ZERO) > 0
                ? calculateTax(netSubtotal, subscription.getCurrencyCode())
                : BigDecimal.ZERO;
        BigDecimal totalAmount = netSubtotal.add(taxAmount);

        String changeType = netSubtotal.compareTo(BigDecimal.ZERO) > 0 ? "plan_upgrade_net" : "plan_downgrade_credit";
        String metadataJson;
        try {
            metadataJson = JSON_MAPPER.writeValueAsString(java.util.Map.of(
                    "type", changeType,
                    "previousPlanCode", previousPlanCode != null ? previousPlanCode : "",
                    "newPlanCode", subscription.getPlan() != null ? subscription.getPlan().getCode() : "",
                    "newCycleCharge", newCycleCharge.setScale(4, RoundingMode.HALF_UP),
                    "prorationCredit", credit.setScale(4, RoundingMode.HALF_UP)
            ));
        } catch (Exception e) {
            metadataJson = "{}";
        }

        Invoice invoice = Invoice.builder()
                .tenantId(subscription.getTenantId())
                .subscription(subscription)
                .invoiceNumber(generateInvoiceNumber())
                .status(Invoice.InvoiceStatus.OPEN)
                .billingPeriodStart(subscription.getCurrentPeriodStart())
                .billingPeriodEnd(subscription.getCurrentPeriodEnd())
                .subtotal(netSubtotal)
                .taxAmount(taxAmount)
                .totalAmount(totalAmount)
                .currencyCode(subscription.getCurrencyCode())
                .dueDate(Instant.now().plus(30, ChronoUnit.DAYS))
                .metadata(metadataJson)
                .build();

        return invoiceRepository.save(invoice);
    }

    @Transactional
    public Invoice generateProrationInvoice(Subscription subscription, BigDecimal credit) {
        return generatePlanChangeInvoice(subscription, "", credit);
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
            ProviderChargeResult chargeResult = chargePaymentProvider(saved);

            saved.setProviderPaymentId(chargeResult.providerPaymentId());
            if (chargeResult.settled()) {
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
            } else {
                saved.setStatus(Payment.PaymentStatus.PROCESSING);
                paymentRepository.save(saved);
                log.info("Payment {} awaiting async confirmation (status={}) for invoice {}",
                        saved.getId(), chargeResult.status(), invoiceId);
            }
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
            String previousTenantId = TenantContext.getCurrentTenantId();
            try {
                TenantContext.setCurrentTenantId(sub.getTenantId().toString());
                if (sub.getStatus() == Subscription.SubscriptionStatus.CANCELLED) {
                    sub.setStatus(Subscription.SubscriptionStatus.EXPIRED);
                    revokePlanEntitlementsAndQuotas(sub);
                    subscriptionRepository.save(sub);
                    continue;
                }

                if (sub.getStatus() == Subscription.SubscriptionStatus.EXPIRED
                        || sub.getStatus() == Subscription.SubscriptionStatus.PAUSED
                        || sub.getStatus() == Subscription.SubscriptionStatus.SUSPENDED
                        || sub.getStatus() == Subscription.SubscriptionStatus.PAST_DUE) {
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
            } finally {
                if (previousTenantId != null) {
                    TenantContext.setCurrentTenantId(previousTenantId);
                } else {
                    TenantContext.clear();
                }
            }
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

    private record ProviderChargeResult(String providerPaymentId, String status) {
        boolean settled() {
            return "succeeded".equalsIgnoreCase(status);
        }
    }

    private ProviderChargeResult chargePaymentProvider(Payment payment) {
        BigDecimal amount = payment.getAmount() != null ? payment.getAmount() : BigDecimal.ZERO;
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            payment.setProviderResponse("{\"status\":\"succeeded\",\"mode\":\"zero_amount_credit\"}");
            return new ProviderChargeResult("zero_" + payment.getId(), "succeeded");
        }

        if (stripeSecretKey == null || stripeSecretKey.isBlank()) {
            throw new IllegalStateException("Stripe payment provider is not configured (STRIPE_SECRET_KEY missing)");
        }

        String baseUrl = stripeApiBaseUrl != null ? stripeApiBaseUrl.replaceAll("/+$", "") : "https://api.stripe.com";
        if (!baseUrl.startsWith("https://")
                && !baseUrl.startsWith("http://localhost")
                && !baseUrl.startsWith("http://127.0.0.1")) {
            throw new IllegalStateException("Stripe API base URL must use HTTPS");
        }

        String currency = (payment.getCurrencyCode() != null && !payment.getCurrencyCode().isBlank()
                ? payment.getCurrencyCode() : "USD").toUpperCase();
        long minorUnits = toMinorCurrencyUnits(amount, currency);

        StringBuilder form = new StringBuilder();
        appendFormField(form, "amount", String.valueOf(minorUnits));
        appendFormField(form, "currency", currency.toLowerCase());
        appendFormField(form, "metadata[tenant_id]", String.valueOf(payment.getTenantId()));
        appendFormField(form, "metadata[payment_id]", String.valueOf(payment.getId()));
        if (payment.getInvoice() != null && payment.getInvoice().getId() != null) {
            appendFormField(form, "metadata[invoice_id]", String.valueOf(payment.getInvoice().getId()));
            appendFormField(form, "description", "ERIOS Invoice " + payment.getInvoice().getInvoiceNumber());
        }
        String pm = payment.getPaymentMethod();
        if (pm != null && pm.startsWith("pm_")) {
            appendFormField(form, "payment_method", pm);
            appendFormField(form, "confirm", "true");
            appendFormField(form, "automatic_payment_methods[enabled]", "true");
            appendFormField(form, "automatic_payment_methods[allow_redirects]", "never");
        } else {
            appendFormField(form, "automatic_payment_methods[enabled]", "true");
            appendFormField(form, "automatic_payment_methods[allow_redirects]", "never");
        }

        String idempotencyKey = "erios-payment-" + (payment.getId() != null ? payment.getId() : UUID.randomUUID());

        try {
            java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create(baseUrl + "/v1/payment_intents"))
                    .timeout(java.time.Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + stripeSecretKey.trim())
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .header("Idempotency-Key", idempotencyKey)
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(form.toString()))
                    .build();

            java.net.http.HttpResponse<String> response = STRIPE_HTTP_CLIENT.send(
                    request, java.net.http.HttpResponse.BodyHandlers.ofString());
            com.fasterxml.jackson.databind.JsonNode root = JSON_MAPPER.readTree(response.body());

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String code = root.path("error").path("code").asText("STRIPE_ERROR_" + response.statusCode());
                String message = root.path("error").path("message").asText("Payment declined by provider");
                payment.setFailureCode(code);
                payment.setFailureMessage(message);
                payment.setProviderResponse(JSON_MAPPER.writeValueAsString(java.util.Map.of(
                        "httpStatus", response.statusCode(),
                        "errorCode", code
                )));
                throw new IllegalStateException(message);
            }

            String intentId = root.path("id").asText("");
            String intentStatus = root.path("status").asText("");
            payment.setProviderResponse(JSON_MAPPER.writeValueAsString(java.util.Map.of(
                    "id", intentId,
                    "status", intentStatus,
                    "provider", "stripe"
            )));

            if (intentId.isBlank()) {
                throw new IllegalStateException("Stripe response did not include a payment intent id");
            }
            if ("requires_payment_method".equals(intentStatus) || "canceled".equals(intentStatus)) {
                throw new IllegalStateException("Payment intent could not be completed (status=" + intentStatus + ")");
            }
            return new ProviderChargeResult(intentId, intentStatus);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Stripe payment request failed: " + e.getMessage(), e);
        }
    }

    private static long toMinorCurrencyUnits(BigDecimal amount, String currencyCode) {
        if (ZERO_DECIMAL_CURRENCIES.contains(currencyCode)) {
            return amount.setScale(0, RoundingMode.HALF_UP).longValueExact();
        }
        return amount.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    private static void appendFormField(StringBuilder sb, String key, String value) {
        if (value == null) {
            return;
        }
        if (sb.length() > 0) {
            sb.append('&');
        }
        sb.append(java.net.URLEncoder.encode(key, java.nio.charset.StandardCharsets.UTF_8));
        sb.append('=');
        sb.append(java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8));
    }

    private UUID requireTenantId() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant context available");
        }
        return tenantId;
    }
}