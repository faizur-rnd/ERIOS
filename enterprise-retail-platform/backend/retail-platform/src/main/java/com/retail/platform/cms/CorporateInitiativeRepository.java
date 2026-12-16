package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface CorporateInitiativeRepository extends JpaRepository<CorporateInitiative, UUID> {
    List<CorporateInitiative> findByPublishingStatusOrderByPublishedAtDesc(PublishingStatus status);
}
