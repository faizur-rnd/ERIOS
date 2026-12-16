package com.retail.platform.featureflags;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TenantFeatureFlagRepository extends JpaRepository<TenantFeatureFlag, UUID> {

    @Query("SELECT tff FROM TenantFeatureFlag tff JOIN FETCH tff.flag WHERE tff.tenant.id = :tenantId")
    List<TenantFeatureFlag> findAllByTenantIdWithFlag(@Param("tenantId") UUID tenantId);

    Optional<TenantFeatureFlag> findByTenantIdAndFlagId(UUID tenantId, UUID flagId);

    void deleteByTenantIdAndFlagId(UUID tenantId, UUID flagId);
}
