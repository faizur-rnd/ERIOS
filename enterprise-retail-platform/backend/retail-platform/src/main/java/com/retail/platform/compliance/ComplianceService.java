package com.retail.platform.compliance;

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

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ComplianceService {

    private final GrcPolicyRepository policyRepository;
    private final GrcRiskRepository riskRepository;
    private final TenantRepository tenantRepository;

    public Page<PolicyDto> listPolicies(Pageable pageable) {
        UUID tenantId = requireTenantId();
        return policyRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable).map(this::toDto);
    }

    @Transactional
    public PolicyDto createPolicy(PolicyRequest request) {
        UUID tenantId = requireTenantId();
        if (policyRepository.existsByTenantIdAndCode(tenantId, request.getCode())) {
            throw new IllegalArgumentException("Policy code already exists: " + request.getCode());
        }
        Tenant tenant = requireTenant(tenantId);
        GrcPolicy policy = new GrcPolicy();
        policy.setTenant(tenant);
        policy.setCode(request.getCode());
        policy.setTitle(request.getTitle());
        policy.setCategory(request.getCategory() != null ? request.getCategory() : "GENERAL");
        policy.setStatus(request.getStatus() != null ? request.getStatus() : GrcPolicy.PolicyStatus.DRAFT);
        policy.setOwnerUserId(request.getOwnerUserId());
        policy.setReviewDueAt(request.getReviewDueAt());
        policy.setDescription(request.getDescription());
        policy = policyRepository.save(policy);
        log.info("Created GRC policy {} for tenant {}", policy.getCode(), tenantId);
        return toDto(policy);
    }

    public Page<RiskDto> listRisks(Pageable pageable) {
        UUID tenantId = requireTenantId();
        return riskRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable).map(this::toRiskDto);
    }

    @Transactional
    public RiskDto createRisk(RiskRequest request) {
        UUID tenantId = requireTenantId();
        if (riskRepository.existsByTenantIdAndCode(tenantId, request.getCode())) {
            throw new IllegalArgumentException("Risk code already exists: " + request.getCode());
        }
        Tenant tenant = requireTenant(tenantId);
        GrcRisk risk = new GrcRisk();
        risk.setTenant(tenant);
        risk.setCode(request.getCode());
        risk.setTitle(request.getTitle());
        risk.setCategory(request.getCategory() != null ? request.getCategory() : "OPERATIONAL");
        risk.setLikelihood(request.getLikelihood() != null ? request.getLikelihood() : 1);
        risk.setImpact(request.getImpact() != null ? request.getImpact() : 1);
        risk.setStatus(request.getStatus() != null ? request.getStatus() : GrcRisk.RiskStatus.OPEN);
        risk.setOwnerUserId(request.getOwnerUserId());
        risk.setDescription(request.getDescription());
        risk = riskRepository.save(risk);
        log.info("Created GRC risk {} score {} for tenant {}", risk.getCode(), risk.getRiskScore(), tenantId);
        return toRiskDto(risk);
    }

    @Transactional
    public RiskDto updateRiskStatus(UUID riskId, GrcRisk.RiskStatus status) {
        UUID tenantId = requireTenantId();
        GrcRisk risk = riskRepository.findByIdAndTenantId(riskId, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Risk not found: " + riskId));
        risk.setStatus(status);
        return toRiskDto(riskRepository.save(risk));
    }

    public Map<String, Object> summary() {
        UUID tenantId = requireTenantId();
        long openRisks = riskRepository.countByTenantIdAndStatus(tenantId, GrcRisk.RiskStatus.OPEN);
        long mitigating = riskRepository.countByTenantIdAndStatus(tenantId, GrcRisk.RiskStatus.MITIGATING);
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("activePolicies", policyRepository.countByTenantIdAndStatus(tenantId, GrcPolicy.PolicyStatus.ACTIVE));
        summary.put("draftPolicies", policyRepository.countByTenantIdAndStatus(tenantId, GrcPolicy.PolicyStatus.DRAFT));
        summary.put("openRisks", openRisks);
        summary.put("mitigatingRisks", mitigating);
        summary.put("closedRisks", riskRepository.countByTenantIdAndStatus(tenantId, GrcRisk.RiskStatus.CLOSED));
        summary.put("overdueReviews", policyRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, Pageable.ofSize(500))
            .stream().filter(p -> p.getReviewDueAt() != null && p.getReviewDueAt().isBefore(LocalDate.now())).count());
        return summary;
    }

    private PolicyDto toDto(GrcPolicy p) {
        PolicyDto dto = new PolicyDto();
        dto.setId(p.getId());
        dto.setCode(p.getCode());
        dto.setTitle(p.getTitle());
        dto.setCategory(p.getCategory());
        dto.setStatus(p.getStatus() != null ? p.getStatus().name() : null);
        dto.setOwnerUserId(p.getOwnerUserId());
        dto.setReviewDueAt(p.getReviewDueAt());
        dto.setDescription(p.getDescription());
        dto.setCreatedAt(p.getCreatedAt());
        return dto;
    }

    private RiskDto toRiskDto(GrcRisk r) {
        RiskDto dto = new RiskDto();
        dto.setId(r.getId());
        dto.setCode(r.getCode());
        dto.setTitle(r.getTitle());
        dto.setCategory(r.getCategory());
        dto.setLikelihood(r.getLikelihood());
        dto.setImpact(r.getImpact());
        dto.setRiskScore(r.getRiskScore());
        dto.setStatus(r.getStatus() != null ? r.getStatus().name() : null);
        dto.setOwnerUserId(r.getOwnerUserId());
        dto.setDescription(r.getDescription());
        dto.setCreatedAt(r.getCreatedAt());
        return dto;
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

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class PolicyDto {
        private UUID id;
        private String code;
        private String title;
        private String category;
        private String status;
        private UUID ownerUserId;
        private LocalDate reviewDueAt;
        private String description;
        private java.time.Instant createdAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class RiskDto {
        private UUID id;
        private String code;
        private String title;
        private String category;
        private Integer likelihood;
        private Integer impact;
        private int riskScore;
        private String status;
        private UUID ownerUserId;
        private String description;
        private java.time.Instant createdAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class PolicyRequest {
        @jakarta.validation.constraints.NotBlank
        private String code;
        @jakarta.validation.constraints.NotBlank
        private String title;
        private String category;
        private GrcPolicy.PolicyStatus status;
        private UUID ownerUserId;
        private LocalDate reviewDueAt;
        private String description;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class RiskRequest {
        @jakarta.validation.constraints.NotBlank
        private String code;
        @jakarta.validation.constraints.NotBlank
        private String title;
        private String category;
        private Integer likelihood;
        private Integer impact;
        private GrcRisk.RiskStatus status;
        private UUID ownerUserId;
        private String description;
    }
}
