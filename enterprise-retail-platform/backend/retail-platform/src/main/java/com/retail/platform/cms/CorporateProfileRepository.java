package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CorporateProfileRepository extends JpaRepository<CorporateProfile, UUID> {
    Optional<CorporateProfile> findFirstByOrderByUpdatedAtDesc();
    Optional<CorporateProfile> findFirstByPublishingStatusOrderByPublishedAtDesc(PublishingStatus status);
}
