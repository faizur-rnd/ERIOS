package com.retail.platform.cms;

import com.retail.platform.cms.service.*;
import com.retail.platform.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/cms/admin")
@RequiredArgsConstructor
@Tag(name = "Corporate CMS Admin API", description = "Authenticated CMS administration endpoints")
public class CmsAdminController {

    private final BusinessDivisionRepository businessRepository;
    private final CmsBrandRepository brandRepository;
    private final CmsStoreProfileRepository storeProfileRepository;
    private final CorporatePageRepository pageRepository;
    private final NewsArticleRepository newsRepository;
    private final CareerVacancyRepository vacancyRepository;
    private final JobApplicationRepository applicationRepository;
    private final ContactEnquiryRepository enquiryRepository;
    private final EnquiryCommentRepository enquiryCommentRepository;
    private final CmsAuditLogRepository auditLogRepository;
    private final CorporateProfileRepository corporateProfileRepository;
    private final BusinessCategoryRepository businessCategoryRepository;
    private final BrandCategoryRepository brandCategoryRepository;
    private final NewsCategoryRepository newsCategoryRepository;
    private final GovernanceDocumentRepository documentRepository;
    private final LeadershipProfileRepository leadershipRepository;
    private final CorporateInitiativeRepository initiativeRepository;

    private final BusinessService businessService;
    private final BrandService brandService;
    private final CmsPageService pageService;
    private final NewsService newsService;
    private final MediaService mediaService;
    private final PublishingService publishingService;
    private final TranslationService translationService;
    private final AuditService auditService;
    private final CmsModuleService moduleService;

    // ==================== DASHBOARD ====================

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','ANALYST','TENANT_ADMIN')")
    @Operation(summary = "Get real-time CMS operational summary counts")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getDashboardStats() {
        return ResponseEntity.ok(ApiResponse.success(Map.of(
            "totalBusinesses", businessRepository.count(),
            "publishedBusinesses", businessRepository.countByPublishingStatus(PublishingStatus.PUBLISHED),
            "totalBrands", brandRepository.count(),
            "publishedBrands", brandRepository.countByPublishingStatus(PublishingStatus.PUBLISHED),
            "corporatePages", pageRepository.count(),
            "newsArticles", newsRepository.count(),
            "activeVacancies", vacancyRepository.countByPublishingStatus(PublishingStatus.PUBLISHED),
            "pendingEnquiries", enquiryRepository.countByStatus("NEW"),
            "draftContent", pageRepository.countByPublishingStatus(PublishingStatus.DRAFT)
                + businessRepository.countByPublishingStatus(PublishingStatus.DRAFT)
                + brandRepository.countByPublishingStatus(PublishingStatus.DRAFT),
            "scheduledPublications", pageRepository.countByPublishingStatus(PublishingStatus.SCHEDULED)
                + newsRepository.countByPublishingStatus(PublishingStatus.SCHEDULED)
        )));
    }

    // ==================== CORPORATE PROFILE ====================

    @GetMapping("/corporate-profile")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CorporateProfile>> getCorporateProfile() {
        return corporateProfileRepository.findFirstByOrderByUpdatedAtDesc()
            .map(p -> ResponseEntity.ok(ApiResponse.success(p)))
            .orElse(ResponseEntity.ok(ApiResponse.success(new CorporateProfile())));
    }

    @PutMapping("/corporate-profile")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CorporateProfile>> upsertCorporateProfile(
            @Valid @RequestBody CorporateProfile payload, Authentication auth) {
        CorporateProfile existing = corporateProfileRepository.findFirstByOrderByUpdatedAtDesc()
            .orElse(new CorporateProfile());
        existing.setOrgNameEn(payload.getOrgNameEn());
        existing.setOrgNameAr(payload.getOrgNameAr());
        existing.setTaglineEn(payload.getTaglineEn());
        existing.setTaglineAr(payload.getTaglineAr());
        existing.setOverviewEn(payload.getOverviewEn());
        existing.setOverviewAr(payload.getOverviewAr());
        existing.setPhilosophyEn(payload.getPhilosophyEn());
        existing.setPhilosophyAr(payload.getPhilosophyAr());
        existing.setHistoryEn(payload.getHistoryEn());
        existing.setHistoryAr(payload.getHistoryAr());
        existing.setVisionEn(payload.getVisionEn());
        existing.setVisionAr(payload.getVisionAr());
        existing.setMissionEn(payload.getMissionEn());
        existing.setMissionAr(payload.getMissionAr());
        if (payload.getValuesJson() != null) existing.setValuesJson(payload.getValuesJson());
        existing.setLogoUrl(payload.getLogoUrl());
        existing.setFaviconUrl(payload.getFaviconUrl());
        if (payload.getPublishingStatus() != null) {
            existing.setPublishingStatus(payload.getPublishingStatus());
            if (payload.getPublishingStatus() == PublishingStatus.PUBLISHED && existing.getPublishedAt() == null) {
                existing.setPublishedAt(Instant.now());
            }
        }
        CorporateProfile saved = corporateProfileRepository.save(existing);
        auditService.log(auth, "UPDATE_CORPORATE_PROFILE", "CORPORATE_PROFILE", saved.getId(), Map.of());
        return ResponseEntity.ok(ApiResponse.success(saved));
    }

