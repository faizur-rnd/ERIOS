package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BrandCategoryRepository extends JpaRepository<BrandCategory, UUID> {
    List<BrandCategory> findAllByOrderByDisplayOrderAsc();
    Optional<BrandCategory> findBySlug(String slug);
}
