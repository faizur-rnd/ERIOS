package com.retail.platform.workflows;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "workflow_instances", indexes = {
    @Index(name = "idx_workflow_instances_tenant", columnList = "tenant_id"),
    @Index(name = "idx_workflow_instances_status", columnList = "tenant_id, status")
})
@Getter
@Setter
public class WorkflowInstance extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne
    @JoinColumn(name = "definition_id")
    private WorkflowDefinition definition;

    @NotBlank
    @Size(max = 50)
    @Column(name = "entity_type", nullable = false, length = 50)
    private String entityType;

    @Column(name = "entity_id")
    private UUID entityId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private InstanceStatus status = InstanceStatus.PENDING;

    @Column(name = "current_step", nullable = false)
    private Integer currentStep = 0;

    @Column(name = "requested_by")
    private UUID requestedBy;

    public enum InstanceStatus {
        PENDING, APPROVED, REJECTED, CANCELLED, COMPLETED
    }
}
