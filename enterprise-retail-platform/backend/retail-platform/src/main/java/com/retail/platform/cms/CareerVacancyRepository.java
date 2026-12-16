package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CareerVacancyRepository extends JpaRepository<CareerVacancy, UUID> {
    List<CareerVacancy> findByPublishingStatusOrderByPublishedAtDesc(PublishingStatus status);
    Optional<CareerVacancy> findBySlugAndPublishingStatus(String slug, PublishingStatus status);
    long countByPublishingStatus(PublishingStatus status);
}
