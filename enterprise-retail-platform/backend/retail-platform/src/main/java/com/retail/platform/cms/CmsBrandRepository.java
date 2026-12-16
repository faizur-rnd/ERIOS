package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CmsBrandRepository extends JpaRepository<CmsBrand, UUID> {
    List<CmsBrand> findByPublishingStatusOrderByDisplayOrderAsc(PublishingStatus status);
    List<CmsBrand> findByCategoryIdAndPublishingStatusOrderByDisplayOrderAsc(UUID categoryId, PublishingStatus status);
    List<CmsBrand> findByIdInAndPublishingStatusOrderByDisplayOrderAsc(Collection<UUID> ids, PublishingStatus status);
    Optional<CmsBrand> findBySlugAndPublishingStatus(String slug, PublishingStatus status);
    Optional<CmsBrand> findBySlug(String slug);
    Optional<CmsBrand> findByIdAndAssignedManagerId(UUID id, UUID assignedManagerId);
    List<CmsBrand> findByAssignedManagerId(UUID assignedManagerId);
    List<CmsBrand> findByPublishingStatusAndScheduledAtLessThanEqual(PublishingStatus status, Instant now);
    long countByPublishingStatus(PublishingStatus status);
}
