package com.retail.platform.security;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AccessReviewDecisionRepository extends JpaRepository<AccessReviewDecision, UUID> {

    List<AccessReviewDecision> findByReviewId(UUID reviewId);

    Optional<AccessReviewDecision> findByReviewIdAndUserIdAndRoleId(UUID reviewId, UUID userId, UUID roleId);

    List<AccessReviewDecision> findByReviewIdAndDecision(UUID reviewId, AccessReviewDecision.Decision decision);
}