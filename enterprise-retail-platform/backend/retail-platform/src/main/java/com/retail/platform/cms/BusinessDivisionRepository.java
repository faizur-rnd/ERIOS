package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BusinessDivisionRepository extends JpaRepository<BusinessDivision, UUID> {
    List<BusinessDivision> findByPublishingStatusOrderByDisplayOrderAsc(PublishingStatus status);
    List<BusinessDivision> findByCategoryIdAndPublishingStatusOrderByDisplayOrderAsc(UUID categoryId, PublishingStatus status);
    List<BusinessDivision> findByIdInAndPublishingStatus(Collection<UUID> ids, PublishingStatus status);
    Optional<BusinessDivision> findBySlugAndPublishingStatus(String slug, PublishingStatus status);
    Optional<BusinessDivision> findBySlug(String slug);
    Optional<BusinessDivision> findByIdAndAssignedManagerId(UUID id, UUID assignedManagerId);
    List<BusinessDivision> findByAssignedManagerId(UUID assignedManagerId);
    List<BusinessDivision> findByPublishingStatusAndScheduledAtLessThanEqual(PublishingStatus status, Instant now);
    long countByPublishingStatus(PublishingStatus status);
}
