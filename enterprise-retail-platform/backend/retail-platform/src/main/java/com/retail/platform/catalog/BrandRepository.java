package com.retail.platform.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BrandRepository extends JpaRepository<Brand, UUID> {

    Optional<Brand> findByTenantIdAndCode(UUID tenantId, String code);

    @Query("SELECT b FROM Brand b WHERE b.tenant.id = :tenantId AND b.isActive = true ORDER BY b.name")
    List<Brand> findActiveByTenantId(@Param("tenantId") UUID tenantId);

    @Query("SELECT b FROM Brand b WHERE b.tenant.id = :tenantId AND b.legalEntity.id = :legalEntityId AND b.isActive = true ORDER BY b.name")
    List<Brand> findActiveByTenantIdAndLegalEntityId(@Param("tenantId") UUID tenantId, @Param("legalEntityId") UUID legalEntityId);

    boolean existsByTenantIdAndCode(UUID tenantId, String code);
}