package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface GovernanceDocumentRepository extends JpaRepository<GovernanceDocument, UUID> {
    List<GovernanceDocument> findByPublishingStatusAndAccessLevelOrderByPublishedAtDesc(PublishingStatus status, String accessLevel);
}
