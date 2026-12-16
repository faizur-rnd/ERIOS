package com.retail.platform.tenancy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Tenant context service. Resolves the current tenant (with settings and branding)
 * and provides tenant administration used by the Phase 01 tenant context.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TenantService {

    private final TenantRepository tenantRepository;

    /**
     * Resolve the tenant bound to the current request context, including settings
     * and branding.
     */
    @Transactional(readOnly = true)
    public Optional<TenantDto> resolveCurrentTenant() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            return Optional.empty();
        }
        return tenantRepository.findById(tenantId).map(this::toDto);
    }

    @Transactional(readOnly = true)
    public Optional<TenantDto> getTenant(UUID tenantId) {
        return tenantRepository.findById(tenantId).map(this::toDto);
    }

    @Transactional(readOnly = true)
    public Optional<TenantDto> getTenantByCode(String code) {
        return tenantRepository.findByCode(code).map(this::toDto);
    }

    @Transactional(readOnly = true)
    public Page<TenantDto> listTenants(Pageable pageable) {
        return tenantRepository.findAll(pageable).map(this::toDto);
    }

    @Transactional
    public TenantDto createTenant(TenantCreateRequest request) {
        if (tenantRepository.existsByCode(request.getCode())) {
            throw new IllegalArgumentException("Tenant with code " + request.getCode() + " already exists");
        }
        Tenant tenant = new Tenant();
        tenant.setCode(request.getCode());
        tenant.setName(request.getName());
        tenant.setDisplayName(request.getDisplayName());
        tenant.setDescription(request.getDescription());
        tenant.setStatus(request.getStatus() != null ? request.getStatus() : "ACTIVE");
        tenant.setSettings(request.getSettings() != null ? request.getSettings() : Map.of());
        tenant.setBranding(request.getBranding() != null ? request.getBranding() : Map.of());
        return toDto(tenantRepository.save(tenant));
    }

    @Transactional
    public TenantDto updateTenant(UUID tenantId, TenantUpdateRequest request) {
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new AccessDeniedException("Tenant not found"));

        if (request.getName() != null) {
            tenant.setName(request.getName());
        }
        if (request.getDisplayName() != null) {
            tenant.setDisplayName(request.getDisplayName());
        }
        if (request.getDescription() != null) {
            tenant.setDescription(request.getDescription());
        }
        if (request.getStatus() != null) {
            tenant.setStatus(request.getStatus());
        }
        return toDto(tenantRepository.save(tenant));
    }

    @Transactional
    public TenantDto updateSettings(UUID tenantId, Map<String, Object> settings) {
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new AccessDeniedException("Tenant not found"));
        tenant.setSettings(settings != null ? settings : Map.of());
        return toDto(tenantRepository.save(tenant));
    }

    @Transactional
    public TenantDto updateBranding(UUID tenantId, Map<String, Object> branding) {
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new AccessDeniedException("Tenant not found"));
        tenant.setBranding(branding != null ? branding : Map.of());
        return toDto(tenantRepository.save(tenant));
    }

    private TenantDto toDto(Tenant tenant) {
        TenantDto dto = new TenantDto();
        dto.setId(tenant.getId());
        dto.setCode(tenant.getCode());
        dto.setName(tenant.getName());
        dto.setDisplayName(tenant.getDisplayName());
        dto.setDescription(tenant.getDescription());
        dto.setStatus(tenant.getStatus());
        dto.setSettings(tenant.getSettings());
        dto.setBranding(tenant.getBranding());
        return dto;
    }

    // ============================================================================
    // DTOs
    // ============================================================================

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class TenantDto {
        private UUID id;
        private String code;
        private String name;
        private String displayName;
        private String description;
        private String status;
        private Map<String, Object> settings;
        private Map<String, Object> branding;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class TenantCreateRequest {
        private String code;
        private String name;
        private String displayName;
        private String description;
        private String status;
        private Map<String, Object> settings;
        private Map<String, Object> branding;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class TenantUpdateRequest {
        private String name;
        private String displayName;
        private String description;
        private String status;
    }

    public record TenantContextSummary(
        UUID tenantId,
        String tenantCode,
        String tenantName,
        Map<String, Object> settings,
        Map<String, Object> branding
    ) {}
}
