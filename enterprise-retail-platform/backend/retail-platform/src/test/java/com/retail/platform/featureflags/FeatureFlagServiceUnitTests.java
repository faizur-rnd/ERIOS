package com.retail.platform.featureflags;

import com.retail.platform.security.AuditService;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeatureFlagServiceUnitTests {

    @Mock
    private FeatureFlagRepository featureFlagRepository;

    @Mock
    private TenantFeatureFlagRepository tenantFeatureFlagRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private AuthorizationService authorizationService;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private FeatureFlagService featureFlagService;

    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void unknownFlagOrMissingTenantFailsClosed() {
        assertFalse(featureFlagService.isEnabled("ai.langgraph.workflows"));

        UUID tenantId = UUID.randomUUID();
        TenantContext.setCurrentTenantId(tenantId.toString());
        when(featureFlagRepository.findByFlagKey("nonexistent.flag")).thenReturn(Optional.empty());

        assertFalse(featureFlagService.isEnabled("nonexistent.flag"));
        assertThrows(FeatureFlagDisabledException.class,
            () -> featureFlagService.requireEnabled("nonexistent.flag"));
    }

    @Test
    void tenantOverrideTakesPrecedenceOverGlobalDefault() {
        UUID tenantId = UUID.randomUUID();
        UUID flagId = UUID.randomUUID();
        TenantContext.setCurrentTenantId(tenantId.toString());

        FeatureFlag flag = new FeatureFlag();
        flag.setId(flagId);
        flag.setFlagKey("ai.hybrid.retrieval");
        flag.setDefaultEnabled(false);
        flag.setRolloutPercentage(0);

        TenantFeatureFlag override = new TenantFeatureFlag();
        override.setFlag(flag);
        override.setEnabled(true);
        override.setRolloutPercentage(100);

        when(featureFlagRepository.findByFlagKey("ai.hybrid.retrieval")).thenReturn(Optional.of(flag));
        when(tenantFeatureFlagRepository.findByTenantIdAndFlagId(tenantId, flagId))
            .thenReturn(Optional.of(override));

        assertTrue(featureFlagService.isEnabled("ai.hybrid.retrieval"));
    }

    @Test
    void crossTenantOverrideRejectedForNonSuperAdmin() {
        UUID currentTenant = UUID.randomUUID();
        UUID otherTenant = UUID.randomUUID();
        TenantContext.setCurrentTenantId(currentTenant.toString());
        when(authorizationService.hasRoleInScope("PLATFORM_SUPER_ADMIN", AuthorizationService.ScopeType.PLATFORM, null))
            .thenReturn(false);

        assertThrows(AccessDeniedException.class, () ->
            featureFlagService.setTenantOverride(otherTenant, "ai.hybrid.retrieval", true, 100, "test"));
    }

    @Test
    void superAdminCanCreateGlobalFlagAndAudit() {
        TenantContext.setCurrentTenantId(UUID.randomUUID().toString());
        when(authorizationService.hasRoleInScope("PLATFORM_SUPER_ADMIN", AuthorizationService.ScopeType.PLATFORM, null))
            .thenReturn(true);
        when(featureFlagRepository.existsByFlagKey("checkout.v2")).thenReturn(false);
        when(featureFlagRepository.save(any(FeatureFlag.class))).thenAnswer(inv -> inv.getArgument(0));

        FeatureFlag saved = featureFlagService.createGlobalFlag(
            "checkout.v2", "Checkout v2", "New flow", "COMMERCE", false, 0, "ALL"
        );

        assertEquals("checkout.v2", saved.getFlagKey());
        assertFalse(saved.getDefaultEnabled());
        verify(auditService).logSecurityEvent(eq("FEATURE_FLAG_CREATED"), eq("checkout.v2"), eq("SUCCESS"), anyString());
    }
}
