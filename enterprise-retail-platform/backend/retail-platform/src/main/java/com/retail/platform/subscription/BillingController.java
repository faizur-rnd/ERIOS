package com.retail.platform.subscription;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/billing")
@RequiredArgsConstructor
@Slf4j
public class BillingController {

    private final BillingService billingService;
    private final EntitlementService entitlementService;
    private final SubscriptionRepository subscriptionRepository;
    private final PlanRepository planRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;

    @GetMapping("/subscription")
    @PreAuthorize("@authz.hasPermission('subscriptions:read', 'TENANT', null)")
    public ResponseEntity<?> getCurrentSubscription() {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();
        var subscription = subscriptionRepository.findByTenantId(tenantId);
        return subscription.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/plans")
    @PreAuthorize("@authz.hasPermission('subscriptions:read', 'TENANT', null)")
    public ResponseEntity<List<Plan>> getAvailablePlans() {
        List<Plan> plans = planRepository.findByActiveTrue();
        return ResponseEntity.ok(plans);
    }

    @PostMapping("/subscription")
    @PreAuthorize("@authz.hasPermission('subscriptions:write', 'TENANT', null)")
    public ResponseEntity<Subscription> createSubscription(
            @RequestParam UUID planId,
            @RequestParam(defaultValue = "MONTHLY") Subscription.BillingCycle billingCycle,
            @RequestParam(defaultValue = "1") Integer quantity) {

        Subscription subscription = billingService.createSubscription(planId, billingCycle, quantity);
        return ResponseEntity.ok(subscription);
    }

    @PutMapping("/subscription/upgrade")
    @PreAuthorize("@authz.hasPermission('subscriptions:write', 'TENANT', null)")
    public ResponseEntity<Subscription> upgradeSubscription(
            @RequestParam UUID planId,
            @RequestParam(defaultValue = "MONTHLY") Subscription.BillingCycle billingCycle) {

        Subscription subscription = billingService.upgradeSubscription(planId, billingCycle);
        return ResponseEntity.ok(subscription);
    }

    @PutMapping("/subscription/downgrade")
    @PreAuthorize("@authz.hasPermission('subscriptions:write', 'TENANT', null)")
    public ResponseEntity<Subscription> downgradeSubscription(
            @RequestParam UUID planId,
            @RequestParam(defaultValue = "MONTHLY") Subscription.BillingCycle billingCycle) {

        Subscription subscription = billingService.upgradeSubscription(planId, billingCycle);
        return ResponseEntity.ok(subscription);
    }

    @PostMapping("/subscription/cancel")
    @PreAuthorize("@authz.hasPermission('subscriptions:write', 'TENANT', null)")
    public ResponseEntity<Subscription> cancelSubscription(
            @RequestParam(defaultValue = "true") boolean cancelAtPeriodEnd) {

        Subscription subscription = billingService.cancelSubscription(cancelAtPeriodEnd);
        return ResponseEntity.ok(subscription);
    }

    @PostMapping("/subscription/pause")
    @PreAuthorize("@authz.hasPermission('subscriptions:write', 'TENANT', null)")
    public ResponseEntity<Subscription> pauseSubscription() {
        Subscription subscription = billingService.pauseSubscription();
        return ResponseEntity.ok(subscription);
    }

    @PostMapping("/subscription/resume")
    @PreAuthorize("@authz.hasPermission('subscriptions:write', 'TENANT', null)")
    public ResponseEntity<Subscription> resumeSubscription() {
        Subscription subscription = billingService.resumeSubscription();
        return ResponseEntity.ok(subscription);
    }

    @GetMapping("/invoices")
    @PreAuthorize("@authz.hasPermission('invoices:read', 'TENANT', null)")
    public ResponseEntity<Page<Invoice>> getInvoices(
            @PageableDefault(size = 20) Pageable pageable) {
        Page<Invoice> invoices = billingService.getInvoices(pageable);
        return ResponseEntity.ok(invoices);
    }

    @GetMapping("/invoices/{invoiceId}")
    @PreAuthorize("@authz.hasPermission('invoices:read', 'TENANT', null)")
    public ResponseEntity<Invoice> getInvoice(@PathVariable UUID invoiceId) {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();
        var invoice = invoiceRepository.findById(invoiceId);
        return invoice.filter(i -> i.getTenantId().equals(tenantId))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/invoices/{invoiceId}/pay")
    @PreAuthorize("@authz.hasPermission('invoices:write', 'TENANT', null)")
    public ResponseEntity<Payment> payInvoice(
            @PathVariable UUID invoiceId,
            @RequestParam String paymentMethod,
            @RequestParam String paymentProvider) {
        Payment payment = billingService.processPayment(invoiceId, paymentMethod, paymentProvider);
        return ResponseEntity.ok(payment);
    }

    @GetMapping("/payments")
    @PreAuthorize("@authz.hasPermission('payments:read', 'TENANT', null)")
    public ResponseEntity<Page<Payment>> getPayments(
            @PageableDefault(size = 20) Pageable pageable) {
        Page<Payment> payments = billingService.getPayments(pageable);
        return ResponseEntity.ok(payments);
    }

    @GetMapping("/usage")
    @PreAuthorize("@authz.hasPermission('subscriptions:read', 'TENANT', null)")
    public ResponseEntity<Map<String, Object>> getUsageSummary() {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();
        var subscription = subscriptionRepository.findByTenantId(tenantId);
        var entitlements = entitlementService.listEntitlements();
        var quotas = entitlementService.listQuotas();
        var usageByQuota = new java.util.LinkedHashMap<String, EntitlementService.UsageSummary>();
        for (var q : quotas) {
            usageByQuota.put(q.getQuotaCode(), entitlementService.getUsageSummary(q.getQuotaCode()));
        }

        Map<String, Object> summary = new java.util.LinkedHashMap<>();
        summary.put("subscription", subscription.orElse(null));
        summary.put("entitlements", entitlements);
        summary.put("quotas", quotas);
        summary.put("usage", usageByQuota);

        return ResponseEntity.ok(summary);
    }

    @PostMapping("/admin/process-renewals")
    @PreAuthorize("@authz.isPlatformSuperAdmin()")
    public ResponseEntity<Void> processRenewals() {
        billingService.processSubscriptionRenewals();
        return ResponseEntity.ok().build();
    }

    @PostMapping("/admin/process-dunning")
    @PreAuthorize("@authz.isPlatformSuperAdmin()")
    public ResponseEntity<Map<String, Integer>> processDunning() {
        int processed = billingService.processDunningCycle(java.time.Instant.now());
        return ResponseEntity.ok(Map.of("processed", processed));
    }

    @GetMapping("/admin/plans")
    @PreAuthorize("@authz.isPlatformSuperAdmin()")
    public ResponseEntity<List<Plan>> listAllPlansAdmin() {
        return ResponseEntity.ok(planRepository.findAll());
    }

    @PostMapping("/admin/plans")
    @PreAuthorize("@authz.isPlatformSuperAdmin()")
    public ResponseEntity<Plan> createPlanAdmin(@jakarta.validation.Valid @RequestBody PlanAdminRequest request) {
        String normalizedCode = request.code().trim().toUpperCase();
        if (planRepository.findByCode(normalizedCode).isPresent()) {
            throw new IllegalArgumentException("Plan code already exists: " + normalizedCode);
        }
        Plan plan = new Plan();
        plan.setCode(normalizedCode);
        plan.setName(request.name().trim());
        plan.setDescription(request.description());
        plan.setPlanType(request.planType() != null ? request.planType() : Plan.PlanType.SAAS);
        plan.setActive(request.active() != null ? request.active() : Boolean.TRUE);
        plan.setMonthlyPrice(request.monthlyPrice() != null ? request.monthlyPrice().max(java.math.BigDecimal.ZERO) : java.math.BigDecimal.ZERO);
        plan.setAnnualPrice(request.annualPrice() != null ? request.annualPrice().max(java.math.BigDecimal.ZERO) : java.math.BigDecimal.ZERO);
        plan.setCurrencyCode(request.currencyCode() != null && !request.currencyCode().isBlank()
                ? request.currencyCode().trim().toUpperCase() : "USD");
        plan.setMetadata(request.metadata());
        return ResponseEntity.status(org.springframework.http.HttpStatus.CREATED).body(planRepository.save(plan));
    }

    @PutMapping("/admin/plans/{planId}")
    @PreAuthorize("@authz.isPlatformSuperAdmin()")
    public ResponseEntity<Plan> updatePlanAdmin(
            @PathVariable UUID planId,
            @jakarta.validation.Valid @RequestBody PlanAdminRequest request) {
        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Plan not found: " + planId));
        plan.setName(request.name().trim());
        plan.setDescription(request.description());
        if (request.planType() != null) {
            plan.setPlanType(request.planType());
        }
        if (request.active() != null) {
            plan.setActive(request.active());
        }
        if (request.monthlyPrice() != null) {
            plan.setMonthlyPrice(request.monthlyPrice().max(java.math.BigDecimal.ZERO));
        }
        if (request.annualPrice() != null) {
            plan.setAnnualPrice(request.annualPrice().max(java.math.BigDecimal.ZERO));
        }
        if (request.currencyCode() != null && !request.currencyCode().isBlank()) {
            plan.setCurrencyCode(request.currencyCode().trim().toUpperCase());
        }
        if (request.metadata() != null) {
            plan.setMetadata(request.metadata());
        }
        return ResponseEntity.ok(planRepository.save(plan));
    }

    @PatchMapping("/admin/plans/{planId}/active")
    @PreAuthorize("@authz.isPlatformSuperAdmin()")
    public ResponseEntity<Plan> setPlanActiveAdmin(
            @PathVariable UUID planId,
            @RequestParam boolean active) {
        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Plan not found: " + planId));
        plan.setActive(active);
        return ResponseEntity.ok(planRepository.save(plan));
    }

    public record PlanAdminRequest(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 50)
            String code,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 255)
            String name,
            @jakarta.validation.constraints.Size(max = 1000)
            String description,
            Plan.PlanType planType,
            Boolean active,
            @jakarta.validation.constraints.DecimalMin("0.0")
            java.math.BigDecimal monthlyPrice,
            @jakarta.validation.constraints.DecimalMin("0.0")
            java.math.BigDecimal annualPrice,
            @jakarta.validation.constraints.Size(min = 3, max = 3)
            String currencyCode,
            Map<String, Object> metadata
    ) {}
}