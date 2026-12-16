package com.retail.platform.security;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AccessReviewReviewerRepository extends JpaRepository<AccessReviewReviewer, UUID> {

    List<AccessReviewReviewer> findByReviewId(UUID reviewId);

    List<AccessReviewReviewer> findByUserId(UUID userId);
}