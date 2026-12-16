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
public class CmsPageService {

    private final CorporatePageRepository pageRepository;
    private final PageSectionRepository sectionRepository;
    private final PublishingService publishingService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public List<CorporatePage> listAll() {
        return pageRepository.findAllByOrderByUpdatedAtDesc();
    }

    public Optional<CorporatePage> findById(UUID id) {
        return pageRepository.findById(id);
    }

    public List<PageSection> listSections(UUID pageId) {
        return sectionRepository.findByPageIdOrderByDisplayOrderAsc(pageId);
    }

    @Transactional
    public CorporatePage createPage(CorporatePage payload, Authentication auth) {
        payload.setPublishingStatus(PublishingStatus.DRAFT);
        CorporatePage saved = pageRepository.save(payload);
        saveRevision(saved, "Created page", auth);
        auditService.log(auth, "CREATE_PAGE", "CORPORATE_PAGE", saved.getId(), Map.of("slug", saved.getSlug()));
        return saved;
    }

    @Transactional
    public CorporatePage updatePage(UUID id, CorporatePage payload, Authentication auth) {
        CorporatePage existing = pageRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Page not found: " + id));
        existing.setSlug(payload.getSlug());
        existing.setPageType(payload.getPageType());
        existing.setTitleEn(payload.getTitleEn());
        existing.setTitleAr(payload.getTitleAr());
        existing.setSubtitleEn(payload.getSubtitleEn());
        existing.setSubtitleAr(payload.getSubtitleAr());
        existing.setSeoTitleEn(payload.getSeoTitleEn());
        existing.setSeoTitleAr(payload.getSeoTitleAr());
        existing.setSeoDescriptionEn(payload.getSeoDescriptionEn());
        existing.setSeoDescriptionAr(payload.getSeoDescriptionAr());
        existing.setCanonicalUrl(payload.getCanonicalUrl());
        existing.setOgImageUrl(payload.getOgImageUrl());
        existing.setIsIndexable(payload.getIsIndexable());
        if (payload.getIsEnabled() != null) {
            existing.setIsEnabled(payload.getIsEnabled());
        }
        if (payload.getAllowedSectionTypes() != null) {
            existing.setAllowedSectionTypes(payload.getAllowedSectionTypes());
        }
        if (payload.getTranslationStatusAr() != null) {
            existing.setTranslationStatusAr(payload.getTranslationStatusAr());
        }
        CorporatePage saved = pageRepository.save(existing);
        saveRevision(saved, "Updated page", auth);
        auditService.log(auth, "UPDATE_PAGE", "CORPORATE_PAGE", saved.getId(), Map.of("slug", saved.getSlug()));
        return saved;
    }

    @Transactional
    public void deletePage(UUID id, Authentication auth) {
        CorporatePage existing = pageRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Page not found: " + id));
        pageRepository.delete(existing);
        auditService.log(auth, "DELETE_PAGE", "CORPORATE_PAGE", id, Map.of("slug", existing.getSlug()));
    }

    @Transactional
    public PageSection addSection(UUID pageId, PageSection section, Authentication auth) {
        CorporatePage page = pageRepository.findById(pageId)
            .orElseThrow(() -> new NoSuchElementException("Page not found: " + pageId));
        List<String> allowed = page.getAllowedSectionTypes();
        if (allowed != null && !allowed.isEmpty() && !allowed.contains(section.getSectionType())) {
            throw new IllegalArgumentException(
                "Section type '" + section.getSectionType() + "' is not allowed on page '" + page.getSlug() + "'");
        }
        section.setPageId(pageId);
        if (section.getDisplayOrder() == null) {
            int nextOrder = sectionRepository.findByPageIdOrderByDisplayOrderAsc(pageId).size();
            section.setDisplayOrder(nextOrder);
        }
        PageSection saved = sectionRepository.save(section);
        auditService.log(auth, "ADD_PAGE_SECTION", "PAGE_SECTION", saved.getId(),
            Map.of("pageId", pageId.toString(), "sectionKey", saved.getSectionKey()));
        return saved;
    }

