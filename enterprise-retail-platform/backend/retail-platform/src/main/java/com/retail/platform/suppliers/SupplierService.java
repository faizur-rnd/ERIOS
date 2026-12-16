package com.retail.platform.suppliers;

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

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final TenantRepository tenantRepository;

    public Page<SupplierDto> list(String status, String category, String search, Pageable pageable) {
        UUID tenantId = requireTenantId();
        Supplier.SupplierStatus statusFilter = parseStatus(status);
        return supplierRepository.search(tenantId, statusFilter, blankToNull(category), blankToNull(search), pageable)
            .map(this::toDto);
    }

    public SupplierDto get(UUID id) {
        return toDto(load(id));
    }

    public Map<String, Object> summary() {
        UUID tenantId = requireTenantId();
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("active", supplierRepository.countByTenantIdAndStatus(tenantId, Supplier.SupplierStatus.ACTIVE));
        summary.put("review", supplierRepository.countByTenantIdAndStatus(tenantId, Supplier.SupplierStatus.REVIEW));
        summary.put("blocked", supplierRepository.countByTenantIdAndStatus(tenantId, Supplier.SupplierStatus.BLOCKED));
        Double avg = supplierRepository.averageLeadTime(tenantId);
        summary.put("averageLeadTimeDays", avg != null ? Math.round(avg) : 0);
        return summary;
    }

    @Transactional
    public SupplierDto create(SupplierRequest request) {
        UUID tenantId = requireTenantId();
        if (request.getCode() != null && supplierRepository.existsByTenantIdAndCode(tenantId, request.getCode())) {
            throw new IllegalArgumentException("Supplier code already exists: " + request.getCode());
        }
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + tenantId));

        Supplier supplier = new Supplier();
        supplier.setTenant(tenant);
        apply(supplier, request);
        supplier = supplierRepository.save(supplier);
        log.info("Created supplier {} for tenant {}", supplier.getId(), tenantId);
        return toDto(supplier);
    }

    @Transactional
    public SupplierDto update(UUID id, SupplierRequest request) {
        Supplier supplier = load(id);
        apply(supplier, request);
        supplier = supplierRepository.save(supplier);
        return toDto(supplier);
    }

    @Transactional
    public void delete(UUID id) {
        Supplier supplier = load(id);
        supplier.setIsActive(false);
        supplier.setStatus(Supplier.SupplierStatus.INACTIVE);
        supplierRepository.save(supplier);
    }

    private Supplier load(UUID id) {
        UUID tenantId = requireTenantId();
        return supplierRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Supplier not found: " + id));
    }

    private void apply(Supplier supplier, SupplierRequest request) {
        if (request.getName() != null) supplier.setName(request.getName());
        if (request.getCode() != null) supplier.setCode(request.getCode());
        if (request.getCategory() != null) supplier.setCategory(request.getCategory());
        if (request.getContactName() != null) supplier.setContactName(request.getContactName());
        if (request.getContactEmail() != null) supplier.setContactEmail(request.getContactEmail());
        if (request.getContactPhone() != null) supplier.setContactPhone(request.getContactPhone());
        if (request.getLeadTimeDays() != null) supplier.setLeadTimeDays(request.getLeadTimeDays());
        if (request.getRating() != null) supplier.setRating(request.getRating());
        if (request.getMinOrderValue() != null) supplier.setMinOrderValue(request.getMinOrderValue());
        if (request.getCurrencyCode() != null) supplier.setCurrencyCode(request.getCurrencyCode());
        if (request.getOnTimeRate() != null) supplier.setOnTimeRate(request.getOnTimeRate());
        if (request.getStatus() != null) {
            supplier.setStatus(request.getStatus());
            supplier.setIsActive(request.getStatus() == Supplier.SupplierStatus.ACTIVE);
        }
        if (request.getNotes() != null) supplier.setNotes(request.getNotes());
    }

    private SupplierDto toDto(Supplier s) {
        SupplierDto dto = new SupplierDto();
        dto.setId(s.getId());
        dto.setName(s.getName());
        dto.setCode(s.getCode());
        dto.setCategory(s.getCategory());
        dto.setContactName(s.getContactName());
        dto.setContactEmail(s.getContactEmail());
        dto.setContactPhone(s.getContactPhone());
        dto.setLeadTimeDays(s.getLeadTimeDays());
        dto.setRating(s.getRating());
        dto.setMinOrderValue(s.getMinOrderValue());
        dto.setCurrencyCode(s.getCurrencyCode());
        dto.setOnTimeRate(s.getOnTimeRate());
        dto.setTotalOrders(s.getTotalOrders());
        dto.setStatus(s.getStatus() != null ? s.getStatus().name() : null);
        dto.setActive(Boolean.TRUE.equals(s.getIsActive()));
        dto.setNotes(s.getNotes());
        return dto;
    }

    private UUID requireTenantId() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant context available");
        }
        return tenantId;
    }

    private Supplier.SupplierStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return Supplier.SupplierStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid supplier status: " + status);
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class SupplierDto {
        private UUID id;
        private String name;
        private String code;
        private String category;
        private String contactName;
        private String contactEmail;
        private String contactPhone;
        private Integer leadTimeDays;
        private BigDecimal rating;
        private BigDecimal minOrderValue;
        private String currencyCode;
        private BigDecimal onTimeRate;
        private Integer totalOrders;
        private String status;
        private boolean active;
        private String notes;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class SupplierRequest {
        @jakarta.validation.constraints.NotBlank
        private String name;
        private String code;
        private String category;
        @jakarta.validation.constraints.Email
        private String contactEmail;
        private String contactName;
        private String contactPhone;
        private Integer leadTimeDays;
        private BigDecimal rating;
        private BigDecimal minOrderValue;
        private String currencyCode;
        private BigDecimal onTimeRate;
        private Supplier.SupplierStatus status;
        private String notes;
    }
}
