package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface BusinessLocationRepository extends JpaRepository<BusinessLocation, UUID> {
    List<BusinessLocation> findByBusinessId(UUID businessId);
    List<BusinessLocation> findByPublishingStatus(PublishingStatus status);
    List<BusinessLocation> findByBusinessIdAndPublishingStatus(UUID businessId, PublishingStatus status);
    List<BusinessLocation> findByCountryCodeAndPublishingStatus(String countryCode, PublishingStatus status);
}
