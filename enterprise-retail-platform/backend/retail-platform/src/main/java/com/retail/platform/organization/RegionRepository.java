package com.retail.platform.organization;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RegionRepository extends JpaRepository<Region, UUID> {
    Optional<Region> findByCode(String code);

    Optional<Region> findByTenantIdAndCode(UUID tenantId, String code);

    @Query("SELECT r FROM Region r WHERE r.isActive = true")
    List<Region> findByActiveTrue();

    List<Region> findByTenantIdAndIsActiveTrue(UUID tenantId);
}
