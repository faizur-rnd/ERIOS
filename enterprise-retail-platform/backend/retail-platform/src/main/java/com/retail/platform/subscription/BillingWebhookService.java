package com.retail.platform.subscription;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.platform.security.AuditService;
import com.retail.platform.tenancy.TenantContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
public class BillingWebhookService {

    private final BillingWebhookEventRepository webhookEventRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final InvoiceRepository invoiceRepository;
    private final BillingService billingService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    @Value("${app.billing.webhook-secret:}")
    private String webhookSecret = "";

    @org.springframework.beans.factory.annotation.Autowired
    public BillingWebhookService(
            BillingWebhookEventRepository webhookEventRepository,
            SubscriptionRepository subscriptionRepository,
            InvoiceRepository invoiceRepository,
            BillingService billingService,
            AuditService auditService,
            ObjectMapper objectMapper) {
        this.webhookEventRepository = webhookEventRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.invoiceRepository = invoiceRepository;
        this.billingService = billingService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public void setWebhookSecretForTesting(String webhookSecret) {
        this.webhookSecret = webhookSecret != null ? webhookSecret : "";
    }

    @Transactional
    public WebhookProcessingResult processWebhook(
            String provider,
            String rawPayload,
            String stripeSignatureHeader,
            String genericSignatureHeader) {

        verifySignature(rawPayload, stripeSignatureHeader, genericSignatureHeader);

        JsonNode root;
        try {
            root = objectMapper.readTree(rawPayload);
        } catch (Exception e) {
            throw new IllegalArgumentException("Malformed webhook JSON payload");
        }

        String normalizedProvider = provider != null && !provider.isBlank() ? provider.toLowerCase() : "stripe";
        String eventId = textOrNull(root, "id");
        String eventType = textOrNull(root, "type");
        if (eventId == null || eventId.isBlank() || eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException("Webhook payload must include non-blank id and type");
        }

        UUID tenantId = resolveTenantId(root);
        String prevTenantId = TenantContext.getCurrentTenantId();
        boolean prevBootstrap = TenantContext.isBootstrapMode();

        try {
            // Check duplicate event idempotency under bootstrap mode so FORCE RLS on billing_webhook_events
            // does not hide previously processed events belonging to other tenants.
            TenantContext.setBootstrapMode(true);
            if (webhookEventRepository.existsByProviderAndProviderEventId(normalizedProvider, eventId)) {
                log.info("Duplicate billing webhook {} from provider {} ignored", eventId, normalizedProvider);
                return new WebhookProcessingResult(true, "IGNORED_DUPLICATE", eventId, eventType, null);
            }

            if (tenantId != null) {
                TenantContext.setBootstrapMode(false);
                TenantContext.setCurrentTenantId(tenantId.toString());
            }

            Subscription resolvedSub = resolveSubscription(root, tenantId);
            if (resolvedSub != null) {
                if (tenantId != null && !tenantId.equals(resolvedSub.getTenantId())) {
                    throw new SecurityException("Webhook payload tenant does not match subscription tenant");
                }
                if (tenantId == null) {
                    tenantId = resolvedSub.getTenantId();
                    TenantContext.setBootstrapMode(false);
                    TenantContext.setCurrentTenantId(tenantId.toString());
                }
            }

            BillingWebhookEvent.WebhookStatus status = dispatchEvent(eventType, root, resolvedSub, tenantId);

            BillingWebhookEvent record = BillingWebhookEvent.builder()
                    .provider(normalizedProvider)
                    .providerEventId(eventId)
                    .eventType(eventType)
                    .tenantId(tenantId)
                    .payload(rawPayload)
                    .status(status)
                    .processedAt(Instant.now())
                    .build();
            try {
                webhookEventRepository.save(record);
            } catch (org.springframework.dao.DataIntegrityViolationException dup) {
                log.info("Concurrent duplicate billing webhook {} from provider {} ignored", eventId, normalizedProvider);
                return new WebhookProcessingResult(true, "IGNORED_DUPLICATE", eventId, eventType, tenantId);
            }

            auditService.logSecurityEvent(
                    "BILLING_WEBHOOK_" + status.name(),
                    eventId,
                    status.name(),
                    "provider=" + normalizedProvider + ", type=" + eventType + ", tenantId=" + tenantId
            );

            return new WebhookProcessingResult(false, status.name(), eventId, eventType, tenantId);
        } finally {
            TenantContext.clear();
            if (prevTenantId != null) {
                TenantContext.setCurrentTenantId(prevTenantId);
            }
            if (prevBootstrap) {
                TenantContext.setBootstrapMode(true);
            }
        }
    }

    public void verifySignature(String rawPayload, String stripeSignatureHeader, String genericSignatureHeader) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            throw new SecurityException("Billing webhook secret is not configured");
        }
        if (rawPayload == null) {
            throw new SecurityException("Missing webhook payload");
        }

