package com.retail.platform.security;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AccessReviewRepository extends JpaRepository<AccessReview, UUID> {

    Page<AccessReview> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);

    Optional<AccessReview> findByIdAndTenantId(UUID id, UUID tenantId);

    List<AccessReview> findByTenantIdAndStatus(UUID tenantId, AccessReview.ReviewStatus status);

    List<AccessReview> findByTenantIdAndDueDateBefore(UUID tenantId, java.time.Instant now);

    long countByTenantIdAndStatus(UUID tenantId, AccessReview.ReviewStatus status);
}