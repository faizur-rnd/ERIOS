package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CorporatePageRepository extends JpaRepository<CorporatePage, UUID> {
    Optional<CorporatePage> findBySlugAndPublishingStatus(String slug, PublishingStatus status);
    Optional<CorporatePage> findBySlug(String slug);
    List<CorporatePage> findAllByOrderByUpdatedAtDesc();
    List<CorporatePage> findByPublishingStatus(PublishingStatus status);
    List<CorporatePage> findByPublishingStatusAndScheduledAtLessThanEqual(PublishingStatus status, Instant now);
    long countByPublishingStatus(PublishingStatus status);
}
