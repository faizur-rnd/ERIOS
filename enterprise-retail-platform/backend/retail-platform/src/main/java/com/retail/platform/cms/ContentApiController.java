package com.retail.platform.cms;

import com.retail.platform.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/content")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Content API", description = "Frontend content API facade")
public class ContentApiController {

    private final CorporatePageRepository pageRepository;
    private final PageSectionRepository sectionRepository;
    private final com.retail.platform.cms.service.CmsEventService cmsEventService;

    @GetMapping("/pages/{slug}")
    @Operation(summary = "Get published corporate page and visible sections")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPage(
            @PathVariable String slug,
            @RequestParam(defaultValue = "en") String locale) {
        return pageRepository.findBySlugAndPublishingStatus(slug, PublishingStatus.PUBLISHED)
            .filter(page -> !Boolean.FALSE.equals(page.getIsEnabled()))
            .map(page -> {
                List<PageSection> sections = sectionRepository.findByPageIdAndIsVisibleTrueOrderByDisplayOrderAsc(page.getId());
                List<Map<String, Object>> mappedSections = sections.stream()
                    .map(s -> mapToContentSection(s, locale))
                    .toList();
                return ResponseEntity.ok(ApiResponse.success(Map.of(
                    "id", page.getId().toString(),
                    "slug", page.getSlug(),
                    "title", "ar".equalsIgnoreCase(locale) && page.getTitleAr() != null ? page.getTitleAr() : page.getTitleEn(),
                    "description", "ar".equalsIgnoreCase(locale) && page.getSeoDescriptionAr() != null ? page.getSeoDescriptionAr() : (page.getSeoDescriptionEn() != null ? page.getSeoDescriptionEn() : ""),
                    "sections", mappedSections,
                    "version", 1,
                    "updatedAt", page.getUpdatedAt() != null ? page.getUpdatedAt().toString() : java.time.Instant.now().toString()
                )));
            })
            .orElseGet(() -> {
                return ResponseEntity.ok(ApiResponse.success(Map.of(
                    "id", UUID.randomUUID().toString(),
                    "slug", slug,
                    "title", slug.substring(0, 1).toUpperCase() + slug.substring(1),
                    "description", "Enterprise corporate page",
                    "sections", List.of(),
                    "version", 1,
                    "updatedAt", java.time.Instant.now().toString()
                )));
            });
    }

    @GetMapping("/pages/{pageId}/sections/{sectionId}")
    @Operation(summary = "Get specific page section")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSection(
            @PathVariable UUID pageId,
            @PathVariable UUID sectionId,
            @RequestParam(defaultValue = "en") String locale) {
        return sectionRepository.findById(sectionId)
            .filter(s -> s.getPageId().equals(pageId))
            .map(s -> ResponseEntity.ok(ApiResponse.success(mapToContentSection(s, locale))))
            .orElse(ResponseEntity.notFound().build());
    }

    private Map<String, Object> mapToContentSection(PageSection s, String locale) {
        Map<String, Object> payload = "ar".equalsIgnoreCase(locale) && s.getPayloadAr() != null && !s.getPayloadAr().isEmpty()
            ? s.getPayloadAr()
            : s.getPayloadEn();

        String kind = mapSectionTypeToKind(s.getSectionType());

        java.util.Map<String, Object> map = new java.util.HashMap<>();
        map.put("id", s.getId().toString());
        map.put("pageId", s.getPageId().toString());
        map.put("kind", kind);
        map.put("title", payload != null ? payload.getOrDefault("title", "") : "");
        map.put("body", payload != null ? payload.getOrDefault("body", "") : "");
        map.put("ctaLabel", payload != null ? payload.getOrDefault("ctaLabel", "") : "");
        map.put("ctaHref", payload != null ? payload.getOrDefault("ctaHref", "") : "");
        map.put("items", payload != null ? payload.getOrDefault("items", java.util.List.of()) : java.util.List.of());
        map.put("locale", locale);
        map.put("version", s.getSchemaVersion() != null ? s.getSchemaVersion() : 1);
        map.put("updatedAt", s.getUpdatedAt() != null ? s.getUpdatedAt().toString() : java.time.Instant.now().toString());
        map.put("isPublished", true);
        map.put("displayOrder", s.getDisplayOrder() != null ? s.getDisplayOrder() : 0);
        map.put("config", payload);

        return map;
    }

    private String mapSectionTypeToKind(String sectionType) {
        if (sectionType == null) return "text";
        switch (sectionType.toUpperCase()) {
            case "HERO":
            case "HERO_SLIDER":
                return "hero";
            case "FEATURE_GRID":
            case "BUSINESS_CARDS":
            case "BRAND_CARDS":
            case "GALLERY":
                return "cards";
            case "CTA":
                return "cta";
            case "STATISTICS":
                return "stats";
            case "RICH_TEXT":
            case "IMAGE_TEXT":
            default:
                return "text";
        }
    }

    @GetMapping(value = "/stream", produces = org.springframework.http.MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Stream content updates")
    public SseEmitter stream() {
        return cmsEventService.subscribe();
    }
}
