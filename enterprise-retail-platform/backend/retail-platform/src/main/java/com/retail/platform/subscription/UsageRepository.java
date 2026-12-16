package com.retail.platform.subscription;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UsageRepository extends JpaRepository<Usage, UUID> {

    List<Usage> findByTenantId(UUID tenantId);

    @Query("SELECT u FROM Usage u WHERE u.tenant.id = :tenantId AND u.quotaCode = :quotaCode AND u.periodStart = :periodStart")
    Optional<Usage> findByTenantIdAndQuotaCodeAndPeriodStart(
        @Param("tenantId") UUID tenantId,
        @Param("quotaCode") String quotaCode,
        @Param("periodStart") Instant periodStart);

    @Query("SELECT COALESCE(SUM(u.quantity), 0) FROM Usage u WHERE u.tenant.id = :tenantId AND u.quotaCode = :quotaCode AND u.periodStart >= :periodStart AND u.periodEnd <= :periodEnd")
    Long getUsageSum(@Param("tenantId") UUID tenantId,
                     @Param("quotaCode") String quotaCode,
                     @Param("periodStart") Instant periodStart,
                     @Param("periodEnd") Instant periodEnd);

    @Query("SELECT u FROM Usage u WHERE u.tenant.id = :tenantId AND u.quotaCode = :quotaCode AND u.periodStart >= :periodStart AND u.periodEnd <= :periodEnd")
    List<Usage> findByTenantIdAndQuotaCodeAndPeriod(
        @Param("tenantId") UUID tenantId,
        @Param("quotaCode") String quotaCode,
        @Param("periodStart") Instant periodStart,
        @Param("periodEnd") Instant periodEnd);
}