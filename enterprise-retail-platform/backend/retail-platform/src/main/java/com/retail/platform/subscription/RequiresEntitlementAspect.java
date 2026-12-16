package com.retail.platform.subscription;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Server-side AOP enforcement of {@link RequiresEntitlement} against persisted tenant entitlements.
 */
@Aspect
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 10)
@RequiredArgsConstructor
@Slf4j
public class RequiresEntitlementAspect {

    private final EntitlementService entitlementService;

    @Before("@annotation(requiresEntitlement)")
    public void enforceMethodEntitlement(RequiresEntitlement requiresEntitlement) {
        verifyEntitlement(requiresEntitlement.value());
    }

    @Before("@within(requiresEntitlement) && !@annotation(com.retail.platform.subscription.RequiresEntitlement)")
    public void enforceTypeEntitlement(RequiresEntitlement requiresEntitlement) {
        verifyEntitlement(requiresEntitlement.value());
    }

    void verifyEntitlement(String featureCode) {
        if (!entitlementService.hasActiveEntitlement(featureCode)) {
            log.warn("Entitlement check denied request for feature '{}'", featureCode);
            throw new EntitlementRequiredException(
                featureCode,
                "Active subscription entitlement required for feature: " + featureCode
            );
        }
    }
}
