package com.retail.platform.featureflags;

import com.retail.platform.security.AuditService;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class FeatureFlagService {

    private final FeatureFlagRepository featureFlagRepository;
    private final TenantFeatureFlagRepository tenantFeatureFlagRepository;
    private final TenantRepository tenantRepository;
    private final AuthorizationService authorizationService;
    private final AuditService auditService;

    /**
     * Evaluate a feature flag for the active tenant context.
     * Fails closed (false) if tenant context is absent or the flag does not exist.
     */
    @Transactional(readOnly = true)
    public boolean isEnabled(String flagKey) {
        if (flagKey == null || flagKey.isBlank()) {
            return false;
        }
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            return false;
        }
        return isEnabledForTenant(flagKey.trim(), tenantId);
    }

    /**
     * Server-side enforcement gate for protected backend modules/endpoints.
     */
    @Transactional(readOnly = true)
    public void requireEnabled(String flagKey) {
        if (!isEnabled(flagKey)) {
            throw new FeatureFlagDisabledException(flagKey);
        }
    }

    @Transactional(readOnly = true)
    public boolean isEnabledForTenant(String flagKey, UUID tenantId) {
        if (flagKey == null || flagKey.isBlank() || tenantId == null) {
            return false;
        }
        FeatureFlag flag = featureFlagRepository.findByFlagKey(flagKey).orElse(null);
        if (flag == null) {
            return false;
        }
        TenantFeatureFlag override = tenantFeatureFlagRepository
            .findByTenantIdAndFlagId(tenantId, flag.getId())
            .orElse(null);
        return evaluateFlag(flag, override, tenantId);
    }

    @Transactional(readOnly = true)
    public Map<String, Boolean> evaluateAllForCurrentTenant() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            return Map.of();
        }
        List<FeatureFlag> flags = featureFlagRepository.findAllByOrderByCategoryAscFlagKeyAsc();
        Map<UUID, TenantFeatureFlag> overridesByFlagId = new LinkedHashMap<>();
        for (TenantFeatureFlag override : tenantFeatureFlagRepository.findAllByTenantIdWithFlag(tenantId)) {
            overridesByFlagId.put(override.getFlag().getId(), override);
        }
        Map<String, Boolean> evaluated = new LinkedHashMap<>();
        for (FeatureFlag flag : flags) {
            evaluated.put(flag.getFlagKey(), evaluateFlag(flag, overridesByFlagId.get(flag.getId()), tenantId));
        }
        return evaluated;
    }

    @Transactional(readOnly = true)
    public List<FeatureFlagView> listFlagsForTenant(UUID requestedTenantId) {
        UUID targetTenantId = resolveTargetTenantId(requestedTenantId);
        List<FeatureFlag> flags = featureFlagRepository.findAllByOrderByCategoryAscFlagKeyAsc();
        Map<UUID, TenantFeatureFlag> overridesByFlagId = new LinkedHashMap<>();
        for (TenantFeatureFlag override : tenantFeatureFlagRepository.findAllByTenantIdWithFlag(targetTenantId)) {
            overridesByFlagId.put(override.getFlag().getId(), override);
        }
        return flags.stream().map(flag -> {
            TenantFeatureFlag override = overridesByFlagId.get(flag.getId());
            boolean effective = evaluateFlag(flag, override, targetTenantId);
            return new FeatureFlagView(
                flag.getId(),
                flag.getFlagKey(),
                flag.getName(),
                flag.getDescription(),
                flag.getCategory(),
                Boolean.TRUE.equals(flag.getDefaultEnabled()),
                flag.getRolloutPercentage(),
                flag.getEnvironmentScope(),
                override != null,
                override != null ? override.getEnabled() : null,
                override != null ? override.getRolloutPercentage() : null,
                override != null ? override.getReason() : null,
                effective,
                override != null ? override.getUpdatedAt() : flag.getUpdatedAt()
            );
        }).toList();
    }

    @Transactional
    public FeatureFlag createGlobalFlag(
        String flagKey,
        String name,
        String description,
        String category,
        Boolean defaultEnabled,
        Integer rolloutPercentage,
        String environmentScope
    ) {
        if (!authorizationService.hasRoleInScope("PLATFORM_SUPER_ADMIN", AuthorizationService.ScopeType.PLATFORM, null)) {
            throw new AccessDeniedException("Only platform super admins can define global feature flags");
        }
        String normalizedKey = flagKey.trim().toLowerCase();
        if (featureFlagRepository.existsByFlagKey(normalizedKey)) {
            throw new IllegalStateException("Feature flag already exists: " + normalizedKey);
        }

        FeatureFlag flag = new FeatureFlag();
        flag.setFlagKey(normalizedKey);
        flag.setName(name.trim());
        flag.setDescription(description);
        flag.setCategory(category != null && !category.isBlank() ? category.trim().toUpperCase() : "PLATFORM");
        flag.setDefaultEnabled(Boolean.TRUE.equals(defaultEnabled));
        flag.setRolloutPercentage(rolloutPercentage != null ? clampPercentage(rolloutPercentage) : 0);
        flag.setEnvironmentScope(environmentScope != null && !environmentScope.isBlank() ? environmentScope.trim().toUpperCase() : "ALL");

        FeatureFlag saved = featureFlagRepository.save(flag);
        auditService.logSecurityEvent(
            "FEATURE_FLAG_CREATED",
            saved.getFlagKey(),
            "SUCCESS",
            "Global feature flag created (defaultEnabled=" + saved.getDefaultEnabled() + ")"
        );
        return saved;
    }

    @Transactional
    public FeatureFlagView setTenantOverride(
        UUID requestedTenantId,
        String flagKey,
        boolean enabled,
        Integer rolloutPercentage,
        String reason
    ) {
        UUID targetTenantId = resolveTargetTenantId(requestedTenantId);
        FeatureFlag flag = featureFlagRepository.findByFlagKey(flagKey.trim())
            .orElseThrow(() -> new EntityNotFoundException("Feature flag not found: " + flagKey));
        Tenant tenant = tenantRepository.findById(targetTenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + targetTenantId));

        TenantFeatureFlag override = tenantFeatureFlagRepository
            .findByTenantIdAndFlagId(targetTenantId, flag.getId())
            .orElseGet(TenantFeatureFlag::new);

        override.setTenant(tenant);
        override.setFlag(flag);
        override.setEnabled(enabled);
        override.setRolloutPercentage(rolloutPercentage != null ? clampPercentage(rolloutPercentage) : (enabled ? 100 : 0));
        override.setUpdatedBy(TenantContext.getCurrentUserIdAsUuid());
        override.setReason(reason);

        TenantFeatureFlag saved = tenantFeatureFlagRepository.save(override);
        auditService.logSecurityEvent(
            "FEATURE_FLAG_UPDATED",
            flag.getFlagKey(),
            "SUCCESS",
            "Tenant override updated for tenant " + targetTenantId + ": enabled=" + enabled
        );

        boolean effective = evaluateFlag(flag, saved, targetTenantId);
        return new FeatureFlagView(
            flag.getId(),
            flag.getFlagKey(),
            flag.getName(),
            flag.getDescription(),
            flag.getCategory(),
            Boolean.TRUE.equals(flag.getDefaultEnabled()),
            flag.getRolloutPercentage(),
            flag.getEnvironmentScope(),
            true,
            saved.getEnabled(),
            saved.getRolloutPercentage(),
            saved.getReason(),
            effective,
            saved.getUpdatedAt()
        );
    }

    @Transactional
    public void clearTenantOverride(UUID requestedTenantId, String flagKey) {
        UUID targetTenantId = resolveTargetTenantId(requestedTenantId);
        FeatureFlag flag = featureFlagRepository.findByFlagKey(flagKey.trim())
            .orElseThrow(() -> new EntityNotFoundException("Feature flag not found: " + flagKey));

        tenantFeatureFlagRepository.deleteByTenantIdAndFlagId(targetTenantId, flag.getId());
        auditService.logSecurityEvent(
            "FEATURE_FLAG_RESET",
            flag.getFlagKey(),
            "SUCCESS",
            "Cleared tenant feature flag override for tenant " + targetTenantId
        );
    }

    private UUID resolveTargetTenantId(UUID requestedTenantId) {
        UUID contextTenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (contextTenantId == null) {
            throw new AccessDeniedException("No tenant context");
        }
        if (requestedTenantId == null || Objects.equals(requestedTenantId, contextTenantId)) {
            return contextTenantId;
        }
        if (!authorizationService.hasRoleInScope("PLATFORM_SUPER_ADMIN", AuthorizationService.ScopeType.PLATFORM, null)) {
            throw new AccessDeniedException("Cross-tenant feature flag management requires PLATFORM_SUPER_ADMIN");
        }
        return requestedTenantId;
    }

    private boolean evaluateFlag(FeatureFlag flag, TenantFeatureFlag override, UUID tenantId) {
        if (override != null) {
            if (!Boolean.TRUE.equals(override.getEnabled())) {
                return false;
            }
            int pct = override.getRolloutPercentage() != null ? override.getRolloutPercentage() : 100;
            return isWithinRolloutBucket(tenantId, flag.getFlagKey(), pct);
        }

        if (!Boolean.TRUE.equals(flag.getDefaultEnabled())) {
            return false;
        }
        int globalPct = flag.getRolloutPercentage() != null ? flag.getRolloutPercentage() : 100;
        return isWithinRolloutBucket(tenantId, flag.getFlagKey(), globalPct);
    }

    static boolean isWithinRolloutBucket(UUID tenantId, String flagKey, int percentage) {
        if (percentage <= 0) {
            return false;
        }
        if (percentage >= 100) {
            return true;
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((tenantId.toString() + ":" + flagKey).getBytes(StandardCharsets.UTF_8));
            int bucket = (((digest[0] & 0xFF) << 8) | (digest[1] & 0xFF)) % 100;
            return bucket < percentage;
        } catch (NoSuchAlgorithmException e) {
            return false;
        }
    }

    private static int clampPercentage(int value) {
        return Math.max(0, Math.min(100, value));
    }

    public record FeatureFlagView(
        UUID id,
        String flagKey,
        String name,
        String description,
        String category,
        boolean defaultEnabled,
        Integer defaultRolloutPercentage,
        String environmentScope,
        boolean hasTenantOverride,
        Boolean tenantEnabled,
        Integer tenantRolloutPercentage,
        String reason,
        boolean effectiveEnabled,
        Instant updatedAt
    ) {}
}
