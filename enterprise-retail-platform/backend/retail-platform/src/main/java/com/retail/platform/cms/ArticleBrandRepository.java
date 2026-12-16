package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ArticleBrandRepository extends JpaRepository<ArticleBrand, ArticleBrand.ArticleBrandId> {
    List<ArticleBrand> findByBrandId(UUID brandId);
    List<ArticleBrand> findByArticleId(UUID articleId);
    void deleteByArticleId(UUID articleId);
}
