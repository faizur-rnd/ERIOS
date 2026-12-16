package com.retail.platform.subscription;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface QuotaRepository extends JpaRepository<Quota, UUID> {

    List<Quota> findByTenantId(UUID tenantId);

    Optional<Quota> findByTenantIdAndQuotaCode(@Param("tenantId") UUID tenantId,
                                                  @Param("quotaCode") String quotaCode);
}