        if (stripeSignatureHeader != null && !stripeSignatureHeader.isBlank()) {
            String timestamp = null;
            java.util.List<String> signatures = new java.util.ArrayList<>();
            for (String part : stripeSignatureHeader.split(",")) {
                String[] kv = part.trim().split("=", 2);
                if (kv.length == 2) {
                    if ("t".equals(kv[0].trim())) {
                        timestamp = kv[1].trim();
                    } else if ("v1".equals(kv[0].trim())) {
                        signatures.add(kv[1].trim());
                    }
                }
            }
            if (timestamp == null || signatures.isEmpty()) {
                throw new SecurityException("Invalid Stripe-Signature header format");
            }
            long tsSeconds;
            try {
                tsSeconds = Long.parseLong(timestamp);
            } catch (NumberFormatException e) {
                throw new SecurityException("Invalid Stripe-Signature timestamp");
            }
            long ageSeconds = Math.abs(Instant.now().getEpochSecond() - tsSeconds);
            if (ageSeconds > 300) {
                throw new SecurityException("Webhook signature timestamp outside tolerance window");
            }
            String signedContent = timestamp + "." + rawPayload;
            String computed = computeHmacSha256Hex(webhookSecret, signedContent);
            boolean matched = signatures.stream().anyMatch(sig -> constantTimeEquals(computed, sig));
            if (!matched) {
                throw new SecurityException("Webhook signature mismatch");
            }
            return;
        }

        if (genericSignatureHeader != null && !genericSignatureHeader.isBlank()) {
            String cleaned = genericSignatureHeader.startsWith("sha256=")
                    ? genericSignatureHeader.substring(7).trim()
                    : genericSignatureHeader.trim();
            String computed = computeHmacSha256Hex(webhookSecret, rawPayload);
            if (!constantTimeEquals(computed, cleaned)) {
                throw new SecurityException("Webhook signature mismatch");
            }
            return;
        }

