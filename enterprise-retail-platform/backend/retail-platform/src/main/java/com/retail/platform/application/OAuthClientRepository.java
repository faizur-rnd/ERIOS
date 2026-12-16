package com.retail.platform.application;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OAuthClientRepository extends JpaRepository<OAuthClient, UUID> {

    Optional<OAuthClient> findByClientId(String clientId);

    List<OAuthClient> findByTenantId(UUID tenantId);

    List<OAuthClient> findByTenantIdAndStatus(UUID tenantId, String status);

    boolean existsByClientId(String clientId);

    @Query("SELECT c FROM OAuthClient c WHERE c.tenantId = :tenantId AND c.status = 'ACTIVE'")
    List<OAuthClient> findActiveByTenantId(@Param("tenantId") UUID tenantId);
}
