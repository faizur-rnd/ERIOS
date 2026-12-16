package com.retail.platform.cms.service;

import com.retail.platform.cms.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class TranslationService {

    private final BusinessDivisionRepository businessRepository;
    private final CmsBrandRepository brandRepository;
    private final CorporatePageRepository pageRepository;
    private final NewsArticleRepository newsRepository;
    private final AuditService auditService;

    public List<Map<String, Object>> getTranslationOverview() {
        List<Map<String, Object>> items = new ArrayList<>();

        for (CorporatePage p : pageRepository.findAll()) {
            items.add(Map.of(
                "entityType", "CORPORATE_PAGE",
                "entityId", p.getId(),
                "slug", p.getSlug(),
                "titleEn", p.getTitleEn(),
                "titleAr", p.getTitleAr() != null ? p.getTitleAr() : "",
                "translationStatusAr", p.getTranslationStatusAr().name(),
                "publishingStatus", p.getPublishingStatus().name()
            ));
        }
        for (BusinessDivision b : businessRepository.findAll()) {
            items.add(Map.of(
                "entityType", "BUSINESS_DIVISION",
                "entityId", b.getId(),
                "slug", b.getSlug(),
                "titleEn", b.getNameEn(),
                "titleAr", b.getNameAr() != null ? b.getNameAr() : "",
                "translationStatusAr", b.getTranslationStatusAr().name(),
                "publishingStatus", b.getPublishingStatus().name()
            ));
        }
        for (CmsBrand br : brandRepository.findAll()) {
            items.add(Map.of(
                "entityType", "CMS_BRAND",
                "entityId", br.getId(),
                "slug", br.getSlug(),
                "titleEn", br.getNameEn(),
                "titleAr", br.getNameAr() != null ? br.getNameAr() : "",
                "translationStatusAr", br.getTranslationStatusAr().name(),
                "publishingStatus", br.getPublishingStatus().name()
            ));
        }
        for (NewsArticle n : newsRepository.findAll()) {
            items.add(Map.of(
                "entityType", "NEWS_ARTICLE",
                "entityId", n.getId(),
                "slug", n.getSlug(),
                "titleEn", n.getTitleEn(),
                "titleAr", n.getTitleAr() != null ? n.getTitleAr() : "",
                "translationStatusAr", n.getTranslationStatusAr().name(),
                "publishingStatus", n.getPublishingStatus().name()
            ));
        }
        return items;
    }

    @Transactional
    public Map<String, Object> updateTranslationStatus(
            String entityType, UUID entityId, TranslationStatus status, Authentication auth) {
        switch (entityType.toUpperCase()) {
            case "CORPORATE_PAGE" -> {
                CorporatePage p = pageRepository.findById(entityId).orElseThrow();
                p.setTranslationStatusAr(status);
                pageRepository.save(p);
            }
            case "BUSINESS_DIVISION" -> {
                BusinessDivision b = businessRepository.findById(entityId).orElseThrow();
                b.setTranslationStatusAr(status);
                businessRepository.save(b);
            }
            case "CMS_BRAND" -> {
                CmsBrand br = brandRepository.findById(entityId).orElseThrow();
                br.setTranslationStatusAr(status);
                brandRepository.save(br);
            }
            case "NEWS_ARTICLE" -> {
                NewsArticle n = newsRepository.findById(entityId).orElseThrow();
                n.setTranslationStatusAr(status);
                newsRepository.save(n);
            }
            default -> throw new IllegalArgumentException("Unsupported entityType for translation: " + entityType);
        }
        auditService.log(auth, "UPDATE_TRANSLATION_STATUS", entityType, entityId, Map.of("status", status.name()));
        return Map.of("entityType", entityType, "entityId", entityId, "translationStatusAr", status.name());
    }
}
