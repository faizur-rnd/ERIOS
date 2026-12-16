package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface JobApplicationRepository extends JpaRepository<JobApplication, UUID> {
    List<JobApplication> findByVacancyIdOrderByCreatedAtDesc(UUID vacancyId);
    List<JobApplication> findAllByOrderByCreatedAtDesc();
}
