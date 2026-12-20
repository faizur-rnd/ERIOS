package com.retail.platform.subscription;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.platform.security.AuditService;
import com.retail.platform.tenancy.TenantContext;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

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

    private BillingService newBillingService() {
        return new BillingService(
            subscriptionRepository, planRepository, invoiceRepository, paymentRepository,
            entitlementService, planQuotaRepository, planFeatureRepository, auditService);
    }

    private BillingWebhookService newWebhookService(BillingService billingService) {
        return new BillingWebhookService(
            webhookEventRepository, subscriptionRepository, invoiceRepository,
            billingService, auditService, new ObjectMapper());
    }

    @Test
    void webhookRejectsMissingOrInvalidSignature() {
        BillingService billingService = newBillingService();
        BillingWebhookService webhookService = newWebhookService(billingService);

        // Unconfigured secret fails closed
        assertThrows(SecurityException.class, () ->
            webhookService.processWebhook("stripe", "{\"id\":\"evt_1\",\"type\":\"invoice.paid\"}", null, null));

        // Invalid signature fails
        String ts = String.valueOf(Instant.now().getEpochSecond());
        webhookService.setWebhookSecretForTesting("whsec_test_secret_123");
        assertThrows(SecurityException.class, () ->
            webhookService.processWebhook("stripe", "{\"id\":\"evt_1\",\"type\":\"invoice.paid\"}", "t=" + ts + ",v1=deadbeef", null));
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

        BillingService billingService = newBillingService();
        BillingWebhookService webhookService = newWebhookService(billingService);
        webhookService.setWebhookSecretForTesting("whsec_test_secret_123");

        String payload = String.format(
            "{\"id\":\"evt_dup_1\",\"type\":\"invoice.paid\",\"data\":{\"object\":{\"tenantId\":\"%s\"}}}",
            tenantId
        );
        String ts = String.valueOf(Instant.now().getEpochSecond());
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
    void webhookAcceptsSnakeCaseMetadataAndRejectsTenantMismatch() {
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        UUID invoiceId = UUID.randomUUID();
        UUID subId = UUID.randomUUID();

        Plan plan = new Plan();
        plan.setId(UUID.randomUUID());
        plan.setCode("STARTER");

        Subscription subA = Subscription.builder()
            .id(subId)
            .tenantId(tenantA)
            .plan(plan)
            .status(Subscription.SubscriptionStatus.PAST_DUE)
            .billingCycle(Subscription.BillingCycle.MONTHLY)
            .currentPeriodStart(Instant.now().minus(5, ChronoUnit.DAYS))
            .currentPeriodEnd(Instant.now().plus(25, ChronoUnit.DAYS))
            .build();

        Invoice invA = Invoice.builder()
            .id(invoiceId)
            .tenantId(tenantA)
            .subscription(subA)
            .status(Invoice.InvoiceStatus.OPEN)
            .build();

        BillingService billingService = newBillingService();
        BillingWebhookService webhookService = newWebhookService(billingService);
        webhookService.setWebhookSecretForTesting("whsec_test_secret_123");

        String ts = String.valueOf(Instant.now().getEpochSecond());

        // Valid Stripe snake_case metadata payload settles invoice and reactivates subscription
        String validPayload = String.format(
            "{\"id\":\"evt_snake_1\",\"type\":\"payment_intent.succeeded\",\"data\":{\"object\":{\"id\":\"pi_123\",\"metadata\":{\"tenant_id\":\"%s\",\"invoice_id\":\"%s\",\"subscription_id\":\"%s\"}}}}",
            tenantA, invoiceId, subId
        );
        String validSig = "t=" + ts + ",v1=" + BillingWebhookService.computeHmacSha256Hex("whsec_test_secret_123", ts + "." + validPayload);

        when(webhookEventRepository.existsByProviderAndProviderEventId("stripe", "evt_snake_1")).thenReturn(false);
        when(subscriptionRepository.findById(subId)).thenReturn(Optional.of(subA));
        when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(invA));
        when(planFeatureRepository.findByPlanId(plan.getId())).thenReturn(List.of());
        when(planQuotaRepository.findByPlanId(plan.getId())).thenReturn(List.of());

        var res = webhookService.processWebhook("stripe", validPayload, validSig, null);
        assertEquals("PROCESSED", res.status());
        assertEquals(Invoice.InvoiceStatus.PAID, invA.getStatus());
        assertEquals(Subscription.SubscriptionStatus.ACTIVE, subA.getStatus());

        // Mismatched tenant_id vs subscription tenant is rejected
        String mismatchPayload = String.format(
            "{\"id\":\"evt_mismatch_1\",\"type\":\"payment_intent.succeeded\",\"data\":{\"object\":{\"metadata\":{\"tenant_id\":\"%s\",\"subscription_id\":\"%s\"}}}}",
            tenantB, subId
        );
        String mismatchSig = "t=" + ts + ",v1=" + BillingWebhookService.computeHmacSha256Hex("whsec_test_secret_123", ts + "." + mismatchPayload);
        when(webhookEventRepository.existsByProviderAndProviderEventId("stripe", "evt_mismatch_1")).thenReturn(false);

        assertThrows(SecurityException.class, () ->
            webhookService.processWebhook("stripe", mismatchPayload, mismatchSig, null));
    }

    @Test
    void createSubscriptionRejectsBlockedStatusesInvalidQuantityAndInactivePlan() {
        UUID tenantId = UUID.randomUUID();
        UUID planId = UUID.randomUUID();
        TenantContext.setCurrentTenantId(tenantId.toString());

        BillingService billingService = newBillingService();

        // Blocks when existing subscription is ACTIVE/TRIALING/PAST_DUE/SUSPENDED/PAUSED
        when(subscriptionRepository.existsByTenantIdAndStatusIn(eq(tenantId), argThat(statuses ->
            statuses.contains(Subscription.SubscriptionStatus.SUSPENDED)
                && statuses.contains(Subscription.SubscriptionStatus.PAST_DUE)
                && statuses.contains(Subscription.SubscriptionStatus.PAUSED))))
            .thenReturn(true);
        assertThrows(IllegalStateException.class, () ->
            billingService.createSubscription(planId, Subscription.BillingCycle.MONTHLY, 1));

        // Rejects quantity < 1
        when(subscriptionRepository.existsByTenantIdAndStatusIn(eq(tenantId), anyList())).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () ->
            billingService.createSubscription(planId, Subscription.BillingCycle.MONTHLY, 0));

        // Rejects inactive plan
        Plan inactivePlan = new Plan();
        inactivePlan.setId(planId);
        inactivePlan.setCode("LEGACY");
        inactivePlan.setActive(false);
        when(planRepository.findById(planId)).thenReturn(Optional.of(inactivePlan));
        assertThrows(IllegalStateException.class, () ->
            billingService.createSubscription(planId, Subscription.BillingCycle.MONTHLY, 1));
    }

    @Test
    void upgradeSubscriptionScalesProrationClearsOverrideAndHandlesDowngradeCredit() {
        UUID tenantId = UUID.randomUUID();
        TenantContext.setCurrentTenantId(tenantId.toString());

        Plan starter = new Plan();
        starter.setId(UUID.randomUUID());
        starter.setCode("STARTER");
        starter.setActive(true);
        starter.setMonthlyPrice(new BigDecimal("100.00"));
        starter.setAnnualPrice(new BigDecimal("1000.00"));
        starter.setCurrencyCode("USD");

        Plan enterprise = new Plan();
        enterprise.setId(UUID.randomUUID());
        enterprise.setCode("ENTERPRISE");
        enterprise.setActive(true);
        enterprise.setMonthlyPrice(new BigDecimal("300.00"));
        enterprise.setAnnualPrice(new BigDecimal("3000.00"));
        enterprise.setCurrencyCode("USD");

        Subscription current = Subscription.builder()
            .id(UUID.randomUUID())
            .tenantId(tenantId)
            .plan(starter)
            .status(Subscription.SubscriptionStatus.ACTIVE)
            .billingCycle(Subscription.BillingCycle.MONTHLY)
            .currentPeriodStart(Instant.now().minus(15, ChronoUnit.DAYS))
            .currentPeriodEnd(Instant.now().plus(15, ChronoUnit.DAYS))
            .quantity(2)
            .priceOverride(new BigDecimal("80.00"))
            .currencyCode("USD")
            .build();

        when(subscriptionRepository.findByTenantId(tenantId)).thenReturn(Optional.of(current));
        when(planRepository.findById(enterprise.getId())).thenReturn(Optional.of(enterprise));
        when(planRepository.findById(starter.getId())).thenReturn(Optional.of(starter));
        when(planFeatureRepository.findByPlanId(any())).thenReturn(List.of());
        when(planQuotaRepository.findByPlanId(any())).thenReturn(List.of());
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> inv.getArgument(0));

        BillingService billingService = newBillingService();

        // Upgrade clears priceOverride and creates positive net invoice
        billingService.upgradeSubscription(enterprise.getId(), Subscription.BillingCycle.MONTHLY);
        assertNull(current.getPriceOverride());
        assertEquals("ENTERPRISE", current.getPlan().getCode());

        ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(invoiceRepository, times(1)).save(invoiceCaptor.capture());
        Invoice upgradeInvoice = invoiceCaptor.getValue();
        assertTrue(upgradeInvoice.getSubtotal().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(upgradeInvoice.getMetadata().contains("plan_upgrade_net"));

        // Downgrade immediately afterward creates credit invoice (negative subtotal, zero tax)
        billingService.upgradeSubscription(starter.getId(), Subscription.BillingCycle.MONTHLY);
        verify(invoiceRepository, times(2)).save(invoiceCaptor.capture());
        Invoice downgradeInvoice = invoiceCaptor.getAllValues().get(1);
        assertTrue(downgradeInvoice.getSubtotal().compareTo(BigDecimal.ZERO) < 0);
        assertEquals(0, downgradeInvoice.getTaxAmount().compareTo(BigDecimal.ZERO));
        assertTrue(downgradeInvoice.getMetadata().contains("plan_downgrade_credit"));
    }

    @Test
    void processPaymentIntegratesWithStripeHttpAndHandlesAsyncAndDecline() throws Exception {
        UUID tenantId = UUID.randomUUID();
        TenantContext.setCurrentTenantId(tenantId.toString());

        AtomicReference<Integer> responseStatus = new AtomicReference<>(200);
        AtomicReference<String> responseBody = new AtomicReference<>("{\"id\":\"pi_test_ok\",\"status\":\"succeeded\"}");
        AtomicReference<String> lastAuthHeader = new AtomicReference<>();
        AtomicReference<String> lastBody = new AtomicReference<>();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/payment_intents", exchange -> {
            lastAuthHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));
            lastBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] out = responseBody.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus.get(), out.length);
            exchange.getResponseBody().write(out);
            exchange.close();
        });
        server.start();

        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            BillingService billingService = newBillingService();
            billingService.setStripeApiBaseUrlForTesting(baseUrl);

            UUID invId = UUID.randomUUID();
            Invoice invoice = Invoice.builder()
                .id(invId)
                .tenantId(tenantId)
                .invoiceNumber("INV-TEST-1")
                .status(Invoice.InvoiceStatus.OPEN)
                .totalAmount(new BigDecimal("108.00"))
                .currencyCode("USD")
                .build();

            when(invoiceRepository.findById(invId)).thenReturn(Optional.of(invoice));
            when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
                Payment p = inv.getArgument(0);
                if (p.getId() == null) {
                    p.setId(UUID.randomUUID());
                }
                return p;
            });
            when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> inv.getArgument(0));

            // 1. Missing Stripe key fails closed
            billingService.setStripeSecretKeyForTesting("");
            assertThrows(RuntimeException.class, () -> billingService.processPayment(invId, "pm_card_visa", "stripe"));
            assertEquals(Invoice.InvoiceStatus.OPEN, invoice.getStatus());

            // 2. Async 3DS status stays PROCESSING and leaves invoice OPEN
            billingService.setStripeSecretKeyForTesting("sk_test_fake_key");
            responseStatus.set(200);
            responseBody.set("{\"id\":\"pi_test_3ds\",\"status\":\"requires_action\"}");
            Payment asyncPayment = billingService.processPayment(invId, "pm_card_3ds", "stripe");
            assertEquals(Payment.PaymentStatus.PROCESSING, asyncPayment.getStatus());
            assertEquals("pi_test_3ds", asyncPayment.getProviderPaymentId());
            assertEquals(Invoice.InvoiceStatus.OPEN, invoice.getStatus());
            assertEquals("Bearer sk_test_fake_key", lastAuthHeader.get());
            assertTrue(lastBody.get().contains("amount=10800"));

            // 3. Stripe 402 decline marks payment FAILED and leaves invoice OPEN
            responseStatus.set(402);
            responseBody.set("{\"error\":{\"code\":\"card_declined\",\"message\":\"Card was declined\"}}");
            assertThrows(RuntimeException.class, () -> billingService.processPayment(invId, "pm_card_declined", "stripe"));
            assertEquals(Invoice.InvoiceStatus.OPEN, invoice.getStatus());

            // 4. Stripe succeeded marks payment SUCCEEDED and invoice PAID
            responseStatus.set(200);
            responseBody.set("{\"id\":\"pi_test_ok\",\"status\":\"succeeded\"}");
            Payment okPayment = billingService.processPayment(invId, "pm_card_visa", "stripe");
            assertEquals(Payment.PaymentStatus.SUCCEEDED, okPayment.getStatus());
            assertEquals("pi_test_ok", okPayment.getProviderPaymentId());
            assertEquals(Invoice.InvoiceStatus.PAID, invoice.getStatus());

            // 5. Zero-amount credit settles without calling Stripe
            UUID creditInvId = UUID.randomUUID();
            Invoice creditInvoice = Invoice.builder()
                .id(creditInvId)
                .tenantId(tenantId)
                .invoiceNumber("INV-CREDIT-1")
                .status(Invoice.InvoiceStatus.OPEN)
                .totalAmount(new BigDecimal("-25.00"))
                .currencyCode("USD")
                .build();
            when(invoiceRepository.findById(creditInvId)).thenReturn(Optional.of(creditInvoice));
            billingService.setStripeSecretKeyForTesting("");
            Payment creditPayment = billingService.processPayment(creditInvId, "credit", "internal");
            assertEquals(Payment.PaymentStatus.SUCCEEDED, creditPayment.getStatus());
            assertEquals(Invoice.InvoiceStatus.PAID, creditInvoice.getStatus());
        } finally {
            server.stop(0);
        }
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

        BillingService billingService = newBillingService();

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
