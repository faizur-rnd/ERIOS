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
public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {

    Optional<Subscription> findByTenantId(UUID tenantId);

    List<Subscription> findByTenantIdAndStatusIn(UUID tenantId, List<Subscription.SubscriptionStatus> statuses);

    List<Subscription> findByStatus(Subscription.SubscriptionStatus status);

    List<Subscription> findByCurrentPeriodEndBefore(Instant now);

    List<Subscription> findByStatusAndGracePeriodEndsAtBefore(Subscription.SubscriptionStatus status, Instant cutoff);

    Optional<Subscription> findByExternalSubscriptionId(String externalSubscriptionId);

    @Query("SELECT s FROM Subscription s WHERE s.tenantId = :tenantId ORDER BY s.createdAt DESC")
    List<Subscription> findByTenantIdOrderByCreatedAtDesc(@Param("tenantId") UUID tenantId);

    boolean existsByTenantIdAndStatusIn(UUID tenantId, List<Subscription.SubscriptionStatus> statuses);
}