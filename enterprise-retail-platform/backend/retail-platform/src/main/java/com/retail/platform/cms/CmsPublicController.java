package com.retail.platform.cms;

import com.retail.platform.cms.service.CmsEventService;
import com.retail.platform.cms.service.CmsModuleService;
import com.retail.platform.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/cms/public")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Corporate CMS Public API", description = "Published corporate ecosystem endpoints")
public class CmsPublicController {

    private final BusinessDivisionRepository businessRepository;
    private final BusinessCategoryRepository businessCategoryRepository;
    private final BusinessCapabilityRepository capabilityRepository;
    private final BusinessServiceRepository businessServiceRepository;
    private final BusinessLocationRepository locationRepository;
    private final BusinessBrandRepository businessBrandRepository;
    private final CmsBrandRepository brandRepository;
    private final CmsStoreProfileRepository storeProfileRepository;
    private final BrandCategoryRepository brandCategoryRepository;
    private final CorporateProfileRepository corporateProfileRepository;
    private final CorporateMilestoneRepository milestoneRepository;
    private final CorporatePageRepository pageRepository;
    private final PageSectionRepository sectionRepository;
    private final NewsArticleRepository newsRepository;
    private final ArticleBusinessRepository articleBusinessRepository;
    private final CareerVacancyRepository vacancyRepository;
    private final JobApplicationRepository applicationRepository;
    private final ContactEnquiryRepository enquiryRepository;
    private final GovernanceDocumentRepository documentRepository;
    private final LeadershipProfileRepository leadershipRepository;
    private final CorporateInitiativeRepository initiativeRepository;
    private final CountryRepository countryRepository;
    private final CmsEventService cmsEventService;
    private final CmsModuleService cmsModuleService;

    @Value("${cms.preview.secret:dev-preview-secret}")
    private String previewSecret;

    @GetMapping("/businesses")
    @Operation(summary = "List published business divisions")
    public ResponseEntity<ApiResponse<List<BusinessDivision>>> listBusinesses() {
        return ResponseEntity.ok(ApiResponse.success(
            businessRepository.findByPublishingStatusOrderByDisplayOrderAsc(PublishingStatus.PUBLISHED)
        ));
    }

