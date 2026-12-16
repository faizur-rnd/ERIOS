package com.retail.platform.workflows;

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

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkflowService {

    private final WorkflowDefinitionRepository definitionRepository;
    private final WorkflowInstanceRepository instanceRepository;
    private final TenantRepository tenantRepository;

    public Page<DefinitionDto> listDefinitions(Pageable pageable) {
        UUID tenantId = requireTenantId();
        return definitionRepository.findByTenantIdOrderByName(tenantId, pageable).map(this::toDto);
    }

    @Transactional
    public DefinitionDto createDefinition(DefinitionRequest request) {
        UUID tenantId = requireTenantId();
        if (definitionRepository.existsByTenantIdAndCode(tenantId, request.getCode())) {
            throw new IllegalArgumentException("Workflow code already exists: " + request.getCode());
        }
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + tenantId));
        WorkflowDefinition definition = new WorkflowDefinition();
        definition.setTenant(tenant);
        definition.setCode(request.getCode());
        definition.setName(request.getName());
        definition.setEntityType(request.getEntityType());
        definition.setDescription(request.getDescription());
        definition.setSteps(request.getSteps() != null ? request.getSteps() : List.of());
        definition.setIsActive(request.getIsActive() == null || request.getIsActive());
        definition = definitionRepository.save(definition);
        log.info("Created workflow definition {} for tenant {}", definition.getCode(), tenantId);
        return toDto(definition);
    }

    public Page<InstanceDto> listInstances(Pageable pageable) {
        UUID tenantId = requireTenantId();
        return instanceRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable).map(this::toDto);
    }

    @Transactional
    public InstanceDto startInstance(InstanceRequest request) {
        UUID tenantId = requireTenantId();
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + tenantId));
        WorkflowDefinition definition = null;
        if (request.getDefinitionId() != null) {
            definition = definitionRepository.findByIdAndTenantId(request.getDefinitionId(), tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Workflow definition not found: " + request.getDefinitionId()));
        }
        WorkflowInstance instance = new WorkflowInstance();
        instance.setTenant(tenant);
        instance.setDefinition(definition);
        instance.setEntityType(request.getEntityType() != null
            ? request.getEntityType() : (definition != null ? definition.getEntityType() : "GENERIC"));
        instance.setEntityId(request.getEntityId());
        instance.setStatus(WorkflowInstance.InstanceStatus.PENDING);
        instance.setCurrentStep(0);
        instance.setRequestedBy(TenantContext.getCurrentUserIdAsUuid());
        instance = instanceRepository.save(instance);
        log.info("Started workflow instance {} for tenant {}", instance.getId(), tenantId);
        return toInstanceDto(instance);
    }

    @Transactional
    public InstanceDto transition(UUID instanceId, WorkflowInstance.InstanceStatus status) {
        UUID tenantId = requireTenantId();
        WorkflowInstance instance = instanceRepository.findByIdAndTenantId(instanceId, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Workflow instance not found: " + instanceId));
        instance.setStatus(status);
        if (status == WorkflowInstance.InstanceStatus.APPROVED) {
            instance.setCurrentStep((instance.getCurrentStep() == null ? 0 : instance.getCurrentStep()) + 1);
        }
        return toInstanceDto(instanceRepository.save(instance));
    }

    public Map<String, Object> summary() {
        UUID tenantId = requireTenantId();
        return Map.of(
            "pending", instanceRepository.countByTenantIdAndStatus(tenantId, WorkflowInstance.InstanceStatus.PENDING),
            "approved", instanceRepository.countByTenantIdAndStatus(tenantId, WorkflowInstance.InstanceStatus.APPROVED),
            "rejected", instanceRepository.countByTenantIdAndStatus(tenantId, WorkflowInstance.InstanceStatus.REJECTED)
        );
    }

    private DefinitionDto toDto(WorkflowDefinition d) {
        DefinitionDto dto = new DefinitionDto();
        dto.setId(d.getId());
        dto.setCode(d.getCode());
        dto.setName(d.getName());
        dto.setEntityType(d.getEntityType());
        dto.setDescription(d.getDescription());
        dto.setSteps(d.getSteps());
        dto.setActive(Boolean.TRUE.equals(d.getIsActive()));
        return dto;
    }

    private InstanceDto toInstanceDto(WorkflowInstance i) {
        InstanceDto dto = new InstanceDto();
        dto.setId(i.getId());
        dto.setDefinitionId(i.getDefinition() != null ? i.getDefinition().getId() : null);
        dto.setDefinitionCode(i.getDefinition() != null ? i.getDefinition().getCode() : null);
        dto.setEntityType(i.getEntityType());
        dto.setEntityId(i.getEntityId());
        dto.setStatus(i.getStatus() != null ? i.getStatus().name() : null);
        dto.setCurrentStep(i.getCurrentStep());
        dto.setRequestedBy(i.getRequestedBy());
        dto.setCreatedAt(i.getCreatedAt());
        return dto;
    }

    private InstanceDto toDto(WorkflowInstance i) {
        return toInstanceDto(i);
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
    public static class DefinitionDto {
        private UUID id;
        private String code;
        private String name;
        private String entityType;
        private String description;
        private List<Map<String, Object>> steps;
        private boolean active;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class InstanceDto {
        private UUID id;
        private UUID definitionId;
        private String definitionCode;
        private String entityType;
        private UUID entityId;
        private String status;
        private Integer currentStep;
        private UUID requestedBy;
        private java.time.Instant createdAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class DefinitionRequest {
        @jakarta.validation.constraints.NotBlank
        private String code;
        @jakarta.validation.constraints.NotBlank
        private String name;
        @jakarta.validation.constraints.NotBlank
        private String entityType;
        private String description;
        private List<Map<String, Object>> steps;
        private Boolean isActive;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class InstanceRequest {
        private UUID definitionId;
        private String entityType;
        private UUID entityId;
    }
}
