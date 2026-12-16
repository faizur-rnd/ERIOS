package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ArticleBusinessRepository extends JpaRepository<ArticleBusiness, ArticleBusiness.ArticleBusinessId> {
    List<ArticleBusiness> findByBusinessId(UUID businessId);
    List<ArticleBusiness> findByArticleId(UUID articleId);
    void deleteByArticleId(UUID articleId);
}
