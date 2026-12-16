package com.retail.platform.cms.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.platform.cms.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class BrandService {

    private final CmsBrandRepository brandRepository;
    private final PublishingService publishingService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public List<CmsBrand> listForAdmin(Authentication auth) {
        if (isGlobalCmsUser(auth)) {
            return brandRepository.findAll();
        }
        UUID userId = parseUserId(auth);
        return userId != null ? brandRepository.findByAssignedManagerId(userId) : List.of();
    }

    public CmsBrand getForAdmin(UUID id, Authentication auth) {
        CmsBrand brand = brandRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Brand not found: " + id));
        assertCanManage(brand, auth);
        return brand;
    }

    @Transactional
    public CmsBrand create(CmsBrand payload, Authentication auth) {
        payload.setPublishingStatus(PublishingStatus.DRAFT);
        if (!isGlobalCmsUser(auth)) {
            payload.setAssignedManagerId(parseUserId(auth));
        }
        CmsBrand saved = brandRepository.save(payload);
        saveRevision(saved, "Created brand", auth);
        auditService.log(auth, "CREATE_BRAND", "CMS_BRAND", saved.getId(), Map.of("slug", saved.getSlug()));
        return saved;
    }

    @Transactional
    public CmsBrand update(UUID id, CmsBrand payload, Authentication auth) {
        CmsBrand existing = getForAdmin(id, auth);
        existing.setSlug(payload.getSlug());
        existing.setCategoryId(payload.getCategoryId());
        existing.setNameEn(payload.getNameEn());
        existing.setNameAr(payload.getNameAr());
        existing.setShortDescEn(payload.getShortDescEn());
        existing.setShortDescAr(payload.getShortDescAr());
        existing.setDescriptionEn(payload.getDescriptionEn());
        existing.setDescriptionAr(payload.getDescriptionAr());
        existing.setLogoUrl(payload.getLogoUrl());
        existing.setCoverUrl(payload.getCoverUrl());
        existing.setWebsiteUrl(payload.getWebsiteUrl());
        existing.setSeoTitleEn(payload.getSeoTitleEn());
        existing.setSeoTitleAr(payload.getSeoTitleAr());
        existing.setSeoDescriptionEn(payload.getSeoDescriptionEn());
        existing.setSeoDescriptionAr(payload.getSeoDescriptionAr());
        if (payload.getDisplayOrder() != null) existing.setDisplayOrder(payload.getDisplayOrder());
        if (payload.getTranslationStatusAr() != null) existing.setTranslationStatusAr(payload.getTranslationStatusAr());
        if (isGlobalCmsUser(auth) && payload.getAssignedManagerId() != null) {
            existing.setAssignedManagerId(payload.getAssignedManagerId());
        }
        CmsBrand saved = brandRepository.save(existing);
        saveRevision(saved, "Updated brand", auth);
        auditService.log(auth, "UPDATE_BRAND", "CMS_BRAND", saved.getId(), Map.of("slug", saved.getSlug()));
        return saved;
    }

    @Transactional
    public void delete(UUID id, Authentication auth) {
        CmsBrand existing = brandRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Brand not found: " + id));
        brandRepository.delete(existing);
        auditService.log(auth, "DELETE_BRAND", "CMS_BRAND", id, Map.of("slug", existing.getSlug()));
    }

    @Transactional
    public CmsBrand transitionStatus(UUID id, PublishingStatus target, Instant scheduledAt, String comment, Authentication auth) {
        CmsBrand brand = brandRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Brand not found: " + id));
        PublishingStatus from = brand.getPublishingStatus();
        publishingService.validateTransition(from, target, auth);
        brand.setPublishingStatus(target);
        if (target == PublishingStatus.PUBLISHED) {
            brand.setPublishedAt(Instant.now());
        } else if (target == PublishingStatus.SCHEDULED) {
            if (scheduledAt == null || !scheduledAt.isAfter(Instant.now())) {
                throw new IllegalArgumentException("scheduledAt must be a future timestamp");
            }
            brand.setScheduledAt(scheduledAt);
        }
        CmsBrand saved = brandRepository.save(brand);
        publishingService.recordTransition("CMS_BRAND", saved.getId(), from, target, comment, auth);
        saveRevision(saved, "Transition to " + target, auth);
        return saved;
    }

    private void assertCanManage(CmsBrand brand, Authentication auth) {
        if (isGlobalCmsUser(auth)) return;
        UUID userId = parseUserId(auth);
        if (userId == null || !userId.equals(brand.getAssignedManagerId())) {
            throw new AccessDeniedException("Not authorized to manage this brand");
        }
    }

    private boolean isGlobalCmsUser(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .anyMatch(r -> r.endsWith("CMS_ADMIN") || r.endsWith("CMS_EDITOR") || r.endsWith("CMS_REVIEWER")
                || r.endsWith("CMS_PUBLISHER") || r.endsWith("TENANT_ADMIN"));
    }

    private UUID parseUserId(Authentication auth) {
        if (auth == null || auth.getName() == null) return null;
        try {
            return UUID.fromString(auth.getName());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private void saveRevision(CmsBrand brand, String note, Authentication auth) {
        Map<String, Object> snapshot = objectMapper.convertValue(brand, Map.class);
        publishingService.createRevision("CMS_BRAND", brand.getId(), snapshot, note, auth);
    }
}
