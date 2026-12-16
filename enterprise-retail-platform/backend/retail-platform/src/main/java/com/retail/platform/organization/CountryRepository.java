package com.retail.platform.organization;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CountryRepository extends JpaRepository<Country, UUID> {

    Optional<Country> findByTenantIdAndCode(UUID tenantId, String code);

    Optional<Country> findByCode(String code);

    @Query("SELECT c FROM Country c WHERE c.tenant.id = :tenantId AND c.isActive = true ORDER BY c.displayOrder, c.name")
    List<Country> findActiveByTenantId(@Param("tenantId") UUID tenantId);

    @Query("SELECT c FROM Country c WHERE c.isActive = true ORDER BY c.displayOrder, c.name")
    List<Country> findByActiveTrue();

    boolean existsByTenantIdAndCode(UUID tenantId, String code);
}