    @Transactional
    public PageSection updateSection(UUID pageId, UUID sectionId, PageSection payload, Authentication auth) {
        PageSection existing = sectionRepository.findById(sectionId)
            .filter(s -> s.getPageId().equals(pageId))
            .orElseThrow(() -> new NoSuchElementException("Section not found: " + sectionId));
        existing.setSectionKey(payload.getSectionKey());
        existing.setSectionType(payload.getSectionType());
        if (payload.getDisplayOrder() != null) existing.setDisplayOrder(payload.getDisplayOrder());
        if (payload.getIsVisible() != null) existing.setIsVisible(payload.getIsVisible());
        if (payload.getIsLocked() != null) existing.setIsLocked(payload.getIsLocked());
        if (payload.getSchemaVersion() != null) existing.setSchemaVersion(payload.getSchemaVersion());
        if (payload.getPayloadEn() != null) existing.setPayloadEn(payload.getPayloadEn());
        if (payload.getPayloadAr() != null) existing.setPayloadAr(payload.getPayloadAr());
        PageSection saved = sectionRepository.save(existing);
        auditService.log(auth, "UPDATE_PAGE_SECTION", "PAGE_SECTION", saved.getId(),
            Map.of("pageId", pageId.toString(), "sectionKey", saved.getSectionKey()));
        return saved;
    }

    @Transactional
    public void deleteSection(UUID pageId, UUID sectionId, Authentication auth) {
        PageSection existing = sectionRepository.findById(sectionId)
            .filter(s -> s.getPageId().equals(pageId))
            .orElseThrow(() -> new NoSuchElementException("Section not found: " + sectionId));
        if (Boolean.TRUE.equals(existing.getIsLocked())) {
            throw new IllegalStateException("Locked section '" + existing.getSectionKey() + "' cannot be deleted");
        }
        sectionRepository.delete(existing);
        auditService.log(auth, "DELETE_PAGE_SECTION", "PAGE_SECTION", sectionId, Map.of("pageId", pageId.toString()));
    }

    @Transactional
    public List<PageSection> reorderSections(UUID pageId, List<UUID> orderedSectionIds, Authentication auth) {
        List<PageSection> sections = sectionRepository.findByPageIdOrderByDisplayOrderAsc(pageId);
        Map<UUID, PageSection> byId = new HashMap<>();
        for (PageSection s : sections) {
            byId.put(s.getId(), s);
        }
        int order = 0;
        for (UUID sid : orderedSectionIds) {
            PageSection sec = byId.get(sid);
            if (sec != null) {
                sec.setDisplayOrder(order++);
                sectionRepository.save(sec);
            }
        }
        auditService.log(auth, "REORDER_PAGE_SECTIONS", "CORPORATE_PAGE", pageId, Map.of("count", orderedSectionIds.size()));
        return sectionRepository.findByPageIdOrderByDisplayOrderAsc(pageId);
    }

    @Transactional
    public PageSection duplicateSection(UUID pageId, UUID sectionId, Authentication auth) {
        PageSection source = sectionRepository.findById(sectionId)
            .filter(s -> s.getPageId().equals(pageId))
            .orElseThrow(() -> new NoSuchElementException("Section not found: " + sectionId));
        PageSection copy = new PageSection();
        copy.setPageId(pageId);
        copy.setSectionKey(source.getSectionKey() + "-copy-" + (System.currentTimeMillis() % 10000));
        copy.setSectionType(source.getSectionType());
        copy.setDisplayOrder(sectionRepository.findByPageIdOrderByDisplayOrderAsc(pageId).size());
        copy.setIsVisible(source.getIsVisible());
        copy.setSchemaVersion(source.getSchemaVersion());
        copy.setPayloadEn(new HashMap<>(source.getPayloadEn()));
        copy.setPayloadAr(new HashMap<>(source.getPayloadAr()));
        PageSection saved = sectionRepository.save(copy);
        auditService.log(auth, "DUPLICATE_PAGE_SECTION", "PAGE_SECTION", saved.getId(), Map.of("sourceId", sectionId.toString()));
        return saved;
    }

    @Transactional
    public CorporatePage transitionStatus(UUID id, PublishingStatus target, Instant scheduledAt, String comment, Authentication auth) {
        CorporatePage page = pageRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Page not found: " + id));
        PublishingStatus from = page.getPublishingStatus();
        publishingService.validateTransition(from, target, auth);
        page.setPublishingStatus(target);
        if (target == PublishingStatus.PUBLISHED) {
            page.setPublishedAt(Instant.now());
        } else if (target == PublishingStatus.SCHEDULED) {
            if (scheduledAt == null || !scheduledAt.isAfter(Instant.now())) {
                throw new IllegalArgumentException("scheduledAt must be a future timestamp");
            }
            page.setScheduledAt(scheduledAt);
        }
        CorporatePage saved = pageRepository.save(page);
        publishingService.recordTransition("CORPORATE_PAGE", saved.getId(), from, target, comment, auth);
        saveRevision(saved, "Transition to " + target, auth);
        return saved;
    }

    @SuppressWarnings("unchecked")
    private void saveRevision(CorporatePage page, String note, Authentication auth) {
        Map<String, Object> snapshot = objectMapper.convertValue(page, Map.class);
        publishingService.createRevision("CORPORATE_PAGE", page.getId(), snapshot, note, auth);
    }
}
