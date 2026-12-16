package com.retail.platform.subscription;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.platform.security.AuditService;
import com.retail.platform.tenancy.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingAndEntitlementsUnitTests {

    @Mock
    private BillingWebhookEventRepository webhookEventRepository;
    @Mock
    private SubscriptionRepository subscriptionRepository;
    @Mock
    private InvoiceRepository invoiceRepository;
    @Mock
    private PlanRepository planRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private PlanQuotaRepository planQuotaRepository;
    @Mock
    private PlanFeatureRepository planFeatureRepository;
    @Mock
    private EntitlementService entitlementService;
    @Mock
    private AuditService auditService;

    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void webhookRejectsMissingOrInvalidSignature() {
        BillingService billingService = new BillingService(
            subscriptionRepository, planRepository, invoiceRepository, paymentRepository,
            entitlementService, planQuotaRepository, planFeatureRepository, auditService);
        BillingWebhookService webhookService = new BillingWebhookService(
            webhookEventRepository, subscriptionRepository, invoiceRepository,
            billingService, auditService, new ObjectMapper());

        // Unconfigured secret fails closed
        assertThrows(SecurityException.class, () ->
            webhookService.processWebhook("stripe", "{\"id\":\"evt_1\",\"type\":\"invoice.paid\"}", null, null));

        // Invalid signature fails
        webhookService.setWebhookSecretForTesting("whsec_test_secret_123");
        assertThrows(SecurityException.class, () ->
            webhookService.processWebhook("stripe", "{\"id\":\"evt_1\",\"type\":\"invoice.paid\"}", "t=1700000000,v1=deadbeef", null));
    }

    @Test
    void webhookDeduplicatesRepeatedDeliveryAndProcessesInvoicePaid() {
        UUID tenantId = UUID.randomUUID();
        Plan plan = new Plan();
        plan.setId(UUID.randomUUID());
        plan.setCode("PROFESSIONAL");

        Subscription sub = Subscription.builder()
            .id(UUID.randomUUID())
            .tenantId(tenantId)
            .plan(plan)
            .status(Subscription.SubscriptionStatus.PAST_DUE)
            .billingCycle(Subscription.BillingCycle.MONTHLY)
            .currentPeriodStart(Instant.now().minus(10, ChronoUnit.DAYS))
            .currentPeriodEnd(Instant.now().plus(20, ChronoUnit.DAYS))
            .dunningRetryCount(2)
            .build();

        BillingService billingService = new BillingService(
            subscriptionRepository, planRepository, invoiceRepository, paymentRepository,
            entitlementService, planQuotaRepository, planFeatureRepository, auditService);
        BillingWebhookService webhookService = new BillingWebhookService(
            webhookEventRepository, subscriptionRepository, invoiceRepository,
            billingService, auditService, new ObjectMapper());
        webhookService.setWebhookSecretForTesting("whsec_test_secret_123");

        String payload = String.format(
            "{\"id\":\"evt_dup_1\",\"type\":\"invoice.paid\",\"data\":{\"object\":{\"tenantId\":\"%s\"}}}",
            tenantId
        );
        String ts = "1700000000";
        String sig = "t=" + ts + ",v1=" + BillingWebhookService.computeHmacSha256Hex("whsec_test_secret_123", ts + "." + payload);

        when(webhookEventRepository.existsByProviderAndProviderEventId("stripe", "evt_dup_1"))
            .thenReturn(false)
            .thenReturn(true);
        when(subscriptionRepository.findByTenantId(tenantId)).thenReturn(Optional.of(sub));
        when(planFeatureRepository.findByPlanId(plan.getId())).thenReturn(List.of());
        when(planQuotaRepository.findByPlanId(plan.getId())).thenReturn(List.of());

        var first = webhookService.processWebhook("stripe", payload, sig, null);
        assertFalse(first.duplicate());
        assertEquals("PROCESSED", first.status());
        assertEquals(Subscription.SubscriptionStatus.ACTIVE, sub.getStatus());
        assertEquals(0, sub.getDunningRetryCount());

        var second = webhookService.processWebhook("stripe", payload, sig, null);
        assertTrue(second.duplicate());
        assertEquals("IGNORED_DUPLICATE", second.status());
        verify(webhookEventRepository, times(1)).save(any(BillingWebhookEvent.class));
    }

    @Test
    void dunningSuspendsExpiredGraceSubscriptionAndRevokesEntitlements() {
        UUID tenantId = UUID.randomUUID();
        Plan plan = new Plan();
        plan.setId(UUID.randomUUID());
        plan.setCode("ENTERPRISE");

        PlanFeature feature = new PlanFeature();
        feature.setFeatureCode("executive_intelligence");
        feature.setIncluded(true);

        Subscription expiredSub = Subscription.builder()
            .id(UUID.randomUUID())
            .tenantId(tenantId)
            .plan(plan)
            .status(Subscription.SubscriptionStatus.PAST_DUE)
            .billingCycle(Subscription.BillingCycle.MONTHLY)
            .currentPeriodStart(Instant.now().minus(40, ChronoUnit.DAYS))
            .currentPeriodEnd(Instant.now().minus(10, ChronoUnit.DAYS))
            .gracePeriodEndsAt(Instant.now().minus(1, ChronoUnit.HOURS))
            .dunningRetryCount(2)
            .build();

        Invoice openInvoice = Invoice.builder()
            .id(UUID.randomUUID())
            .tenantId(tenantId)
            .status(Invoice.InvoiceStatus.OPEN)
            .build();

        when(subscriptionRepository.findByStatus(Subscription.SubscriptionStatus.PAST_DUE))
            .thenReturn(List.of(expiredSub));
        when(invoiceRepository.findByTenantIdAndStatusIn(eq(tenantId), anyList()))
            .thenReturn(List.of(openInvoice));
        when(planFeatureRepository.findByPlanId(plan.getId())).thenReturn(List.of(feature));
        when(planQuotaRepository.findByPlanId(plan.getId())).thenReturn(List.of());

        BillingService billingService = new BillingService(
            subscriptionRepository, planRepository, invoiceRepository, paymentRepository,
            entitlementService, planQuotaRepository, planFeatureRepository, auditService);

        int count = billingService.processDunningCycle(Instant.now());

        assertEquals(1, count);
        assertEquals(Subscription.SubscriptionStatus.SUSPENDED, expiredSub.getStatus());
        verify(entitlementService).revokeEntitlement("executive_intelligence");
    }

    @Test
    void requiresEntitlementAspectDeniesMissingEntitlementAndAllowsGranted() {
        RequiresEntitlementAspect aspect = new RequiresEntitlementAspect(entitlementService);
        when(entitlementService.hasActiveEntitlement("executive_intelligence"))
            .thenReturn(false)
            .thenReturn(true);

        assertThrows(EntitlementRequiredException.class,
            () -> aspect.verifyEntitlement("executive_intelligence"));
        assertDoesNotThrow(() -> aspect.verifyEntitlement("executive_intelligence"));
    }
}
