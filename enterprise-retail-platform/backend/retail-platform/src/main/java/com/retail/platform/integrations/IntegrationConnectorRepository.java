package com.retail.platform.integrations;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface IntegrationConnectorRepository extends JpaRepository<IntegrationConnector, UUID> {

    Page<IntegrationConnector> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);

    Optional<IntegrationConnector> findByIdAndTenantId(UUID id, UUID tenantId);

    long countByTenantIdAndStatus(UUID tenantId, IntegrationConnector.ConnectorStatus status);
}