    // ==================== BUSINESS DIVISIONS ====================

    @GetMapping("/businesses")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','BUSINESS_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<BusinessDivision>>> listAllBusinesses(Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(businessService.listForAdmin(auth)));
    }

    @PostMapping("/businesses")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','BUSINESS_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<BusinessDivision>> createBusiness(
            @Valid @RequestBody BusinessDivision payload, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(businessService.create(payload, auth)));
    }

    @GetMapping("/businesses/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','BUSINESS_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<BusinessDivision>> getBusiness(@PathVariable UUID id, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(businessService.getForAdmin(id, auth)));
    }

    @PutMapping("/businesses/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','BUSINESS_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<BusinessDivision>> updateBusiness(
            @PathVariable UUID id, @Valid @RequestBody BusinessDivision payload, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(businessService.update(id, payload, auth)));
    }

    @DeleteMapping("/businesses/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<Void> deleteBusiness(@PathVariable UUID id, Authentication auth) {
        businessService.delete(id, auth);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/businesses/{id}/publish")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<BusinessDivision>> publishBusiness(@PathVariable UUID id, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(
            businessService.transitionStatus(id, PublishingStatus.PUBLISHED, null, "Published", auth)
        ));
    }

    @PostMapping("/businesses/{id}/unpublish")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<BusinessDivision>> unpublishBusiness(@PathVariable UUID id, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(
            businessService.transitionStatus(id, PublishingStatus.DRAFT, null, "Unpublished", auth)
        ));
    }

    @PostMapping("/businesses/{id}/schedule")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<BusinessDivision>> scheduleBusiness(
            @PathVariable UUID id, @RequestBody ScheduleRequest req, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(
            businessService.transitionStatus(id, PublishingStatus.SCHEDULED, req.scheduledAt(), req.comment(), auth)
        ));
    }

    @GetMapping("/businesses/{id}/capabilities")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','BUSINESS_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<BusinessCapability>>> listCapabilities(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(businessService.listCapabilities(id)));
    }

    @PostMapping("/businesses/{id}/capabilities")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','BUSINESS_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<BusinessCapability>> addCapability(
            @PathVariable UUID id, @Valid @RequestBody BusinessCapability payload, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(businessService.addCapability(id, payload, auth)));
    }

    @DeleteMapping("/businesses/{id}/capabilities/{capId}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','BUSINESS_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<Void> deleteCapability(@PathVariable UUID id, @PathVariable UUID capId, Authentication auth) {
        businessService.deleteCapability(id, capId, auth);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/businesses/{id}/services")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','BUSINESS_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<BusinessServiceEntity>>> listServices(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(businessService.listServices(id)));
    }

    @PostMapping("/businesses/{id}/services")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','BUSINESS_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<BusinessServiceEntity>> addService(
            @PathVariable UUID id, @Valid @RequestBody BusinessServiceEntity payload, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(businessService.addService(id, payload, auth)));
    }

    @DeleteMapping("/businesses/{id}/services/{serviceId}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','BUSINESS_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<Void> deleteService(@PathVariable UUID id, @PathVariable UUID serviceId, Authentication auth) {
        businessService.deleteService(id, serviceId, auth);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/businesses/{id}/locations")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','BUSINESS_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<BusinessLocation>>> listLocations(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(businessService.listLocations(id)));
    }

    @PostMapping("/businesses/{id}/locations")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','BUSINESS_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<BusinessLocation>> addLocation(
            @PathVariable UUID id, @Valid @RequestBody BusinessLocation payload, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(businessService.addLocation(id, payload, auth)));
    }

    @DeleteMapping("/businesses/{id}/locations/{locId}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','BUSINESS_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<Void> deleteLocation(@PathVariable UUID id, @PathVariable UUID locId, Authentication auth) {
        businessService.deleteLocation(id, locId, auth);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/businesses/{id}/brands")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','BUSINESS_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<BusinessBrand>>> setBusinessBrands(
            @PathVariable UUID id, @RequestBody BusinessBrandsRequest req, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(
            businessService.setBrands(id, req.brandIds(), req.relationshipType(), auth)
        ));
    }

    // ==================== BRANDS ====================

    @GetMapping("/brands")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','BRAND_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<CmsBrand>>> listAllBrands(Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(brandService.listForAdmin(auth)));
    }

    @PostMapping("/brands")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','BRAND_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CmsBrand>> createBrand(@Valid @RequestBody CmsBrand payload, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(brandService.create(payload, auth)));
    }

    @GetMapping("/brands/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','BRAND_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CmsBrand>> getBrand(@PathVariable UUID id, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(brandService.getForAdmin(id, auth)));
    }

    @PutMapping("/brands/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','BRAND_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CmsBrand>> updateBrand(
            @PathVariable UUID id, @Valid @RequestBody CmsBrand payload, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(brandService.update(id, payload, auth)));
    }

    @DeleteMapping("/brands/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<Void> deleteBrand(@PathVariable UUID id, Authentication auth) {
        brandService.delete(id, auth);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/brands/{id}/publish")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CmsBrand>> publishBrand(@PathVariable UUID id, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(
            brandService.transitionStatus(id, PublishingStatus.PUBLISHED, null, "Published", auth)
        ));
    }

    @PostMapping("/brands/{id}/unpublish")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CmsBrand>> unpublishBrand(@PathVariable UUID id, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(
            brandService.transitionStatus(id, PublishingStatus.DRAFT, null, "Unpublished", auth)
        ));
    }

    // ==================== STORES ====================

    @GetMapping("/stores")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','TENANT_ADMIN','BRAND_MANAGER','PLATFORM_SUPER_ADMIN','SUPER_ADMIN','ADMIN')")
    public ResponseEntity<ApiResponse<List<CmsStoreProfile>>> listAllStoreProfiles() {
        return ResponseEntity.ok(ApiResponse.success(
            storeProfileRepository.findAll().stream()
                .sorted(java.util.Comparator.comparing(CmsStoreProfile::getDisplayOrder))
                .toList()
        ));
    }

    @PostMapping("/stores")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN','BRAND_MANAGER','PLATFORM_SUPER_ADMIN','SUPER_ADMIN','ADMIN')")
    public ResponseEntity<ApiResponse<CmsStoreProfile>> createStoreProfile(
            @Valid @RequestBody CmsStoreProfile payload) {
        payload.setId(null);
        if (payload.getPublishingStatus() == null) payload.setPublishingStatus(PublishingStatus.DRAFT);
        if (payload.getBrandingJson() == null) payload.setBrandingJson(Map.of());
        if (payload.getContentJson() == null) payload.setContentJson(Map.of());
        return ResponseEntity.ok(ApiResponse.success(storeProfileRepository.save(payload)));
    }

    @PutMapping("/stores/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN','BRAND_MANAGER','PLATFORM_SUPER_ADMIN','SUPER_ADMIN','ADMIN')")
    public ResponseEntity<ApiResponse<CmsStoreProfile>> updateStoreProfile(
            @PathVariable UUID id, @Valid @RequestBody CmsStoreProfile payload) {
        CmsStoreProfile existing = storeProfileRepository.findById(id)
            .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND, "Store profile not found"));
        existing.setSlug(payload.getSlug());
        existing.setNameEn(payload.getNameEn());
        existing.setNameAr(payload.getNameAr());
        existing.setShortDescEn(payload.getShortDescEn());
        existing.setShortDescAr(payload.getShortDescAr());
        existing.setDescriptionEn(payload.getDescriptionEn());
        existing.setDescriptionAr(payload.getDescriptionAr());
        existing.setLogoUrl(payload.getLogoUrl());
        existing.setCoverUrl(payload.getCoverUrl());
        existing.setStorefrontUrl(payload.getStorefrontUrl());
        existing.setBrandingJson(payload.getBrandingJson() == null ? Map.of() : payload.getBrandingJson());
        existing.setContentJson(payload.getContentJson() == null ? Map.of() : payload.getContentJson());
        existing.setTranslationStatusAr(payload.getTranslationStatusAr());
        existing.setDisplayOrder(payload.getDisplayOrder());
        return ResponseEntity.ok(ApiResponse.success(storeProfileRepository.save(existing)));
    }

    @PostMapping("/stores/{id}/publish")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CmsStoreProfile>> publishStoreProfile(@PathVariable UUID id) {
        CmsStoreProfile existing = storeProfileRepository.findById(id)
            .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND, "Store profile not found"));
        existing.setPublishingStatus(PublishingStatus.PUBLISHED);
        existing.setPublishedAt(Instant.now());
        return ResponseEntity.ok(ApiResponse.success(storeProfileRepository.save(existing)));
    }

    @PostMapping("/stores/{id}/unpublish")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CmsStoreProfile>> unpublishStoreProfile(@PathVariable UUID id) {
        CmsStoreProfile existing = storeProfileRepository.findById(id)
            .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND, "Store profile not found"));
        existing.setPublishingStatus(PublishingStatus.DRAFT);
        existing.setPublishedAt(null);
        return ResponseEntity.ok(ApiResponse.success(storeProfileRepository.save(existing)));
    }

    @DeleteMapping("/stores/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<Void> deleteStoreProfile(@PathVariable UUID id) {
        storeProfileRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // ==================== CATEGORIES ====================

    @GetMapping("/business-categories")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<BusinessCategory>>> listBusinessCategories() {
        return ResponseEntity.ok(ApiResponse.success(businessCategoryRepository.findAllByOrderByDisplayOrderAsc()));
    }

    @PostMapping("/business-categories")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<BusinessCategory>> createBusinessCategory(@Valid @RequestBody BusinessCategory cat) {
        return ResponseEntity.ok(ApiResponse.success(businessCategoryRepository.save(cat)));
    }

    @DeleteMapping("/business-categories/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<Void> deleteBusinessCategory(@PathVariable UUID id) {
        businessCategoryRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/brand-categories")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<BrandCategory>>> listBrandCategories() {
        return ResponseEntity.ok(ApiResponse.success(brandCategoryRepository.findAllByOrderByDisplayOrderAsc()));
    }

    @PostMapping("/brand-categories")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<BrandCategory>> createBrandCategory(@Valid @RequestBody BrandCategory cat) {
        return ResponseEntity.ok(ApiResponse.success(brandCategoryRepository.save(cat)));
    }

    @DeleteMapping("/brand-categories/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<Void> deleteBrandCategory(@PathVariable UUID id) {
        brandCategoryRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/news-categories")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<NewsCategory>>> listNewsCategories() {
        return ResponseEntity.ok(ApiResponse.success(newsCategoryRepository.findAll()));
    }

    @PostMapping("/news-categories")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<NewsCategory>> createNewsCategory(@Valid @RequestBody NewsCategory cat) {
        return ResponseEntity.ok(ApiResponse.success(newsCategoryRepository.save(cat)));
    }

    // ==================== PAGES & SECTION BUILDER ====================

    @GetMapping("/pages")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<CorporatePage>>> listPages() {
        return ResponseEntity.ok(ApiResponse.success(pageService.listAll()));
    }

    @GetMapping("/pages/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CorporatePage>> getPage(@PathVariable UUID id) {
        return pageService.findById(id)
            .map(p -> ResponseEntity.ok(ApiResponse.success(p)))
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/pages")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CorporatePage>> createPage(
            @Valid @RequestBody CorporatePage payload, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(pageService.createPage(payload, auth)));
    }

    @PutMapping("/pages/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CorporatePage>> updatePage(
            @PathVariable UUID id, @Valid @RequestBody CorporatePage payload, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(pageService.updatePage(id, payload, auth)));
    }

    @DeleteMapping("/pages/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<Void> deletePage(@PathVariable UUID id, Authentication auth) {
        pageService.deletePage(id, auth);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/pages/{id}/preview")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> previewPage(@PathVariable UUID id) {
        return pageService.findById(id)
            .map(page -> ResponseEntity.ok(ApiResponse.success(Map.of(
                "page", page,
                "sections", pageService.listSections(id)
            ))))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/pages/{pageId}/sections")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<PageSection>>> listPageSections(@PathVariable UUID pageId) {
        return ResponseEntity.ok(ApiResponse.success(pageService.listSections(pageId)));
    }

    @PostMapping("/pages/{pageId}/sections")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<PageSection>> addPageSection(
            @PathVariable UUID pageId, @Valid @RequestBody PageSection section, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(pageService.addSection(pageId, section, auth)));
    }

    @PutMapping("/pages/{pageId}/sections/{sectionId}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<PageSection>> updatePageSection(
            @PathVariable UUID pageId, @PathVariable UUID sectionId,
            @Valid @RequestBody PageSection section, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(pageService.updateSection(pageId, sectionId, section, auth)));
    }

    @DeleteMapping("/pages/{pageId}/sections/{sectionId}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<Void> deletePageSection(
            @PathVariable UUID pageId, @PathVariable UUID sectionId, Authentication auth) {
        pageService.deleteSection(pageId, sectionId, auth);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/pages/{pageId}/sections/reorder")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<PageSection>>> reorderSections(
            @PathVariable UUID pageId, @RequestBody List<UUID> sectionIds, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(pageService.reorderSections(pageId, sectionIds, auth)));
    }

    @PostMapping("/pages/{pageId}/sections/{sectionId}/duplicate")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<PageSection>> duplicateSection(
            @PathVariable UUID pageId, @PathVariable UUID sectionId, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(pageService.duplicateSection(pageId, sectionId, auth)));
    }

    @PostMapping("/pages/{id}/publish")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CorporatePage>> publishPage(@PathVariable UUID id, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(
            pageService.transitionStatus(id, PublishingStatus.PUBLISHED, null, "Published", auth)
        ));
    }

    @PostMapping("/pages/{id}/unpublish")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CorporatePage>> unpublishPage(@PathVariable UUID id, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(
            pageService.transitionStatus(id, PublishingStatus.DRAFT, null, "Unpublished", auth)
        ));
    }

    @PostMapping("/pages/{id}/schedule")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CorporatePage>> schedulePage(
            @PathVariable UUID id, @RequestBody ScheduleRequest req, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(
            pageService.transitionStatus(id, PublishingStatus.SCHEDULED, req.scheduledAt(), req.comment(), auth)
        ));
    }

    // ==================== NEWS ====================

    @GetMapping("/news")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<NewsArticle>>> listNews() {
        return ResponseEntity.ok(ApiResponse.success(newsService.listAll()));
    }

    @PostMapping("/news")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<NewsArticle>> createNews(@Valid @RequestBody NewsArticle payload, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(newsService.create(payload, auth)));
    }

    @PutMapping("/news/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<NewsArticle>> updateNews(
            @PathVariable UUID id, @Valid @RequestBody NewsArticle payload, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(newsService.update(id, payload, auth)));
    }

    @DeleteMapping("/news/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<Void> deleteNews(@PathVariable UUID id, Authentication auth) {
        newsService.delete(id, auth);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/news/{id}/publish")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<NewsArticle>> publishNews(@PathVariable UUID id, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(
            newsService.transitionStatus(id, PublishingStatus.PUBLISHED, null, "Published", auth)
        ));
    }

    @PostMapping("/news/{id}/schedule")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<NewsArticle>> scheduleNews(
            @PathVariable UUID id, @RequestBody ScheduleRequest req, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(
            newsService.transitionStatus(id, PublishingStatus.SCHEDULED, req.scheduledAt(), req.comment(), auth)
        ));
    }

    @PutMapping("/news/{id}/associations")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, String>>> setNewsAssociations(
            @PathVariable UUID id, @RequestBody NewsAssociationsRequest req, Authentication auth) {
        newsService.setAssociations(id, req.businessIds(), req.brandIds(), auth);
        return ResponseEntity.ok(ApiResponse.success(Map.of("status", "updated")));
    }

    // ==================== CAREERS & APPLICATIONS ====================

    @GetMapping("/careers")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','HR_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<CareerVacancy>>> listCareers() {
        return ResponseEntity.ok(ApiResponse.success(vacancyRepository.findAll()));
    }

    @PostMapping("/careers")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','HR_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CareerVacancy>> createCareer(@Valid @RequestBody CareerVacancy payload, Authentication auth) {
        CareerVacancy saved = vacancyRepository.save(payload);
        auditService.log(auth, "CREATE_CAREER", "CAREER_VACANCY", saved.getId(), Map.of("slug", saved.getSlug()));
        return ResponseEntity.ok(ApiResponse.success(saved));
    }

    @PutMapping("/careers/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','HR_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CareerVacancy>> updateCareer(
            @PathVariable UUID id, @Valid @RequestBody CareerVacancy payload, Authentication auth) {
        CareerVacancy existing = vacancyRepository.findById(id).orElse(null);
        if (existing == null) return ResponseEntity.notFound().build();
        existing.setSlug(payload.getSlug());
        existing.setBusinessId(payload.getBusinessId());
        existing.setTitleEn(payload.getTitleEn());
        existing.setTitleAr(payload.getTitleAr());
        existing.setDepartment(payload.getDepartment());
        existing.setCountryCode(payload.getCountryCode());
        existing.setLocationEn(payload.getLocationEn());
        existing.setLocationAr(payload.getLocationAr());
        existing.setEmploymentType(payload.getEmploymentType());
        existing.setDescriptionEn(payload.getDescriptionEn());
        existing.setDescriptionAr(payload.getDescriptionAr());
        existing.setResponsibilitiesEn(payload.getResponsibilitiesEn());
        existing.setResponsibilitiesAr(payload.getResponsibilitiesAr());
        existing.setRequirementsEn(payload.getRequirementsEn());
        existing.setRequirementsAr(payload.getRequirementsAr());
        existing.setExpiresAt(payload.getExpiresAt());
        if (payload.getPublishingStatus() != null) {
            existing.setPublishingStatus(payload.getPublishingStatus());
            if (payload.getPublishingStatus() == PublishingStatus.PUBLISHED && existing.getPublishedAt() == null) {
                existing.setPublishedAt(Instant.now());
            }
        }
        CareerVacancy saved = vacancyRepository.save(existing);
        auditService.log(auth, "UPDATE_CAREER", "CAREER_VACANCY", saved.getId(), Map.of("slug", saved.getSlug()));
        return ResponseEntity.ok(ApiResponse.success(saved));
    }

    @DeleteMapping("/careers/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<Void> deleteCareer(@PathVariable UUID id, Authentication auth) {
        vacancyRepository.deleteById(id);
        auditService.log(auth, "DELETE_CAREER", "CAREER_VACANCY", id, Map.of());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/careers/{id}/applications")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','HR_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<JobApplication>>> listApplications(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(applicationRepository.findByVacancyIdOrderByCreatedAtDesc(id)));
    }

    @PutMapping("/careers/applications/{id}/status")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','HR_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<JobApplication>> updateApplicationStatus(
            @PathVariable UUID id, @RequestBody Map<String, String> body, Authentication auth) {
        JobApplication app = applicationRepository.findById(id).orElse(null);
        if (app == null) return ResponseEntity.notFound().build();
        app.setStatus(body.getOrDefault("status", app.getStatus()));
        JobApplication saved = applicationRepository.save(app);
        auditService.log(auth, "UPDATE_APPLICATION_STATUS", "JOB_APPLICATION", id, Map.of("status", saved.getStatus()));
        return ResponseEntity.ok(ApiResponse.success(saved));
    }

    // ==================== ENQUIRIES ====================

    @GetMapping("/enquiries")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','ENQUIRY_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<ContactEnquiry>>> listEnquiries() {
        return ResponseEntity.ok(ApiResponse.success(enquiryRepository.findAllByOrderByCreatedAtDesc()));
    }

    @GetMapping("/enquiries/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','ENQUIRY_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getEnquiry(@PathVariable UUID id) {
        ContactEnquiry enquiry = enquiryRepository.findById(id).orElse(null);
        if (enquiry == null) return ResponseEntity.notFound().build();
        List<EnquiryComment> comments = enquiryCommentRepository.findByEnquiryIdOrderByCreatedAtAsc(id);
        return ResponseEntity.ok(ApiResponse.success(Map.of("enquiry", enquiry, "comments", comments)));
    }

    @PatchMapping("/enquiries/{id}/status")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','ENQUIRY_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<ContactEnquiry>> updateEnquiryStatus(
            @PathVariable UUID id, @RequestBody Map<String, String> body, Authentication auth) {
        ContactEnquiry enquiry = enquiryRepository.findById(id).orElse(null);
        if (enquiry == null) return ResponseEntity.notFound().build();
        enquiry.setStatus(body.getOrDefault("status", enquiry.getStatus()));
        if (body.containsKey("assignedTo") && body.get("assignedTo") != null && !body.get("assignedTo").isBlank()) {
            enquiry.setAssignedTo(UUID.fromString(body.get("assignedTo")));
        }
        ContactEnquiry saved = enquiryRepository.save(enquiry);
        auditService.log(auth, "UPDATE_ENQUIRY_STATUS", "CONTACT_ENQUIRY", saved.getId(), Map.of("status", saved.getStatus()));
        return ResponseEntity.ok(ApiResponse.success(saved));
    }

    @PostMapping("/enquiries/{id}/comments")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','ENQUIRY_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<EnquiryComment>> addEnquiryComment(
            @PathVariable UUID id, @RequestBody Map<String, Object> body, Authentication auth) {
        if (!enquiryRepository.existsById(id)) return ResponseEntity.notFound().build();
        EnquiryComment comment = new EnquiryComment();
        comment.setEnquiryId(id);
        comment.setAuthorName(auth != null ? auth.getName() : "system");
        comment.setComment(String.valueOf(body.getOrDefault("comment", "")));
        comment.setIsInternal(body.get("isInternal") == null || Boolean.TRUE.equals(body.get("isInternal")));
        EnquiryComment saved = enquiryCommentRepository.save(comment);
        auditService.log(auth, "ADD_ENQUIRY_COMMENT", "CONTACT_ENQUIRY", id, Map.of("commentId", saved.getId().toString()));
        return ResponseEntity.ok(ApiResponse.success(saved));
    }

    // ==================== MEDIA LIBRARY ====================

    @GetMapping("/media")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','MEDIA_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<MediaAsset>>> listMedia() {
        return ResponseEntity.ok(ApiResponse.success(mediaService.listAll()));
    }

    @PostMapping(value = "/media/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','MEDIA_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<MediaAsset>> uploadMedia(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "altTextEn", required = false) String altTextEn,
            @RequestParam(value = "altTextAr", required = false) String altTextAr,
            @RequestParam(value = "captionEn", required = false) String captionEn,
            @RequestParam(value = "captionAr", required = false) String captionAr,
            Authentication auth) throws IOException {
        MediaAsset saved = mediaService.upload(file, category, altTextEn, altTextAr, captionEn, captionAr, auth);
        return ResponseEntity.ok(ApiResponse.success(saved));
    }

    @PutMapping("/media/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','MEDIA_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<MediaAsset>> updateMedia(
            @PathVariable UUID id, @RequestBody Map<String, String> body, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(mediaService.updateMetadata(id, body, auth)));
    }

    @DeleteMapping("/media/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<Void> deleteMedia(@PathVariable UUID id, Authentication auth) {
        mediaService.delete(id, auth);
        return ResponseEntity.noContent().build();
    }

    // ==================== RESOURCES, LEADERSHIP, INITIATIVES ====================

    @GetMapping("/resources")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','MEDIA_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<GovernanceDocument>>> listResources() {
        return ResponseEntity.ok(ApiResponse.success(documentRepository.findAll()));
    }

    @PostMapping("/resources")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','MEDIA_MANAGER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<GovernanceDocument>> createResource(
            @Valid @RequestBody GovernanceDocument doc, Authentication auth) {
        if (doc.getPublishingStatus() == PublishingStatus.PUBLISHED && doc.getPublishedAt() == null) {
            doc.setPublishedAt(Instant.now());
        }
        GovernanceDocument saved = documentRepository.save(doc);
        auditService.log(auth, "CREATE_RESOURCE", "GOVERNANCE_DOCUMENT", saved.getId(), Map.of("title", saved.getTitleEn()));
        return ResponseEntity.ok(ApiResponse.success(saved));
    }

    @DeleteMapping("/resources/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<Void> deleteResource(@PathVariable UUID id, Authentication auth) {
        documentRepository.deleteById(id);
        auditService.log(auth, "DELETE_RESOURCE", "GOVERNANCE_DOCUMENT", id, Map.of());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/leadership")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<LeadershipProfile>>> listLeadership() {
        return ResponseEntity.ok(ApiResponse.success(leadershipRepository.findAll()));
    }

    @PostMapping("/leadership")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<LeadershipProfile>> createLeadership(@Valid @RequestBody LeadershipProfile profile) {
        return ResponseEntity.ok(ApiResponse.success(leadershipRepository.save(profile)));
    }

    @GetMapping("/initiatives")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<CorporateInitiative>>> listInitiatives() {
        return ResponseEntity.ok(ApiResponse.success(initiativeRepository.findAll()));
    }

    @PostMapping("/initiatives")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CorporateInitiative>> createInitiative(@Valid @RequestBody CorporateInitiative init) {
        return ResponseEntity.ok(ApiResponse.success(initiativeRepository.save(init)));
    }

    // ==================== TRANSLATIONS, WORKFLOW, REVISIONS, AUDIT ====================

    @GetMapping("/translations/status")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getTranslationStatus() {
        return ResponseEntity.ok(ApiResponse.success(translationService.getTranslationOverview()));
    }

    @PutMapping("/translations/{entityType}/{entityId}/status")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateTranslationStatus(
            @PathVariable String entityType,
            @PathVariable UUID entityId,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        TranslationStatus status = TranslationStatus.valueOf(body.getOrDefault("status", "IN_PROGRESS"));
        return ResponseEntity.ok(ApiResponse.success(
            translationService.updateTranslationStatus(entityType, entityId, status, auth)
        ));
    }

    @PostMapping("/workflow/{entityType}/{entityId}/transition")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<Object>> transitionEntity(
            @PathVariable String entityType,
            @PathVariable UUID entityId,
            @RequestBody WorkflowTransitionRequest req,
            Authentication auth) {
        PublishingStatus target = PublishingStatus.valueOf(req.toStatus());
        Object updated = switch (entityType.toUpperCase()) {
            case "CORPORATE_PAGE" -> pageService.transitionStatus(entityId, target, req.scheduledAt(), req.comment(), auth);
            case "BUSINESS_DIVISION" -> businessService.transitionStatus(entityId, target, req.scheduledAt(), req.comment(), auth);
            case "CMS_BRAND" -> brandService.transitionStatus(entityId, target, req.scheduledAt(), req.comment(), auth);
            case "NEWS_ARTICLE" -> newsService.transitionStatus(entityId, target, req.scheduledAt(), req.comment(), auth);
            default -> throw new IllegalArgumentException("Unsupported entityType: " + entityType);
        };
        return ResponseEntity.ok(ApiResponse.success(updated));
    }

    @GetMapping("/revisions/{entityType}/{entityId}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<ContentRevision>>> getRevisions(
            @PathVariable String entityType, @PathVariable UUID entityId) {
        return ResponseEntity.ok(ApiResponse.success(publishingService.getRevisions(entityType.toUpperCase(), entityId)));
    }

    @GetMapping("/approvals/{entityType}/{entityId}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<ContentApproval>>> getApprovals(
            @PathVariable String entityType, @PathVariable UUID entityId) {
        return ResponseEntity.ok(ApiResponse.success(publishingService.getApprovals(entityType.toUpperCase(), entityId)));
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_REVIEWER','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<List<CmsAuditLog>>> listAuditLogs() {
        return ResponseEntity.ok(ApiResponse.success(auditLogRepository.findTop100ByOrderByCreatedAtDesc()));
    }

    // ==================== MODULES ====================

    @GetMapping("/modules")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    @Operation(summary = "List all CMS modules and enabled states")
    public ResponseEntity<ApiResponse<List<CmsModule>>> listModules() {
        return ResponseEntity.ok(ApiResponse.success(moduleService.listAll()));
    }

    @GetMapping("/modules/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','CMS_EDITOR','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CmsModule>> getModule(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(moduleService.getById(id)));
    }

    @PutMapping("/modules/{id}/toggle")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    @Operation(summary = "Enable or disable a CMS module")
    public ResponseEntity<ApiResponse<CmsModule>> toggleModule(
            @PathVariable UUID id,
            @RequestBody ModuleToggleRequest req,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(moduleService.toggleModule(id, req.isEnabled(), auth)));
    }

    @PutMapping("/modules/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CmsModule>> updateModule(
            @PathVariable UUID id,
            @Valid @RequestBody CmsModule payload,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(moduleService.updateModule(id, payload, auth)));
    }

    @PostMapping("/modules")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<CmsModule>> createModule(
            @Valid @RequestBody CmsModule payload,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(moduleService.createModule(payload, auth)));
    }

    @DeleteMapping("/modules/{id}")
    @PreAuthorize("hasAnyRole('CMS_ADMIN','TENANT_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteModule(
            @PathVariable UUID id,
            Authentication auth) {
        moduleService.deleteModule(id, auth);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    public record ModuleToggleRequest(boolean isEnabled) {}
    public record ScheduleRequest(Instant scheduledAt, String comment) {}
    public record WorkflowTransitionRequest(String toStatus, Instant scheduledAt, String comment) {}
    public record BusinessBrandsRequest(List<UUID> brandIds, String relationshipType) {}
    public record NewsAssociationsRequest(List<UUID> businessIds, List<UUID> brandIds) {}
}
