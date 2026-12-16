package com.retail.platform.integrations;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface WebhookSubscriptionRepository extends JpaRepository<WebhookSubscription, UUID> {

    Page<WebhookSubscription> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);

    Optional<WebhookSubscription> findByIdAndTenantId(UUID id, UUID tenantId);

    long countByTenantIdAndIsActiveTrue(UUID tenantId);
}
