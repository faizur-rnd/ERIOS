package com.retail.platform.workflows;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkflowInstanceRepository extends JpaRepository<WorkflowInstance, UUID> {

    Page<WorkflowInstance> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);

    Optional<WorkflowInstance> findByIdAndTenantId(UUID id, UUID tenantId);

    long countByTenantIdAndStatus(UUID tenantId, WorkflowInstance.InstanceStatus status);
}
