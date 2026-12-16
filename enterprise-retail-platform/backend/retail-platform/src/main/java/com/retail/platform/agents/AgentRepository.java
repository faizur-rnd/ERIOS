package com.retail.platform.agents;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AgentRepository extends JpaRepository<Agent, UUID> {

    Page<Agent> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);

    Optional<Agent> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Agent> findFirstByTenantIdAndAgentTypeIgnoreCase(UUID tenantId, String agentType);

    long countByTenantIdAndStatus(UUID tenantId, Agent.AgentStatus status);
}
