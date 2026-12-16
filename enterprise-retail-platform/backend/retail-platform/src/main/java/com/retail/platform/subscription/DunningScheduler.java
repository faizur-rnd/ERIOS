package com.retail.platform.subscription;

import com.retail.platform.tenancy.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Scheduled job enforcing dunning retries and grace-period entitlement revocation
 * on past-due tenant subscriptions.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DunningScheduler {

    private final BillingService billingService;

    @Scheduled(cron = "${app.billing.dunning.cron:0 0 */6 * * *}")
    public void runDunningCycle() {
        TenantContext.setBootstrapMode(true);
        try {
            int processed = billingService.processDunningCycle(Instant.now());
            if (processed > 0) {
                log.info("Dunning scheduler processed {} past-due subscriptions", processed);
            }
        } catch (Exception e) {
            log.error("Dunning scheduler failed", e);
        } finally {
            TenantContext.clear();
        }
    }
}
