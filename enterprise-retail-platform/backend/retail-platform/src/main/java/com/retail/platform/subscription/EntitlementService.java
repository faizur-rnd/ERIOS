package com.retail.platform.subscription;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Entitlement and Quota Engine. Manages feature entitlements, usage quotas,
 * and limit enforcement per tenant subscription plan.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EntitlementService {

    private final EntitlementRepository entitlementRepository;
    private final QuotaRepository quotaRepository;
    private final UsageRepository usageRepository;
    private final TenantRepository tenantRepository;
    private final PlanRepository planRepository;
    private final PlanFeatureRepository planFeatureRepository;
    private final PlanQuotaRepository planQuotaRepository;

    // ============================================================================
    // Entitlement Management
    // ============================================================================

    @Transactional(readOnly = true)
    public List<EntitlementDto> listEntitlements() {
        UUID tenantId = requireTenantId();
        return entitlementRepository.findByTenantId(tenantId).stream()
            .map(this::toDto)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Optional<EntitlementDto> getEntitlement(String featureCode) {
        UUID tenantId = requireTenantId();
        return entitlementRepository.findByTenantIdAndFeatureCode(tenantId, featureCode)
            .map(this::toDto);
    }

    @Transactional(readOnly = true)
    public boolean hasActiveEntitlement(String featureCode) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null || featureCode == null || featureCode.isBlank()) {
            return false;
        }
        Instant now = Instant.now();
        return entitlementRepository.findActiveByTenantId(tenantId).stream()
            .filter(e -> Boolean.TRUE.equals(e.getGranted()))
            .filter(e -> e.getExpiresAt() == null || e.getExpiresAt().isAfter(now))
            .anyMatch(e -> featureCode.equalsIgnoreCase(e.getFeatureCode())
                || (e.getFeatureCode() != null && e.getFeatureCode().toLowerCase().endsWith("_" + featureCode.toLowerCase())));
    }

    @Transactional
    public EntitlementDto grantEntitlement(EntitlementRequest request) {
        UUID tenantId = requireTenantId();

        // Check if already exists
        Optional<Entitlement> existing = entitlementRepository.findByTenantIdAndFeatureCode(tenantId, request.getFeatureCode());
        if (existing.isPresent()) {
            Entitlement e = existing.get();
            e.setGranted(request.getGranted());
            e.setExpiresAt(request.getExpiresAt());
            e.setMetadata(request.getMetadata());
            return toDto(entitlementRepository.save(e));
        }

        Tenant tenant = requireTenant(tenantId);
        Entitlement entitlement = new Entitlement();
        entitlement.setTenant(tenant);
        entitlement.setFeatureCode(request.getFeatureCode());
        entitlement.setFeatureName(request.getFeatureName());
        entitlement.setGranted(request.getGranted());
        entitlement.setExpiresAt(request.getExpiresAt());
        entitlement.setMetadata(request.getMetadata());

        return toDto(entitlementRepository.save(entitlement));
    }

    @Transactional
    public void revokeEntitlement(String featureCode) {
        UUID tenantId = requireTenantId();
        entitlementRepository.findByTenantIdAndFeatureCode(tenantId, featureCode)
            .ifPresent(entitlementRepository::delete);
    }

    // ============================================================================
    // Quota Management
    // ============================================================================

    @Transactional(readOnly = true)
    public List<QuotaDto> listQuotas() {
        UUID tenantId = requireTenantId();
        return quotaRepository.findByTenantId(tenantId).stream()
            .map(this::toQuotaDto)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Optional<QuotaDto> getQuota(String quotaCode) {
        UUID tenantId = requireTenantId();
        return quotaRepository.findByTenantIdAndQuotaCode(tenantId, quotaCode)
            .map(this::toQuotaDto);
    }

    @Transactional
    public QuotaDto setQuota(QuotaRequest request) {
        UUID tenantId = requireTenantId();

        Optional<Quota> existing = quotaRepository.findByTenantIdAndQuotaCode(tenantId, request.getQuotaCode());
        Quota quota;

        if (existing.isPresent()) {
            quota = existing.get();
        } else {
            Tenant tenant = requireTenant(tenantId);
            quota = new Quota();
            quota.setTenant(tenant);
            quota.setQuotaCode(request.getQuotaCode());
            quota.setQuotaName(request.getQuotaName());
        }

        quota.setLimitValue(request.getLimitValue());
        quota.setPeriodType(Quota.PeriodType.valueOf(request.getPeriodType().name()));
        quota.setPeriodValue(request.getPeriodValue());
        quota.setResetDayOfMonth(request.getResetDayOfMonth());
        quota.setMetadata(request.getMetadata());
        quota.setEnforcementAction(Quota.EnforcementAction.valueOf(request.getEnforcementAction().name()));

        return toQuotaDto(quotaRepository.save(quota));
    }

    @Transactional
    public void deleteQuota(String quotaCode) {
        UUID tenantId = requireTenantId();
        quotaRepository.findByTenantIdAndQuotaCode(tenantId, quotaCode)
            .ifPresent(quotaRepository::delete);
    }

    // ============================================================================
    // Usage Tracking & Enforcement
    // ============================================================================

    @Transactional
    public UsageCheckResult checkAndConsume(String quotaCode, long quantity) {
        UUID tenantId = requireTenantId();

        Quota quota = quotaRepository.findByTenantIdAndQuotaCode(tenantId, quotaCode)
            .orElseThrow(() -> new IllegalArgumentException("Quota not found: " + quotaCode));

        // Get current period usage
        Instant periodStart = calculatePeriodStart(quota);
        Instant periodEnd = calculatePeriodEnd(quota, periodStart);

        long currentUsage = usageRepository.getUsageSum(tenantId, quotaCode, periodStart, periodEnd);
        long newUsage = currentUsage + quantity;

        boolean allowed = newUsage <= quota.getLimitValue();

        if (allowed) {
            recordUsage(tenantId, quotaCode, quantity, periodStart, periodEnd);
        }

        return new UsageCheckResult(
            allowed,
            quota.getLimitValue(),
            currentUsage,
            newUsage,
            quota.getLimitValue() - newUsage,
            periodStart,
            periodEnd,
            EnforcementAction.valueOf(quota.getEnforcementAction().name())
        );
    }

    @Transactional
    public void recordUsage(String quotaCode, long quantity) {
        UUID tenantId = requireTenantId();
        Quota quota = quotaRepository.findByTenantIdAndQuotaCode(tenantId, quotaCode)
            .orElseThrow(() -> new IllegalArgumentException("Quota not found: " + quotaCode));

        Instant periodStart = calculatePeriodStart(quota);
        Instant periodEnd = calculatePeriodEnd(quota, periodStart);

        recordUsage(tenantId, quotaCode, quantity, periodStart, periodEnd);
    }

    private void recordUsage(UUID tenantId, String quotaCode, long quantity,
                            Instant periodStart, Instant periodEnd) {
        Tenant tenant = requireTenant(tenantId);

        // Find or create usage record
        Optional<Usage> existing = usageRepository.findByTenantIdAndQuotaCodeAndPeriodStart(
            tenantId, quotaCode, periodStart);

        Usage usage = existing.orElseGet(() -> {
            Usage u = new Usage();
            u.setTenant(tenant);
            u.setQuotaCode(quotaCode);
            u.setPeriodStart(periodStart);
            u.setPeriodEnd(periodEnd);
            u.setQuantity(0L);
            return u;
        });

        usage.setQuantity(usage.getQuantity() + quantity);
        usage.setLastUpdatedAt(Instant.now());
        usageRepository.save(usage);
    }

    @Transactional(readOnly = true)
    public UsageSummary getUsageSummary(String quotaCode) {
        UUID tenantId = requireTenantId();
        Quota quota = quotaRepository.findByTenantIdAndQuotaCode(tenantId, quotaCode)
            .orElseThrow(() -> new IllegalArgumentException("Quota not found: " + quotaCode));

        Instant periodStart = calculatePeriodStart(quota);
        Instant periodEnd = calculatePeriodEnd(quota, periodStart);

        long currentUsage = usageRepository.getUsageSum(tenantId, quotaCode, periodStart, periodEnd);
        double utilization = quota.getLimitValue() > 0
            ? (double) currentUsage / quota.getLimitValue() * 100
            : 0;

        return new UsageSummary(
            quotaCode,
            quota.getQuotaName(),
            quota.getLimitValue(),
            currentUsage,
            quota.getLimitValue() - currentUsage,
            utilization,
            periodStart,
            periodEnd,
            PeriodType.valueOf(quota.getPeriodType().name())
        );
    }

    // ============================================================================
    // Plan-based Provisioning
    // ============================================================================

    @Transactional
    public void provisionFromPlan(UUID tenantId, String planCode) {
        Plan plan = planRepository.findByCode(planCode)
            .orElseThrow(() -> new IllegalArgumentException("Plan not found: " + planCode));

        Tenant tenant = requireTenant(tenantId);

        // Grant entitlements from plan
        for (PlanFeature pf : plan.getFeatures()) {
            grantEntitlement(new EntitlementRequest(
                pf.getFeatureCode(),
                pf.getFeatureName(),
                true,
                null,
                pf.getMetadata()
            ));
        }

        // Set quotas from plan
        for (PlanQuota pq : plan.getQuotas()) {
            setQuota(new QuotaRequest(
                pq.getQuotaCode(),
                pq.getQuotaName(),
                pq.getLimitValue(),
                PeriodType.valueOf(pq.getPeriodType().name()),
                pq.getPeriodValue(),
                pq.getResetDayOfMonth(),
                pq.getMetadata(),
                EnforcementAction.valueOf(pq.getEnforcementAction().name())
            ));
        }

        log.info("Provisioned plan {} for tenant {}", planCode, tenantId);
    }

    // ============================================================================
    // Helpers
    // ============================================================================

    private Instant calculatePeriodStart(Quota quota) {
        Instant now = Instant.now();
        switch (quota.getPeriodType()) {
            case HOURLY:
                return now.truncatedTo(java.time.temporal.ChronoUnit.HOURS);
            case DAILY:
                return now.truncatedTo(java.time.temporal.ChronoUnit.DAYS);
            case WEEKLY:
                return now.truncatedTo(java.time.temporal.ChronoUnit.WEEKS);
            case MONTHLY:
                return now.atZone(java.time.ZoneId.systemDefault())
                    .withDayOfMonth(quota.getResetDayOfMonth() != null ? quota.getResetDayOfMonth() : 1)
                    .toInstant();
            case YEARLY:
                return now.atZone(java.time.ZoneId.systemDefault())
                    .withDayOfYear(1)
                    .toInstant();
            default:
                return now.truncatedTo(java.time.temporal.ChronoUnit.DAYS);
        }
    }

    private Instant calculatePeriodEnd(Quota quota, Instant periodStart) {
        switch (quota.getPeriodType()) {
            case HOURLY:
                return periodStart.plus(quota.getPeriodValue(), java.time.temporal.ChronoUnit.HOURS);
            case DAILY:
                return periodStart.plus(quota.getPeriodValue(), java.time.temporal.ChronoUnit.DAYS);
            case WEEKLY:
                return periodStart.plus(quota.getPeriodValue(), java.time.temporal.ChronoUnit.WEEKS);
            case MONTHLY:
                return periodStart.plus(quota.getPeriodValue(), java.time.temporal.ChronoUnit.MONTHS);
            case YEARLY:
                return periodStart.plus(quota.getPeriodValue(), java.time.temporal.ChronoUnit.YEARS);
            default:
                return periodStart.plus(quota.getPeriodValue(), java.time.temporal.ChronoUnit.DAYS);
        }
    }

    private Tenant requireTenant(UUID tenantId) {
        return tenantRepository.findById(tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + tenantId));
    }

    private UUID requireTenantId() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant context available");
        }
        return tenantId;
    }

    private EntitlementDto toDto(Entitlement e) {
        EntitlementDto dto = new EntitlementDto();
        dto.setId(e.getId());
        dto.setFeatureCode(e.getFeatureCode());
        dto.setFeatureName(e.getFeatureName());
        dto.setGranted(e.getGranted());
        dto.setExpiresAt(e.getExpiresAt());
        dto.setMetadata(e.getMetadata());
        dto.setCreatedAt(e.getCreatedAt());
        dto.setUpdatedAt(e.getUpdatedAt());
        return dto;
    }

    private QuotaDto toQuotaDto(Quota q) {
        QuotaDto dto = new QuotaDto();
        dto.setId(q.getId());
        dto.setQuotaCode(q.getQuotaCode());
        dto.setQuotaName(q.getQuotaName());
        dto.setLimitValue(q.getLimitValue());
        dto.setPeriodType(PeriodType.valueOf(q.getPeriodType().name()));
        dto.setPeriodValue(q.getPeriodValue());
        dto.setResetDayOfMonth(q.getResetDayOfMonth());
        dto.setMetadata(q.getMetadata());
        dto.setEnforcementAction(EnforcementAction.valueOf(q.getEnforcementAction().name()));
        dto.setCreatedAt(q.getCreatedAt());
        dto.setUpdatedAt(q.getUpdatedAt());
        return dto;
    }

    // ============================================================================
    // DTOs
    // ============================================================================

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class EntitlementDto {
        private UUID id;
        private String featureCode;
        private String featureName;
        private Boolean granted;
        private Instant expiresAt;
        private Map<String, Object> metadata;
        private Instant createdAt;
        private Instant updatedAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class EntitlementRequest {
        private String featureCode;
        private String featureName;
        private Boolean granted = true;
        private Instant expiresAt;
        private Map<String, Object> metadata;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class QuotaDto {
        private UUID id;
        private String quotaCode;
        private String quotaName;
        private Long limitValue;
        private PeriodType periodType;
        private Integer periodValue;
        private Integer resetDayOfMonth;
        private Map<String, Object> metadata;
        private EnforcementAction enforcementAction;
        private Instant createdAt;
        private Instant updatedAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class QuotaRequest {
        private String quotaCode;
        private String quotaName;
        private Long limitValue;
        private PeriodType periodType = PeriodType.MONTHLY;
        private Integer periodValue = 1;
        private Integer resetDayOfMonth = 1;
        private Map<String, Object> metadata;
        private EnforcementAction enforcementAction = EnforcementAction.DENY;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class UsageCheckResult {
        private Boolean allowed;
        private Long limit;
        private Long currentUsage;
        private Long newUsage;
        private Long remaining;
        private Instant periodStart;
        private Instant periodEnd;
        private EnforcementAction enforcementAction;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class UsageSummary {
        private String quotaCode;
        private String quotaName;
        private Long limit;
        private Long used;
        private Long remaining;
        private Double utilizationPercent;
        private Instant periodStart;
        private Instant periodEnd;
        private PeriodType periodType;
    }

    public enum PeriodType {
        HOURLY, DAILY, WEEKLY, MONTHLY, YEARLY
    }

    public enum EnforcementAction {
        DENY, WARN, ALLOW_OVERAGE
    }
}