    @GetMapping("/businesses/{slug}")
    @Operation(summary = "Get published business division by slug")
    public ResponseEntity<ApiResponse<BusinessDivision>> getBusiness(@PathVariable String slug) {
        return businessRepository.findBySlugAndPublishingStatus(slug, PublishingStatus.PUBLISHED)
            .map(b -> ResponseEntity.ok(ApiResponse.success(b)))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/businesses/{slug}/locations")
    @Operation(summary = "Get published locations for a business division")
    public ResponseEntity<ApiResponse<List<BusinessLocation>>> getBusinessLocations(@PathVariable String slug) {
        return businessRepository.findBySlugAndPublishingStatus(slug, PublishingStatus.PUBLISHED)
            .map(b -> ResponseEntity.ok(ApiResponse.success(
                locationRepository.findByBusinessIdAndPublishingStatus(b.getId(), PublishingStatus.PUBLISHED)
            )))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/businesses/{slug}/brands")
    @Operation(summary = "Get published brands associated with a business division")
    public ResponseEntity<ApiResponse<List<CmsBrand>>> getBusinessBrands(@PathVariable String slug) {
        return businessRepository.findBySlugAndPublishingStatus(slug, PublishingStatus.PUBLISHED)
            .map(b -> {
                List<UUID> brandIds = businessBrandRepository.findByBusinessIdOrderByDisplayOrderAsc(b.getId())
                    .stream().map(BusinessBrand::getBrandId).toList();
                List<CmsBrand> brands = brandIds.isEmpty()
                    ? List.of()
                    : brandRepository.findByIdInAndPublishingStatusOrderByDisplayOrderAsc(brandIds, PublishingStatus.PUBLISHED);
                return ResponseEntity.ok(ApiResponse.success(brands));
            })
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/businesses/{slug}/capabilities")
    @Operation(summary = "Get capabilities for a business division")
    public ResponseEntity<ApiResponse<List<BusinessCapability>>> getBusinessCapabilities(@PathVariable String slug) {
        return businessRepository.findBySlugAndPublishingStatus(slug, PublishingStatus.PUBLISHED)
            .map(b -> ResponseEntity.ok(ApiResponse.success(
                capabilityRepository.findByBusinessIdOrderByDisplayOrderAsc(b.getId())
            )))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/businesses/{slug}/services")
    @Operation(summary = "Get services for a business division")
    public ResponseEntity<ApiResponse<List<BusinessServiceEntity>>> getBusinessServices(@PathVariable String slug) {
        return businessRepository.findBySlugAndPublishingStatus(slug, PublishingStatus.PUBLISHED)
            .map(b -> ResponseEntity.ok(ApiResponse.success(
                businessServiceRepository.findByBusinessIdOrderByDisplayOrderAsc(b.getId())
            )))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/businesses/{slug}/news")
    @Operation(summary = "Get published news articles related to a business division")
    public ResponseEntity<ApiResponse<List<NewsArticle>>> getBusinessNews(@PathVariable String slug) {
        return businessRepository.findBySlugAndPublishingStatus(slug, PublishingStatus.PUBLISHED)
            .map(b -> {
                List<UUID> articleIds = articleBusinessRepository.findByBusinessId(b.getId())
                    .stream().map(ArticleBusiness::getArticleId).toList();
                List<NewsArticle> articles = articleIds.isEmpty()
                    ? List.of()
                    : newsRepository.findByIdInAndPublishingStatusOrderByPublishedAtDesc(articleIds, PublishingStatus.PUBLISHED);
                return ResponseEntity.ok(ApiResponse.success(articles));
            })
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/business-categories")
    @Operation(summary = "List business categories")
    public ResponseEntity<ApiResponse<List<BusinessCategory>>> listBusinessCategories() {
        return ResponseEntity.ok(ApiResponse.success(businessCategoryRepository.findAllByOrderByDisplayOrderAsc()));
    }

    @GetMapping("/brands")
    @Operation(summary = "List published brands")
    public ResponseEntity<ApiResponse<List<CmsBrand>>> listBrands(
            @RequestParam(required = false) UUID categoryId) {
        if (categoryId != null) {
            return ResponseEntity.ok(ApiResponse.success(
                brandRepository.findByCategoryIdAndPublishingStatusOrderByDisplayOrderAsc(categoryId, PublishingStatus.PUBLISHED)
            ));
        }
        return ResponseEntity.ok(ApiResponse.success(
            brandRepository.findByPublishingStatusOrderByDisplayOrderAsc(PublishingStatus.PUBLISHED)
        ));
    }

    @GetMapping("/brands/categories")
    @Operation(summary = "List brand categories")
    public ResponseEntity<ApiResponse<List<BrandCategory>>> listBrandCategories() {
        return ResponseEntity.ok(ApiResponse.success(brandCategoryRepository.findAllByOrderByDisplayOrderAsc()));
    }

    @GetMapping("/brands/{slug}")
    @Operation(summary = "Get published brand by slug")
    public ResponseEntity<ApiResponse<CmsBrand>> getBrand(@PathVariable String slug) {
        return brandRepository.findBySlugAndPublishingStatus(slug, PublishingStatus.PUBLISHED)
            .map(b -> ResponseEntity.ok(ApiResponse.success(b)))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/stores")
    @Operation(summary = "List published CMS-managed storefront profiles")
    public ResponseEntity<ApiResponse<List<CmsStoreProfile>>> listStores() {
        return ResponseEntity.ok(ApiResponse.success(
            storeProfileRepository.findByPublishingStatusOrderByDisplayOrderAsc(PublishingStatus.PUBLISHED)
        ));
    }

    @GetMapping("/stores/{slug}")
    @Operation(summary = "Get published CMS-managed storefront profile")
    public ResponseEntity<ApiResponse<CmsStoreProfile>> getStore(@PathVariable String slug) {
        return storeProfileRepository.findBySlugAndPublishingStatus(slug, PublishingStatus.PUBLISHED)
            .map(store -> ResponseEntity.ok(ApiResponse.success(store)))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/modules/enabled")
    @Operation(summary = "List enabled CMS module keys")
    public ResponseEntity<ApiResponse<List<String>>> listEnabledModules() {
        return ResponseEntity.ok(ApiResponse.success(cmsModuleService.listEnabledKeys()));
    }

    @GetMapping("/pages")
    @Operation(summary = "List published corporate pages")
    public ResponseEntity<ApiResponse<List<CorporatePage>>> listPublishedPages() {
        return ResponseEntity.ok(ApiResponse.success(
            pageRepository.findByPublishingStatus(PublishingStatus.PUBLISHED)
                .stream()
                .filter(p -> !Boolean.FALSE.equals(p.getIsEnabled()))
                .toList()
        ));
    }

    @GetMapping("/pages/{slug}")
    @Operation(summary = "Get published corporate page and visible sections")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPage(@PathVariable String slug) {
        return pageRepository.findBySlugAndPublishingStatus(slug, PublishingStatus.PUBLISHED)
            .filter(page -> !Boolean.FALSE.equals(page.getIsEnabled()))
            .map(page -> {
                List<PageSection> sections = sectionRepository.findByPageIdAndIsVisibleTrueOrderByDisplayOrderAsc(page.getId());
                return ResponseEntity.ok(ApiResponse.success(Map.of(
                    "page", page,
                    "sections", sections
                )));
            })
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/pages/{slug}/preview")
    @Operation(summary = "Preview corporate page (draft/scheduled/published) with preview secret")
    public ResponseEntity<ApiResponse<Map<String, Object>>> previewPage(
            @PathVariable String slug,
            @RequestHeader(value = "X-CMS-Preview-Secret", required = false) String secret) {
        if (secret == null || !secret.equals(previewSecret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error("INVALID_PREVIEW_SECRET", "Invalid or missing preview secret"));
        }
        return pageRepository.findBySlug(slug)
            .map(page -> {
                List<PageSection> sections = sectionRepository.findByPageIdOrderByDisplayOrderAsc(page.getId());
                return ResponseEntity.ok(ApiResponse.success(Map.of(
                    "page", page,
                    "sections", sections
                )));
            })
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Subscribe to real-time CMS content publication updates")
    public SseEmitter streamContentUpdates() {
        return cmsEventService.subscribe();
    }

    @GetMapping("/media/files/{fileName:.+}")
    @Operation(summary = "Serve locally stored CMS media fallback file")
    public ResponseEntity<Resource> serveLocalMedia(@PathVariable String fileName) {
        try {
            java.nio.file.Path baseDir = java.nio.file.Paths.get("uploads", "cms").toAbsolutePath().normalize();
            java.nio.file.Path filePath = baseDir.resolve(fileName).normalize();
            if (!filePath.startsWith(baseDir) || !java.nio.file.Files.exists(filePath)) {
                return ResponseEntity.notFound().build();
            }
            Resource resource = new UrlResource(filePath.toUri());
            String contentType = java.nio.file.Files.probeContentType(filePath);
            MediaType mediaType = contentType != null ? MediaType.parseMediaType(contentType) : MediaType.APPLICATION_OCTET_STREAM;
            return ResponseEntity.ok().contentType(mediaType).body(resource);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/company")
    @Operation(summary = "Get published corporate profile")
    public ResponseEntity<ApiResponse<CorporateProfile>> getCompanyProfile() {
        return corporateProfileRepository.findFirstByPublishingStatusOrderByPublishedAtDesc(PublishingStatus.PUBLISHED)
            .map(p -> ResponseEntity.ok(ApiResponse.success(p)))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/milestones")
    @Operation(summary = "List published corporate milestones")
    public ResponseEntity<ApiResponse<List<CorporateMilestone>>> listMilestones() {
        return ResponseEntity.ok(ApiResponse.success(
            milestoneRepository.findByPublishingStatusOrderByDisplayOrderAsc(PublishingStatus.PUBLISHED)
        ));
    }

    @GetMapping("/leadership")
    @Operation(summary = "List published leadership and board profiles")
    public ResponseEntity<ApiResponse<List<LeadershipProfile>>> listLeadership() {
        return ResponseEntity.ok(ApiResponse.success(
            leadershipRepository.findByPublishingStatusOrderByDisplayOrderAsc(PublishingStatus.PUBLISHED)
        ));
    }

    @GetMapping("/sustainability")
    @Operation(summary = "List published corporate and sustainability initiatives")
    public ResponseEntity<ApiResponse<List<CorporateInitiative>>> listInitiatives() {
        return ResponseEntity.ok(ApiResponse.success(
            initiativeRepository.findByPublishingStatusOrderByPublishedAtDesc(PublishingStatus.PUBLISHED)
        ));
    }

    @GetMapping("/resources")
    @Operation(summary = "List published public corporate documents")
    public ResponseEntity<ApiResponse<List<GovernanceDocument>>> listResources() {
        return ResponseEntity.ok(ApiResponse.success(
            documentRepository.findByPublishingStatusAndAccessLevelOrderByPublishedAtDesc(PublishingStatus.PUBLISHED, "PUBLIC")
        ));
    }

    @GetMapping("/resources/{id}")
    @Operation(summary = "Get published public corporate document by id")
    public ResponseEntity<ApiResponse<GovernanceDocument>> getResource(@PathVariable UUID id) {
        return documentRepository.findById(id)
            .filter(d -> d.getPublishingStatus() == PublishingStatus.PUBLISHED && "PUBLIC".equalsIgnoreCase(d.getAccessLevel()))
            .map(d -> ResponseEntity.ok(ApiResponse.success(d)))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/news")
    @Operation(summary = "List published news articles")
    public ResponseEntity<ApiResponse<Page<NewsArticle>>> listNews(@PageableDefault(size = 12) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
            newsRepository.findByPublishingStatusOrderByPublishedAtDesc(PublishingStatus.PUBLISHED, pageable)
        ));
    }

    @GetMapping("/news/{slug}")
    @Operation(summary = "Get published news article by slug")
    public ResponseEntity<ApiResponse<NewsArticle>> getArticle(@PathVariable String slug) {
        return newsRepository.findBySlugAndPublishingStatus(slug, PublishingStatus.PUBLISHED)
            .map(a -> ResponseEntity.ok(ApiResponse.success(a)))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/careers")
    @Operation(summary = "List published career vacancies")
    public ResponseEntity<ApiResponse<List<CareerVacancy>>> listCareers() {
        return ResponseEntity.ok(ApiResponse.success(
            vacancyRepository.findByPublishingStatusOrderByPublishedAtDesc(PublishingStatus.PUBLISHED)
        ));
    }

    @GetMapping("/careers/{slug}")
    @Operation(summary = "Get published career vacancy by slug")
    public ResponseEntity<ApiResponse<CareerVacancy>> getCareer(@PathVariable String slug) {
        return vacancyRepository.findBySlugAndPublishingStatus(slug, PublishingStatus.PUBLISHED)
            .map(v -> ResponseEntity.ok(ApiResponse.success(v)))
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/careers/{slug}/applications")
    @Operation(summary = "Submit job application for a published vacancy")
    public ResponseEntity<ApiResponse<Map<String, Object>>> applyToCareer(
            @PathVariable String slug,
            @Valid @RequestBody JobApplicationRequest req) {
        CareerVacancy vacancy = vacancyRepository.findBySlugAndPublishingStatus(slug, PublishingStatus.PUBLISHED)
            .orElse(null);
        if (vacancy == null) {
            return ResponseEntity.notFound().build();
        }
        JobApplication app = new JobApplication();
        app.setVacancyId(vacancy.getId());
        app.setApplicantName(req.applicantName());
        app.setApplicantEmail(req.applicantEmail());
        app.setPhone(req.phone());
        app.setCountryCode(req.countryCode());
        app.setCoverLetter(req.coverLetter());
        app.setCvFileUrl(req.cvFileUrl());
        app.setCvFileName(req.cvFileName());
        app.setConsentGiven(Boolean.TRUE.equals(req.consentGiven()));
        JobApplication saved = applicationRepository.save(app);

        return ResponseEntity.ok(ApiResponse.success(Map.of(
            "applicationId", saved.getId(),
            "status", saved.getStatus()
        )));
    }

    @GetMapping("/locations")
    @Operation(summary = "List all published GCC & regional locations")
    public ResponseEntity<ApiResponse<List<BusinessLocation>>> listLocations(
            @RequestParam(required = false) String countryCode) {
        if (countryCode != null && !countryCode.isBlank()) {
            return ResponseEntity.ok(ApiResponse.success(
                locationRepository.findByCountryCodeAndPublishingStatus(countryCode.toUpperCase(), PublishingStatus.PUBLISHED)
            ));
        }
        return ResponseEntity.ok(ApiResponse.success(
            locationRepository.findByPublishingStatus(PublishingStatus.PUBLISHED)
        ));
    }

    @GetMapping("/countries")
    @Operation(summary = "List active GCC countries")
    public ResponseEntity<ApiResponse<List<Country>>> listCountries() {
        return ResponseEntity.ok(ApiResponse.success(countryRepository.findByIsGccTrueAndIsActiveTrueOrderByCodeAsc()));
    }

    @GetMapping("/countries/{code}/businesses")
    @Operation(summary = "List published businesses operating in a GCC country")
    public ResponseEntity<ApiResponse<List<BusinessDivision>>> getBusinessesByCountry(@PathVariable String code) {
        List<UUID> bizIds = locationRepository
            .findByCountryCodeAndPublishingStatus(code.toUpperCase(), PublishingStatus.PUBLISHED)
            .stream()
            .map(BusinessLocation::getBusinessId)
            .distinct()
            .toList();
        if (bizIds.isEmpty()) {
            return ResponseEntity.ok(ApiResponse.success(List.of()));
        }
        return ResponseEntity.ok(ApiResponse.success(
            businessRepository.findByIdInAndPublishingStatus(bizIds, PublishingStatus.PUBLISHED)
        ));
    }

    @GetMapping("/search")
    @Operation(summary = "Unified public search across businesses, brands, news, pages, and careers")
    public ResponseEntity<ApiResponse<Map<String, Object>>> search(@RequestParam(defaultValue = "") String q) {
        String term = q.trim().toLowerCase();
        if (term.isEmpty()) {
            return ResponseEntity.ok(ApiResponse.success(Map.of(
                "businesses", List.of(),
                "brands", List.of(),
                "news", List.of(),
                "pages", List.of(),
                "careers", List.of()
            )));
        }
        var businesses = businessRepository.findByPublishingStatusOrderByDisplayOrderAsc(PublishingStatus.PUBLISHED)
            .stream().filter(b -> containsTerm(term, b.getNameEn(), b.getNameAr(), b.getTaglineEn(), b.getSlug())).toList();
        var brands = brandRepository.findByPublishingStatusOrderByDisplayOrderAsc(PublishingStatus.PUBLISHED)
            .stream().filter(b -> containsTerm(term, b.getNameEn(), b.getNameAr(), b.getShortDescEn(), b.getSlug())).toList();
        var news = newsRepository.findByPublishingStatusOrderByPublishedAtDesc(PublishingStatus.PUBLISHED, Pageable.ofSize(50))
            .getContent().stream().filter(n -> containsTerm(term, n.getTitleEn(), n.getTitleAr(), n.getSummaryEn(), n.getSlug())).toList();
        var careers = vacancyRepository.findByPublishingStatusOrderByPublishedAtDesc(PublishingStatus.PUBLISHED)
            .stream().filter(c -> containsTerm(term, c.getTitleEn(), c.getTitleAr(), c.getDepartment(), c.getSlug())).toList();

        return ResponseEntity.ok(ApiResponse.success(Map.of(
            "businesses", businesses,
            "brands", brands,
            "news", news,
            "careers", careers
        )));
    }

    private boolean containsTerm(String term, String... fields) {
        for (String f : fields) {
            if (f != null && f.toLowerCase().contains(term)) return true;
        }
        return false;
    }

    @PostMapping("/enquiries")
    @Operation(summary = "Submit a corporate or business enquiry")
    public ResponseEntity<ApiResponse<Map<String, Object>>> submitEnquiry(@Valid @RequestBody EnquirySubmissionRequest req) {
        ContactEnquiry enquiry = new ContactEnquiry();
        enquiry.setReferenceNumber("ENQ-" + System.currentTimeMillis());
        enquiry.setName(req.name());
        enquiry.setCompany(req.company());
        enquiry.setEmail(req.email());
        enquiry.setPhone(req.phone());
        enquiry.setCountryCode(req.countryCode());
        enquiry.setEnquiryType(req.enquiryType());
        enquiry.setBusinessId(req.businessId());
        enquiry.setSubject(req.subject());
        enquiry.setMessage(req.message());
        enquiry.setConsentGiven(Boolean.TRUE.equals(req.consentGiven()));

        ContactEnquiry saved = enquiryRepository.save(enquiry);
        log.info("Stored enquiry {} of type {}", saved.getReferenceNumber(), saved.getEnquiryType());

        return ResponseEntity.ok(ApiResponse.success(Map.of(
            "referenceNumber", saved.getReferenceNumber(),
            "status", saved.getStatus()
        )));
    }

    public record JobApplicationRequest(
        @NotBlank String applicantName,
        @NotBlank @Email String applicantEmail,
        String phone,
        String countryCode,
        String coverLetter,
        String cvFileUrl,
        String cvFileName,
        @NotNull Boolean consentGiven
    ) {}

    public record EnquirySubmissionRequest(
        @NotBlank String name,
        String company,
        @NotBlank @Email String email,
        String phone,
        String countryCode,
        @NotBlank String enquiryType,
        UUID businessId,
        @NotBlank String subject,
        @NotBlank String message,
        @NotNull Boolean consentGiven
    ) {}
}
