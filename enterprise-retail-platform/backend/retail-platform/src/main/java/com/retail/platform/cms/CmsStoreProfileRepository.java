package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CmsStoreProfileRepository extends JpaRepository<CmsStoreProfile, UUID> {
    List<CmsStoreProfile> findByPublishingStatusOrderByDisplayOrderAsc(PublishingStatus status);
    Optional<CmsStoreProfile> findBySlugAndPublishingStatus(String slug, PublishingStatus status);
    Optional<CmsStoreProfile> findBySlug(String slug);
}
