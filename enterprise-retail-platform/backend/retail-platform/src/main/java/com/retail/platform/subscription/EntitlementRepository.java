package com.retail.platform.subscription;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EntitlementRepository extends JpaRepository<Entitlement, UUID> {

    List<Entitlement> findByTenantId(UUID tenantId);

    Optional<Entitlement> findByTenantIdAndFeatureCode(@Param("tenantId") UUID tenantId,
                                                         @Param("featureCode") String featureCode);

    @Query("SELECT e FROM Entitlement e WHERE e.tenant.id = :tenantId AND e.granted = true AND (e.expiresAt IS NULL OR e.expiresAt > CURRENT_TIMESTAMP)")
    List<Entitlement> findActiveByTenantId(@Param("tenantId") UUID tenantId);
}