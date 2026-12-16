package com.retail.platform.subscription;

import com.retail.platform.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/billing/webhooks")
@RequiredArgsConstructor
@Tag(name = "Billing Webhooks", description = "Signed billing provider webhook receiver with idempotent deduplication")
public class BillingWebhookController {

    private final BillingWebhookService webhookService;

    @PostMapping("/stripe")
    @Operation(summary = "Receive Stripe billing webhook")
    public ResponseEntity<ApiResponse<BillingWebhookService.WebhookProcessingResult>> handleStripeWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "Stripe-Signature", required = false) String stripeSignature,
            @RequestHeader(value = "X-Billing-Signature", required = false) String genericSignature) {
        return ResponseEntity.ok(ApiResponse.success(
                webhookService.processWebhook("stripe", rawPayload, stripeSignature, genericSignature)));
    }

    @PostMapping("/{provider}")
    @Operation(summary = "Receive provider billing webhook")
    public ResponseEntity<ApiResponse<BillingWebhookService.WebhookProcessingResult>> handleProviderWebhook(
            @PathVariable String provider,
            @RequestBody String rawPayload,
            @RequestHeader(value = "Stripe-Signature", required = false) String stripeSignature,
            @RequestHeader(value = "X-Billing-Signature", required = false) String genericSignature) {
        return ResponseEntity.ok(ApiResponse.success(
                webhookService.processWebhook(provider, rawPayload, stripeSignature, genericSignature)));
    }
}
