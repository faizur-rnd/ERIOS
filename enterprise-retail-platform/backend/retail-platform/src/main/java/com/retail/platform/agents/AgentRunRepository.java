package com.retail.platform.agents;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AgentRunRepository extends JpaRepository<AgentRun, UUID> {

    Page<AgentRun> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);

    Page<AgentRun> findByTenantIdAndAgentIdOrderByCreatedAtDesc(UUID tenantId, UUID agentId, Pageable pageable);
}
