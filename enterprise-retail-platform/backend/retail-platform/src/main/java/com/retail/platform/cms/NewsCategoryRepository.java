package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface NewsCategoryRepository extends JpaRepository<NewsCategory, UUID> {
    Optional<NewsCategory> findBySlug(String slug);
}