        throw new SecurityException("Missing webhook signature header");
    }

    private BillingWebhookEvent.WebhookStatus dispatchEvent(
            String eventType,
            JsonNode root,
            Subscription resolvedSub,
            UUID resolvedTenantId) {
        JsonNode dataObject = root.path("data").path("object");
        UUID invoiceId = resolveInvoiceId(dataObject);
        UUID expectedTenantId = resolvedSub != null ? resolvedSub.getTenantId() : resolvedTenantId;

        switch (eventType) {
            case "invoice.paid", "payment_intent.succeeded" -> {
                if (invoiceId != null && expectedTenantId != null) {
                    invoiceRepository.findById(invoiceId)
                            .filter(inv -> expectedTenantId.equals(inv.getTenantId()))
                            .ifPresent(inv -> {
                                inv.setStatus(Invoice.InvoiceStatus.PAID);
                                inv.setPaidAt(Instant.now());
                                invoiceRepository.save(inv);
                            });
                }
                if (resolvedSub != null) {
                    resolvedSub.setStatus(Subscription.SubscriptionStatus.ACTIVE);
                    resolvedSub.setDunningRetryCount(0);
                    resolvedSub.setGracePeriodEndsAt(null);
                    subscriptionRepository.save(resolvedSub);
                    billingService.provisionPlanEntitlementsAndQuotas(resolvedSub);
                }
                return BillingWebhookEvent.WebhookStatus.PROCESSED;
            }
            case "invoice.payment_failed" -> {
                if (invoiceId != null && expectedTenantId != null) {
                    invoiceRepository.findById(invoiceId)
                            .filter(inv -> expectedTenantId.equals(inv.getTenantId()))
                            .ifPresent(inv -> billingService.handleFailedPayment(inv.getId()));
                } else if (resolvedSub != null) {
                    billingService.markSubscriptionPastDue(resolvedSub, "Webhook invoice.payment_failed");
                }
                return BillingWebhookEvent.WebhookStatus.PROCESSED;
            }
            case "customer.subscription.deleted", "subscription.cancelled" -> {
                if (resolvedSub != null) {
                    resolvedSub.setStatus(Subscription.SubscriptionStatus.CANCELLED);
                    resolvedSub.setCancelledAt(Instant.now());
                    subscriptionRepository.save(resolvedSub);
                    billingService.revokePlanEntitlementsAndQuotas(resolvedSub);
                }
                return BillingWebhookEvent.WebhookStatus.PROCESSED;
            }
            default -> {
                return BillingWebhookEvent.WebhookStatus.IGNORED;
            }
        }
    }

    private UUID resolveInvoiceId(JsonNode dataObject) {
        UUID direct = parseUuid(textOrNull(dataObject, "invoiceId"));
        if (direct != null) {
            return direct;
        }
        UUID directSnake = parseUuid(textOrNull(dataObject, "invoice_id"));
        if (directSnake != null) {
            return directSnake;
        }
        JsonNode metadata = dataObject.path("metadata");
        UUID metaCamel = parseUuid(textOrNull(metadata, "invoiceId"));
        if (metaCamel != null) {
            return metaCamel;
        }
        return parseUuid(textOrNull(metadata, "invoice_id"));
    }

    private UUID resolveTenantId(JsonNode root) {
        JsonNode dataObject = root.path("data").path("object");
        UUID direct = parseUuid(textOrNull(dataObject, "tenantId"));
        if (direct != null) {
            return direct;
        }
        UUID directSnake = parseUuid(textOrNull(dataObject, "tenant_id"));
        if (directSnake != null) {
            return directSnake;
        }
        JsonNode metadata = dataObject.path("metadata");
        UUID metaCamel = parseUuid(textOrNull(metadata, "tenantId"));
        if (metaCamel != null) {
            return metaCamel;
        }
        return parseUuid(textOrNull(metadata, "tenant_id"));
    }

    private Subscription resolveSubscription(JsonNode root, UUID tenantId) {
        JsonNode dataObject = root.path("data").path("object");
        UUID localSubId = parseUuid(textOrNull(dataObject, "subscriptionId"));
        if (localSubId == null) {
            localSubId = parseUuid(textOrNull(dataObject, "subscription_id"));
        }
        if (localSubId == null) {
            localSubId = parseUuid(textOrNull(dataObject.path("metadata"), "subscription_id"));
        }
        if (localSubId != null) {
            Optional<Subscription> byId = subscriptionRepository.findById(localSubId);
            if (byId.isPresent()) {
                return byId.get();
            }
        }
        String externalSubId = textOrNull(dataObject, "subscription");
        if (externalSubId != null) {
            Optional<Subscription> byExt = subscriptionRepository.findByExternalSubscriptionId(externalSubId);
            if (byExt.isPresent()) {
                return byExt.get();
            }
        }
        if (tenantId != null) {
            return subscriptionRepository.findByTenantId(tenantId).orElse(null);
        }
        return null;
    }

    public static String computeHmacSha256Hex(String secret, String message) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(raw);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to compute webhook HMAC signature", e);
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(
                a.toLowerCase().getBytes(StandardCharsets.UTF_8),
                b.toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    private static String textOrNull(JsonNode node, String field) {
        if (node == null || node.isMissingNode() || !node.hasNonNull(field)) {
            return null;
        }
        String v = node.get(field).asText(null);
        return (v == null || v.isBlank()) ? null : v;
    }

    private static UUID parseUuid(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public record WebhookProcessingResult(
            boolean duplicate,
            String status,
            String eventId,
            String eventType,
            UUID tenantId
    ) {}
}
