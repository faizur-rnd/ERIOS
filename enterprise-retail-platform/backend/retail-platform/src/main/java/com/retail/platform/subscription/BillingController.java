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
    private final SubscriptionRepository subscriptionRepository;
    private final PlanRepository planRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;

    @GetMapping("/subscription")
    @PreAuthorize("hasAuthority('subscriptions:read')")
    public ResponseEntity<?> getCurrentSubscription() {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();
        var subscription = subscriptionRepository.findByTenantId(tenantId);
        return subscription.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/plans")
    @PreAuthorize("hasAuthority('subscriptions:read')")
    public ResponseEntity<List<Plan>> getAvailablePlans() {
        List<Plan> plans = planRepository.findByActiveTrue();
        return ResponseEntity.ok(plans);
    }

    @PostMapping("/subscription")
    @PreAuthorize("hasAuthority('subscriptions:write')")
    public ResponseEntity<Subscription> createSubscription(
            @RequestParam UUID planId,
            @RequestParam(defaultValue = "MONTHLY") Subscription.BillingCycle billingCycle,
            @RequestParam(defaultValue = "1") Integer quantity) {

        Subscription subscription = billingService.createSubscription(planId, billingCycle, quantity);
        return ResponseEntity.ok(subscription);
    }

    @PutMapping("/subscription/upgrade")
    @PreAuthorize("hasAuthority('subscriptions:write')")
    public ResponseEntity<Subscription> upgradeSubscription(
            @RequestParam UUID planId,
            @RequestParam(defaultValue = "MONTHLY") Subscription.BillingCycle billingCycle) {

        Subscription subscription = billingService.upgradeSubscription(planId, billingCycle);
        return ResponseEntity.ok(subscription);
    }

    @PostMapping("/subscription/cancel")
    @PreAuthorize("hasAuthority('subscriptions:write')")
    public ResponseEntity<Subscription> cancelSubscription(
            @RequestParam(defaultValue = "true") boolean cancelAtPeriodEnd) {

        Subscription subscription = billingService.cancelSubscription(cancelAtPeriodEnd);
        return ResponseEntity.ok(subscription);
    }

    @PostMapping("/subscription/pause")
    @PreAuthorize("hasAuthority('subscriptions:write')")
    public ResponseEntity<Subscription> pauseSubscription() {
        Subscription subscription = billingService.pauseSubscription();
        return ResponseEntity.ok(subscription);
    }

    @PostMapping("/subscription/resume")
    @PreAuthorize("hasAuthority('subscriptions:write')")
    public ResponseEntity<Subscription> resumeSubscription() {
        Subscription subscription = billingService.resumeSubscription();
        return ResponseEntity.ok(subscription);
    }

    @GetMapping("/invoices")
    @PreAuthorize("hasAuthority('invoices:read')")
    public ResponseEntity<Page<Invoice>> getInvoices(
            @PageableDefault(size = 20) Pageable pageable) {
        Page<Invoice> invoices = billingService.getInvoices(pageable);
        return ResponseEntity.ok(invoices);
    }

    @GetMapping("/invoices/{invoiceId}")
    @PreAuthorize("hasAuthority('invoices:read')")
    public ResponseEntity<Invoice> getInvoice(@PathVariable UUID invoiceId) {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();
        var invoice = invoiceRepository.findById(invoiceId);
        return invoice.filter(i -> i.getTenantId().equals(tenantId))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/invoices/{invoiceId}/pay")
    @PreAuthorize("hasAuthority('invoices:write')")
    public ResponseEntity<Payment> payInvoice(
            @PathVariable UUID invoiceId,
            @RequestParam String paymentMethod,
            @RequestParam String paymentProvider) {
        Payment payment = billingService.processPayment(invoiceId, paymentMethod, paymentProvider);
        return ResponseEntity.ok(payment);
    }

    @GetMapping("/payments")
    @PreAuthorize("hasAuthority('payments:read')")
    public ResponseEntity<Page<Payment>> getPayments(
            @PageableDefault(size = 20) Pageable pageable) {
        Page<Payment> payments = billingService.getPayments(pageable);
        return ResponseEntity.ok(payments);
    }

    @GetMapping("/usage")
    @PreAuthorize("hasAuthority('subscriptions:read')")
    public ResponseEntity<Map<String, Object>> getUsageSummary() {
        UUID tenantId = com.retail.platform.tenancy.TenantContext.getCurrentTenantIdAsUuid();
        // Get current subscription
        var subscription = subscriptionRepository.findByTenantId(tenantId);

        Map<String, Object> summary = Map.of(
                "subscription", subscription.orElse(null),
                "entitlements", Map.of(), // Would query entitlement service
                "quotas", Map.of(), // Would query quota service
                "usage", Map.of() // Would query usage service
        );

        return ResponseEntity.ok(summary);
    }

    @PostMapping("/admin/process-renewals")
    @PreAuthorize("hasAuthority('platform:admin')")
    public ResponseEntity<Void> processRenewals() {
        billingService.processSubscriptionRenewals();
        return ResponseEntity.ok().build();
    }
}