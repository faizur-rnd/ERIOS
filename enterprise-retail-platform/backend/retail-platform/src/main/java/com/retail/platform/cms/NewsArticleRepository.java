package com.retail.platform.cms;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NewsArticleRepository extends JpaRepository<NewsArticle, UUID> {
    Page<NewsArticle> findByPublishingStatusOrderByPublishedAtDesc(PublishingStatus status, Pageable pageable);
    Page<NewsArticle> findByCategoryIdAndPublishingStatusOrderByPublishedAtDesc(UUID categoryId, PublishingStatus status, Pageable pageable);
    List<NewsArticle> findByIdInAndPublishingStatusOrderByPublishedAtDesc(Collection<UUID> ids, PublishingStatus status);
    List<NewsArticle> findByPublishingStatusAndScheduledAtLessThanEqual(PublishingStatus status, Instant now);
    List<NewsArticle> findAllByOrderByUpdatedAtDesc();
    Optional<NewsArticle> findBySlugAndPublishingStatus(String slug, PublishingStatus status);
    Optional<NewsArticle> findBySlug(String slug);
    long countByPublishingStatus(PublishingStatus status);
}
