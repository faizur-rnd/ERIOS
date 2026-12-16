package com.retail.platform.stores;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.identity.User;
import com.retail.platform.identity.UserRepository;
import com.retail.platform.identity.UserStoreAssignment;
import com.retail.platform.identity.UserStoreAssignmentRepository;
import com.retail.platform.organization.LegalEntity;
import com.retail.platform.organization.LegalEntityRepository;
import com.retail.platform.organization.Region;
import com.retail.platform.organization.RegionRepository;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class StoreService {

    private final StoreRepository storeRepository;
    private final TenantRepository tenantRepository;
    private final LegalEntityRepository legalEntityRepository;
    private final RegionRepository regionRepository;
    private final UserRepository userRepository;
    private final UserStoreAssignmentRepository assignmentRepository;
    private final AuthorizationService authorizationService;

    // ============================================================================
    // Query Methods
    // ============================================================================

    public Page<StoreController.StoreDto> findAccessibleStores(UUID tenantId, String status, String storeType,
                                                                UUID regionId, UUID legalEntityId, String search,
                                                                Pageable pageable) {
        List<UUID> accessibleStoreIds = authorizationService.getAccessibleStoreIds();

        Specification<Store> spec = Specification.where((root, query, cb) -> {
            // Filter by tenant
            var tenantPredicate = cb.equal(root.get("tenant").get("id"), tenantId);

            // Filter by accessible stores
            var accessiblePredicate = root.get("id").in(accessibleStoreIds);

            // Filter by status
            var statusPredicate = status != null ? cb.equal(root.get("status"), Store.StoreStatus.valueOf(status)) : cb.conjunction();

            // Filter by store type
            var typePredicate = storeType != null ? cb.equal(root.get("storeType"), Store.StoreType.valueOf(storeType)) : cb.conjunction();

            // Filter by region
            var regionPredicate = regionId != null ? cb.equal(root.get("region").get("id"), regionId) : cb.conjunction();

            // Filter by legal entity
            var legalEntityPredicate = legalEntityId != null ? cb.equal(root.get("legalEntity").get("id"), legalEntityId) : cb.conjunction();

            // Search
            var searchPredicate = search != null && !search.isBlank() ?
                cb.or(
                    cb.like(cb.lower(root.get("name")), "%" + search.toLowerCase() + "%"),
                    cb.like(cb.lower(root.get("code")), "%" + search.toLowerCase() + "%"),
                    cb.like(cb.lower(root.get("displayName")), "%" + search.toLowerCase() + "%")
                ) : cb.conjunction();

            return cb.and(tenantPredicate, accessiblePredicate, statusPredicate, typePredicate,
                         regionPredicate, legalEntityPredicate, searchPredicate);
        });

        return storeRepository.findAll(spec, pageable).map(this::mapToDto);
    }

    public StoreController.StoreDto getStoreDto(UUID storeId) {
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new EntityNotFoundException("Store not found: " + storeId));
        return mapToDto(store);
    }

    // ============================================================================
    // Mutation Methods
    // ============================================================================

    @Transactional
    public StoreController.StoreDto createStore(UUID tenantId, StoreController.CreateStoreRequest request) {
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + tenantId));

        LegalEntity legalEntity = legalEntityRepository.findById(request.getLegalEntityId())
            .orElseThrow(() -> new EntityNotFoundException("Legal entity not found: " + request.getLegalEntityId()));

        if (!legalEntity.getTenant().getId().equals(tenantId)) {
            throw new IllegalArgumentException("Legal entity does not belong to tenant");
        }

        Region region = null;
        if (request.getRegionId() != null) {
            region = regionRepository.findById(request.getRegionId())
                .orElseThrow(() -> new EntityNotFoundException("Region not found: " + request.getRegionId()));
            if (!region.getTenant().getId().equals(tenantId)) {
                throw new IllegalArgumentException("Region does not belong to tenant");
            }
        }

        User manager = null;
        if (request.getManagerUserId() != null) {
            manager = userRepository.findById(request.getManagerUserId())
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + request.getManagerUserId()));
        }

        // Check code uniqueness within tenant
        if (storeRepository.existsByTenantAndCode(tenant, request.getCode())) {
            throw new IllegalArgumentException("Store code already exists in tenant: " + request.getCode());
        }

        Store store = new Store();
        store.setTenant(tenant);
        store.setLegalEntity(legalEntity);
        store.setRegion(region);
        store.setCode(request.getCode());
        store.setName(request.getName());
        store.setDisplayName(request.getDisplayName());
        store.setStoreType(request.getStoreType());
        store.setStatus(Store.StoreStatus.ACTIVE);
        store.setAddressLine1(request.getAddressLine1());
        store.setAddressLine2(request.getAddressLine2());
        store.setCity(request.getCity());
        store.setStateProvince(request.getStateProvince());
        store.setPostalCode(request.getPostalCode());
        store.setCountryCode(request.getCountryCode());
        store.setPhone(request.getPhone());
        store.setEmail(request.getEmail());
        store.setManagerUser(manager);
        store.setOpenedAt(request.getOpenedAt());

        // Inherit AI settings from tenant
        inheritTenantAiSettings(store, tenant);

        store = storeRepository.save(store);
        log.info("Created store: {} ({}) for tenant: {}", store.getCode(), store.getId(), tenantId);

        return mapToDto(store);
    }

    @Transactional
    public StoreController.StoreDto updateStore(UUID storeId, StoreController.UpdateStoreRequest request) {
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new EntityNotFoundException("Store not found: " + storeId));

        if (request.getName() != null) store.setName(request.getName());
        if (request.getDisplayName() != null) store.setDisplayName(request.getDisplayName());
        if (request.getStoreType() != null) store.setStoreType(request.getStoreType());
        if (request.getRegionId() != null) {
            Region region = regionRepository.findById(request.getRegionId())
                .orElseThrow(() -> new EntityNotFoundException("Region not found: " + request.getRegionId()));
            if (!region.getTenant().getId().equals(store.getTenant().getId())) {
                throw new IllegalArgumentException("Region does not belong to tenant");
            }
            store.setRegion(region);
        }
        if (request.getAddressLine1() != null) store.setAddressLine1(request.getAddressLine1());
        if (request.getAddressLine2() != null) store.setAddressLine2(request.getAddressLine2());
        if (request.getCity() != null) store.setCity(request.getCity());
        if (request.getStateProvince() != null) store.setStateProvince(request.getStateProvince());
        if (request.getPostalCode() != null) store.setPostalCode(request.getPostalCode());
        if (request.getCountryCode() != null) store.setCountryCode(request.getCountryCode());
        if (request.getPhone() != null) store.setPhone(request.getPhone());
        if (request.getEmail() != null) store.setEmail(request.getEmail());
        if (request.getManagerUserId() != null) {
            User manager = userRepository.findById(request.getManagerUserId())
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + request.getManagerUserId()));
            store.setManagerUser(manager);
        }
        if (request.getOpenedAt() != null) store.setOpenedAt(request.getOpenedAt());
        if (request.getClosedAt() != null) store.setClosedAt(request.getClosedAt());
        if (request.getSettings() != null) store.setSettings(request.getSettings());
        if (request.getOpeningHours() != null) store.setOpeningHours(request.getOpeningHours());
        if (request.getTaxConfig() != null) store.setTaxConfig(request.getTaxConfig());
        if (request.getPosConfig() != null) store.setPosConfig(request.getPosConfig());
        if (request.getErpConfig() != null) store.setErpConfig(request.getErpConfig());

        store = storeRepository.save(store);
        log.info("Updated store: {}", storeId);

        return mapToDto(store);
    }

    @Transactional
    public StoreController.StoreDto updateStoreStatus(UUID storeId, Store.StoreStatus status) {
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new EntityNotFoundException("Store not found: " + storeId));

        store.setStatus(status);
        if (status == Store.StoreStatus.CLOSED && store.getClosedAt() == null) {
            store.setClosedAt(java.time.LocalDate.now());
        }

        store = storeRepository.save(store);
        log.info("Updated store status: {} -> {}", storeId, status);

        return mapToDto(store);
    }

    @Transactional
    public void deleteStore(UUID storeId) {
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new EntityNotFoundException("Store not found: " + storeId));

        store.setStatus(Store.StoreStatus.CLOSED);
        store.setClosedAt(java.time.LocalDate.now());
        storeRepository.save(store);

        log.info("Soft deleted store: {}", storeId);
    }

    // ============================================================================
    // Assignments
    // ============================================================================

    public List<StoreController.UserStoreAssignmentDto> getStoreAssignments(UUID storeId) {
        List<UserStoreAssignment> assignments = assignmentRepository.findByStoreId(storeId);
        return assignments.stream().map(this::mapAssignmentToDto).collect(Collectors.toList());
    }

    @Transactional
    public StoreController.UserStoreAssignmentDto assignUserToStore(UUID storeId, StoreController.AssignUserRequest request) {
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new EntityNotFoundException("Store not found: " + storeId));

        User user = userRepository.findById(request.getUserId())
            .orElseThrow(() -> new EntityNotFoundException("User not found: " + request.getUserId()));

        if (!user.getTenant().getId().equals(store.getTenant().getId())) {
            throw new IllegalArgumentException("User does not belong to store's tenant");
        }

        // Check if assignment already exists
        Optional<UserStoreAssignment> existing = assignmentRepository
            .findByStoreIdAndUserIdAndActiveTrue(storeId, request.getUserId());

        UserStoreAssignment assignment;
        if (existing.isPresent()) {
            assignment = existing.get();
            assignment.setRoleCode(request.getRoleCode());
            assignment.setValidFrom(request.getValidFrom() != null ? request.getValidFrom() : Instant.now());
            assignment.setValidTo(request.getValidTo());
        } else {
            assignment = new UserStoreAssignment();
            assignment.setStore(store);
            assignment.setUser(user);
            assignment.setRoleCode(request.getRoleCode());
            assignment.setValidFrom(request.getValidFrom() != null ? request.getValidFrom() : Instant.now());
            assignment.setValidTo(request.getValidTo());
            assignment.setActive(true);
        }

        assignment = assignmentRepository.save(assignment);
        return mapAssignmentToDto(assignment);
    }

    @Transactional
    public void removeStoreAssignment(UUID assignmentId) {
        UserStoreAssignment assignment = assignmentRepository.findById(assignmentId)
            .orElseThrow(() -> new EntityNotFoundException("Assignment not found: " + assignmentId));

        assignment.setActive(false);
        assignmentRepository.save(assignment);
    }

    // ============================================================================
    // AI Configuration
    // ============================================================================

    public StoreController.StoreAiConfigDto getStoreAiConfig(UUID storeId) {
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new EntityNotFoundException("Store not found: " + storeId));

        return mapToAiConfigDto(store);
    }

    @Transactional
    public StoreController.StoreAiConfigDto updateStoreAiConfig(UUID storeId, StoreController.StoreAiConfigDto config) {
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new EntityNotFoundException("Store not found: " + storeId));

        applyAiConfigToStore(store, config);
        store = storeRepository.save(store);

        return mapToAiConfigDto(store);
    }

    @Transactional
    public StoreController.StoreAiConfigDto resetStoreAiConfig(UUID storeId) {
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new EntityNotFoundException("Store not found: " + storeId));

        inheritTenantAiSettings(store, store.getTenant());
        store = storeRepository.save(store);

        return mapToAiConfigDto(store);
    }

    // ============================================================================
    // Helper Methods
    // ============================================================================

    private void inheritTenantAiSettings(Store store, Tenant tenant) {
        store.setAiAssistantEnabled(tenant.getAiAssistantEnabled());
        store.setAiAssistantModel(tenant.getAiAssistantModel());
        store.setKnowledgeHubEnabled(tenant.getKnowledgeHubEnabled());
        store.setForecastingEnabled(tenant.getForecastingEnabled());
        store.setForecastingModel(tenant.getForecastingModel());
        store.setForecastingHorizonDays(tenant.getForecastingHorizonDays());
        store.setInventoryIntelligenceEnabled(tenant.getInventoryIntelligenceEnabled());
        store.setInventoryReorderPointMethod(tenant.getInventoryReorderPointMethod());
        store.setProcurementIntelligenceEnabled(tenant.getProcurementIntelligenceEnabled());
        store.setExecutiveIntelligenceEnabled(tenant.getExecutiveIntelligenceEnabled());
        store.setStoreOpsEnabled(tenant.getStoreOpsEnabled());
        store.setAiAgentsEnabled(tenant.getAiAgentsEnabled());
        store.setAiAgentsAutonomyLevel(tenant.getAiAgentsAutonomyLevel());
        store.setIntegrationsEnabled(tenant.getIntegrationsEnabled());
        store.setAiProviderOverride(tenant.getAiProvider());
        store.setAiRateLimitRpmOverride(tenant.getAiRateLimitRpm());
        store.setAiPrivacyModeOverride(tenant.getAiPrivacyMode());
    }

    private void applyAiConfigToStore(Store store, StoreController.StoreAiConfigDto config) {
        if (config.getAiAssistantEnabled() != null) store.setAiAssistantEnabled(config.getAiAssistantEnabled());
        if (config.getAiAssistantModel() != null) store.setAiAssistantModel(config.getAiAssistantModel());
        if (config.getAiAssistantCustomInstructions() != null) store.setAiAssistantCustomInstructions(config.getAiAssistantCustomInstructions());
        if (config.getKnowledgeHubEnabled() != null) store.setKnowledgeHubEnabled(config.getKnowledgeHubEnabled());
        if (config.getKnowledgeHubCategories() != null) store.setKnowledgeHubCategories(config.getKnowledgeHubCategories());
        if (config.getForecastingEnabled() != null) store.setForecastingEnabled(config.getForecastingEnabled());
        if (config.getForecastingModel() != null) store.setForecastingModel(config.getForecastingModel());
        if (config.getForecastingHorizonDays() != null) store.setForecastingHorizonDays(config.getForecastingHorizonDays());
        if (config.getForecastingCustomSeasonality() != null) store.setForecastingCustomSeasonality(config.getForecastingCustomSeasonality());
        if (config.getInventoryIntelligenceEnabled() != null) store.setInventoryIntelligenceEnabled(config.getInventoryIntelligenceEnabled());
        if (config.getInventoryReorderPointMethod() != null) store.setInventoryReorderPointMethod(config.getInventoryReorderPointMethod());
        if (config.getInventoryAutoReorder() != null) store.setInventoryAutoReorder(config.getInventoryAutoReorder());
        if (config.getInventoryTransferPriority() != null) store.setInventoryTransferPriority(config.getInventoryTransferPriority());
        if (config.getProcurementIntelligenceEnabled() != null) store.setProcurementIntelligenceEnabled(config.getProcurementIntelligenceEnabled());
        if (config.getProcurementPreferredSuppliers() != null) store.setProcurementPreferredSuppliers(config.getProcurementPreferredSuppliers());
        if (config.getProcurementAutoPoThreshold() != null) store.setProcurementAutoPoThreshold(config.getProcurementAutoPoThreshold());
        if (config.getExecutiveIntelligenceEnabled() != null) store.setExecutiveIntelligenceEnabled(config.getExecutiveIntelligenceEnabled());
        if (config.getExecutiveCustomKpis() != null) store.setExecutiveCustomKpis(config.getExecutiveCustomKpis());
        if (config.getStoreOpsEnabled() != null) store.setStoreOpsEnabled(config.getStoreOpsEnabled());
        if (config.getStoreOpsShiftTemplateId() != null) store.setStoreOpsShiftTemplateId(config.getStoreOpsShiftTemplateId());
        if (config.getStoreOpsTaskTemplates() != null) store.setStoreOpsTaskTemplates(config.getStoreOpsTaskTemplates());
        if (config.getAiAgentsEnabled() != null) store.setAiAgentsEnabled(config.getAiAgentsEnabled());
        if (config.getAiAgentsAutonomyLevel() != null) store.setAiAgentsAutonomyLevel(config.getAiAgentsAutonomyLevel());
        if (config.getAiAgentsAllowedTypes() != null) store.setAiAgentsAllowedTypes(config.getAiAgentsAllowedTypes());
        if (config.getIntegrationsEnabled() != null) store.setIntegrationsEnabled(config.getIntegrationsEnabled());
        if (config.getIntegrationsPosConfig() != null) store.setIntegrationsPosConfig(config.getIntegrationsPosConfig());
        if (config.getIntegrationsErpConfig() != null) store.setIntegrationsErpConfig(config.getIntegrationsErpConfig());
        if (config.getIntegrationsWmsConfig() != null) store.setIntegrationsWmsConfig(config.getIntegrationsWmsConfig());
        if (config.getAuditEnhancedLogging() != null) store.setAuditEnhancedLogging(config.getAuditEnhancedLogging());
        if (config.getAuditDataRetentionOverrideDays() != null) store.setAuditDataRetentionOverrideDays(config.getAuditDataRetentionOverrideDays());
        if (config.getAiProviderOverride() != null) store.setAiProviderOverride(config.getAiProviderOverride());
        if (config.getAiModelOverrides() != null) store.setAiModelOverrides(config.getAiModelOverrides());
        if (config.getAiRateLimitRpmOverride() != null) store.setAiRateLimitRpmOverride(config.getAiRateLimitRpmOverride());
        if (config.getAiPrivacyModeOverride() != null) store.setAiPrivacyModeOverride(config.getAiPrivacyModeOverride());
    }

    private StoreController.StoreDto mapToDto(Store store) {
        StoreController.StoreDto dto = new StoreController.StoreDto();
        dto.setId(store.getId());
        dto.setCode(store.getCode());
        dto.setName(store.getName());
        dto.setDisplayName(store.getDisplayNameOrName());
        dto.setStoreType(store.getStoreType().name());
        dto.setStatus(store.getStatus().name());
        dto.setAddressLine1(store.getAddressLine1());
        dto.setAddressLine2(store.getAddressLine2());
        dto.setCity(store.getCity());
        dto.setStateProvince(store.getStateProvince());
        dto.setPostalCode(store.getPostalCode());
        dto.setCountryCode(store.getCountryCode());
        dto.setPhone(store.getPhone());
        dto.setEmail(store.getEmail());
        dto.setRegionId(store.getRegion() != null ? store.getRegion().getId() : null);
        dto.setRegionName(store.getRegion() != null ? store.getRegion().getName() : null);
        dto.setLegalEntityId(store.getLegalEntity() != null ? store.getLegalEntity().getId() : null);
        dto.setLegalEntityName(store.getLegalEntity() != null ? store.getLegalEntity().getLegalName() : null);
        dto.setManagerUserId(store.getManagerUser() != null ? store.getManagerUser().getId() : null);
        dto.setManagerName(store.getManagerUser() != null ?
            store.getManagerUser().getFirstName() + " " + store.getManagerUser().getLastName() : null);
        dto.setOpenedAt(store.getOpenedAt());
        dto.setClosedAt(store.getClosedAt());
        dto.setAiAssistantEnabled(store.getAiAssistantEnabled());
        dto.setForecastingEnabled(store.getForecastingEnabled());
        dto.setInventoryIntelligenceEnabled(store.getInventoryIntelligenceEnabled());
        dto.setProcurementIntelligenceEnabled(store.getProcurementIntelligenceEnabled());
        dto.setExecutiveIntelligenceEnabled(store.getExecutiveIntelligenceEnabled());
        dto.setStoreOpsEnabled(store.getStoreOpsEnabled());
        dto.setAiAgentsEnabled(store.getAiAgentsEnabled());
        dto.setIntegrationsEnabled(store.getIntegrationsEnabled());
        return dto;
    }

    private StoreController.UserStoreAssignmentDto mapAssignmentToDto(UserStoreAssignment assignment) {
        StoreController.UserStoreAssignmentDto dto = new StoreController.UserStoreAssignmentDto();
        dto.setId(assignment.getId());
        dto.setUserId(assignment.getUser().getId());
        dto.setUsername(assignment.getUser().getUsername());
        dto.setEmail(assignment.getUser().getEmail());
        dto.setFirstName(assignment.getUser().getFirstName());
        dto.setLastName(assignment.getUser().getLastName());
        dto.setRoleCode(assignment.getRoleCode());
        dto.setRoleName(assignment.getRoleCode()); // Could lookup role name
        dto.setValidFrom(assignment.getValidFrom());
        dto.setValidTo(assignment.getValidTo());
        dto.setActive(assignment.getActive());
        return dto;
    }

    private StoreController.StoreAiConfigDto mapToAiConfigDto(Store store) {
        StoreController.StoreAiConfigDto dto = new StoreController.StoreAiConfigDto();
        dto.setStoreId(store.getId());
        dto.setAiAssistantEnabled(store.getAiAssistantEnabled());
        dto.setAiAssistantModel(store.getAiAssistantModel());
        dto.setAiAssistantCustomInstructions(store.getAiAssistantCustomInstructions());
        dto.setKnowledgeHubEnabled(store.getKnowledgeHubEnabled());
        dto.setKnowledgeHubCategories(store.getKnowledgeHubCategories());
        dto.setForecastingEnabled(store.getForecastingEnabled());
        dto.setForecastingModel(store.getForecastingModel());
        dto.setForecastingHorizonDays(store.getForecastingHorizonDays());
        dto.setForecastingCustomSeasonality(store.getForecastingCustomSeasonality());
        dto.setInventoryIntelligenceEnabled(store.getInventoryIntelligenceEnabled());
        dto.setInventoryReorderPointMethod(store.getInventoryReorderPointMethod());
        dto.setInventoryAutoReorder(store.getInventoryAutoReorder());
        dto.setInventoryTransferPriority(store.getInventoryTransferPriority());
        dto.setProcurementIntelligenceEnabled(store.getProcurementIntelligenceEnabled());
        dto.setProcurementPreferredSuppliers(store.getProcurementPreferredSuppliers());
        dto.setProcurementAutoPoThreshold(store.getProcurementAutoPoThreshold());
        dto.setExecutiveIntelligenceEnabled(store.getExecutiveIntelligenceEnabled());
        dto.setExecutiveCustomKpis(store.getExecutiveCustomKpis());
        dto.setStoreOpsEnabled(store.getStoreOpsEnabled());
        dto.setStoreOpsShiftTemplateId(store.getStoreOpsShiftTemplateId());
        dto.setStoreOpsTaskTemplates(store.getStoreOpsTaskTemplates());
        dto.setAiAgentsEnabled(store.getAiAgentsEnabled());
        dto.setAiAgentsAutonomyLevel(store.getAiAgentsAutonomyLevel());
        dto.setAiAgentsAllowedTypes(store.getAiAgentsAllowedTypes());
        dto.setIntegrationsEnabled(store.getIntegrationsEnabled());
        dto.setIntegrationsPosConfig(store.getIntegrationsPosConfig());
        dto.setIntegrationsErpConfig(store.getIntegrationsErpConfig());
        dto.setIntegrationsWmsConfig(store.getIntegrationsWmsConfig());
        dto.setAuditEnhancedLogging(store.getAuditEnhancedLogging());
        dto.setAuditDataRetentionOverrideDays(store.getAuditDataRetentionOverrideDays());
        dto.setAiProviderOverride(store.getAiProviderOverride());
        dto.setAiModelOverrides(store.getAiModelOverrides());
        dto.setAiRateLimitRpmOverride(store.getAiRateLimitRpmOverride());
        dto.setAiPrivacyModeOverride(store.getAiPrivacyModeOverride());
        return dto;
    }
}