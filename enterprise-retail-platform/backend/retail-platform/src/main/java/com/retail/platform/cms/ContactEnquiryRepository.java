package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ContactEnquiryRepository extends JpaRepository<ContactEnquiry, UUID> {
    List<ContactEnquiry> findAllByOrderByCreatedAtDesc();
    long countByStatus(String status);
}
