package com.retail.platform.organization;

import com.retail.platform.tenancy.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LegalEntityRepository extends JpaRepository<LegalEntity, UUID> {

    Optional<LegalEntity> findByTenantAndCode(Tenant tenant, String code);

    Optional<LegalEntity> findByTenantIdAndCode(UUID tenantId, String code);

    @Query("SELECT le FROM LegalEntity le WHERE le.tenant.id = :tenantId AND le.isActive = true ORDER BY le.legalName")
    List<LegalEntity> findActiveByTenantId(@Param("tenantId") UUID tenantId);

    @Query("SELECT le FROM LegalEntity le WHERE le.country.id = :countryId AND le.isActive = true ORDER BY le.legalName")
    List<LegalEntity> findActiveByCountryId(@Param("countryId") UUID countryId);

    @Query("SELECT le FROM LegalEntity le WHERE le.tenant.id = :tenantId AND ((:status = 'ACTIVE' AND le.isActive = true) OR (:status <> 'ACTIVE' AND le.isActive = false))")
    List<LegalEntity> findByTenantIdAndStatus(@Param("tenantId") UUID tenantId, @Param("status") String status);

    boolean existsByTenantIdAndCode(UUID tenantId, String code);
}