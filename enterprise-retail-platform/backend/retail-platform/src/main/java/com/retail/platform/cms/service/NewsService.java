package com.retail.platform.cms.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.platform.cms.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class NewsService {

    private final NewsArticleRepository newsRepository;
    private final ArticleBusinessRepository articleBusinessRepository;
    private final ArticleBrandRepository articleBrandRepository;
    private final PublishingService publishingService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public List<NewsArticle> listAll() {
        return newsRepository.findAllByOrderByUpdatedAtDesc();
    }

    @Transactional
    public NewsArticle create(NewsArticle payload, Authentication auth) {
        payload.setPublishingStatus(PublishingStatus.DRAFT);
        NewsArticle saved = newsRepository.save(payload);
        saveRevision(saved, "Created news article", auth);
        auditService.log(auth, "CREATE_NEWS", "NEWS_ARTICLE", saved.getId(), Map.of("slug", saved.getSlug()));
        return saved;
    }

    @Transactional
    public NewsArticle update(UUID id, NewsArticle payload, Authentication auth) {
        NewsArticle existing = newsRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("News article not found: " + id));
        existing.setSlug(payload.getSlug());
        existing.setCategoryId(payload.getCategoryId());
        existing.setTitleEn(payload.getTitleEn());
        existing.setTitleAr(payload.getTitleAr());
        existing.setSummaryEn(payload.getSummaryEn());
        existing.setSummaryAr(payload.getSummaryAr());
        existing.setContentEn(payload.getContentEn());
        existing.setContentAr(payload.getContentAr());
        existing.setAuthorName(payload.getAuthorName());
        existing.setFeaturedImageUrl(payload.getFeaturedImageUrl());
        if (payload.getIsFeatured() != null) existing.setIsFeatured(payload.getIsFeatured());
        if (payload.getLanguageCode() != null) existing.setLanguageCode(payload.getLanguageCode());
        existing.setSeoTitleEn(payload.getSeoTitleEn());
        existing.setSeoTitleAr(payload.getSeoTitleAr());
        existing.setSeoDescriptionEn(payload.getSeoDescriptionEn());
        existing.setSeoDescriptionAr(payload.getSeoDescriptionAr());
        if (payload.getTranslationStatusAr() != null) existing.setTranslationStatusAr(payload.getTranslationStatusAr());
        NewsArticle saved = newsRepository.save(existing);
        saveRevision(saved, "Updated news article", auth);
        auditService.log(auth, "UPDATE_NEWS", "NEWS_ARTICLE", saved.getId(), Map.of("slug", saved.getSlug()));
        return saved;
    }

    @Transactional
    public void delete(UUID id, Authentication auth) {
        NewsArticle existing = newsRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("News article not found: " + id));
        newsRepository.delete(existing);
        auditService.log(auth, "DELETE_NEWS", "NEWS_ARTICLE", id, Map.of("slug", existing.getSlug()));
    }

    @Transactional
    public NewsArticle transitionStatus(UUID id, PublishingStatus target, Instant scheduledAt, String comment, Authentication auth) {
        NewsArticle article = newsRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("News article not found: " + id));
        PublishingStatus from = article.getPublishingStatus();
        publishingService.validateTransition(from, target, auth);
        article.setPublishingStatus(target);
        if (target == PublishingStatus.PUBLISHED) {
            article.setPublishedAt(Instant.now());
        } else if (target == PublishingStatus.SCHEDULED) {
            if (scheduledAt == null || !scheduledAt.isAfter(Instant.now())) {
                throw new IllegalArgumentException("scheduledAt must be a future timestamp");
            }
            article.setScheduledAt(scheduledAt);
        }
        NewsArticle saved = newsRepository.save(article);
        publishingService.recordTransition("NEWS_ARTICLE", saved.getId(), from, target, comment, auth);
        saveRevision(saved, "Transition to " + target, auth);
        return saved;
    }

    @Transactional
    public void setAssociations(UUID articleId, List<UUID> businessIds, List<UUID> brandIds, Authentication auth) {
        if (businessIds != null) {
            articleBusinessRepository.deleteByArticleId(articleId);
            for (UUID bizId : businessIds) {
                ArticleBusiness ab = new ArticleBusiness();
                ab.setArticleId(articleId);
                ab.setBusinessId(bizId);
                articleBusinessRepository.save(ab);
            }
        }
        if (brandIds != null) {
            articleBrandRepository.deleteByArticleId(articleId);
            for (UUID brandId : brandIds) {
                ArticleBrand ab = new ArticleBrand();
                ab.setArticleId(articleId);
                ab.setBrandId(brandId);
                articleBrandRepository.save(ab);
            }
        }
        auditService.log(auth, "UPDATE_NEWS_ASSOCIATIONS", "NEWS_ARTICLE", articleId, Map.of());
    }

    @SuppressWarnings("unchecked")
    private void saveRevision(NewsArticle article, String note, Authentication auth) {
        Map<String, Object> snapshot = objectMapper.convertValue(article, Map.class);
        publishingService.createRevision("NEWS_ARTICLE", article.getId(), snapshot, note, auth);
    }
}
