package com.retail.platform.corporate;

import com.retail.platform.cms.CareerVacancy;
import com.retail.platform.cms.CareerVacancyRepository;
import com.retail.platform.cms.ContactEnquiry;
import com.retail.platform.cms.ContactEnquiryRepository;
import com.retail.platform.cms.PublishingStatus;
import com.retail.platform.common.ApiResponse;
import com.retail.platform.common.PageResponse;
import com.retail.platform.organization.Country;
import com.retail.platform.organization.CountryRepository;
import com.retail.platform.organization.LegalEntity;
import com.retail.platform.organization.LegalEntityRepository;
import com.retail.platform.stores.Store;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Public API", description = "Public corporate website endpoints - no authentication required")
public class PublicController {

    private final TenantRepository tenantRepository;
    private final LegalEntityRepository legalEntityRepository;
    private final CountryRepository countryRepository;
    private final StoreRepository storeRepository;
    private final ContactEnquiryRepository contactEnquiryRepository;
    private final CareerVacancyRepository careerVacancyRepository;

    // ============================================================================
    // Tenant/Brand Information
    // ============================================================================

    @GetMapping("/tenants/{tenantCode}")
    @Operation(summary = "Get tenant by code", description = "Get public tenant/brand information")
    public ResponseEntity<ApiResponse<TenantDto>> getTenant(@PathVariable String tenantCode) {
        Tenant tenant = tenantRepository.findByCode(tenantCode).orElse(null);
        if (tenant == null || !"ACTIVE".equals(tenant.getStatus())) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ApiResponse.success(mapToTenantDto(tenant)));
    }

    @GetMapping("/tenants/{tenantCode}/legal-entities")
    @Operation(summary = "Get legal entities for tenant", description = "Get public legal entities for a tenant")
    public ResponseEntity<ApiResponse<List<LegalEntityDto>>> getTenantLegalEntities(@PathVariable String tenantCode) {
        Tenant tenant = tenantRepository.findByCode(tenantCode).orElse(null);
        if (tenant == null || !"ACTIVE".equals(tenant.getStatus())) {
            return ResponseEntity.notFound().build();
        }

        List<LegalEntity> entities = legalEntityRepository.findByTenantIdAndStatus(tenant.getId(), "ACTIVE");
        return ResponseEntity.ok(ApiResponse.success(entities.stream().map(this::mapToLegalEntityDto).toList()));
    }

    // ============================================================================
    // Store Locator
    // ============================================================================

    @GetMapping("/stores")
    @Operation(summary = "Find stores", description = "Public store locator with filters")
    public ResponseEntity<ApiResponse<PageResponse<StoreLocatorDto>>> findStores(
            @RequestParam(required = false) String tenantCode,
            @RequestParam(required = false) String countryCode,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String storeType,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestParam(required = false) Double radiusKm,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {

        UUID tenantId = null;
        if (tenantCode != null) {
            Tenant tenant = tenantRepository.findByCode(tenantCode).orElse(null);
            if (tenant != null) {
                tenantId = tenant.getId();
            }
        }

        Page<Store> stores = storeRepository.findPublicStores(tenantId, countryCode, city, storeType,
            latitude, longitude, radiusKm, search, pageable);

        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(stores.map(this::mapToStoreLocatorDto))));
    }

    @GetMapping("/stores/{storeId}")
    @Operation(summary = "Get store details", description = "Get public store details")
    public ResponseEntity<ApiResponse<StoreLocatorDto>> getStore(@PathVariable UUID storeId) {
        Store store = storeRepository.findById(storeId).orElse(null);
        if (store == null || !Store.StoreStatus.ACTIVE.equals(store.getStatus())) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ApiResponse.success(mapToStoreLocatorDto(store)));
    }

    // ============================================================================
    // Countries
    // ============================================================================

    @GetMapping("/countries")
    @Operation(summary = "List countries", description = "Get list of active countries")
    public ResponseEntity<ApiResponse<List<CountryDto>>> listCountries() {
        List<Country> countries = countryRepository.findByActiveTrue();
        return ResponseEntity.ok(ApiResponse.success(countries.stream().map(this::mapToCountryDto).toList()));
    }

    @GetMapping("/countries/{countryCode}")
    @Operation(summary = "Get country", description = "Get country details by ISO code")
    public ResponseEntity<ApiResponse<CountryDto>> getCountry(@PathVariable String countryCode) {
        Country country = countryRepository.findByCode(countryCode.toUpperCase()).orElse(null);
        if (country == null || !Boolean.TRUE.equals(country.getIsActive())) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ApiResponse.success(mapToCountryDto(country)));
    }

    // ============================================================================
    // Inquiry/Contact Form
    // ============================================================================

    @PostMapping("/inquiries")
    @Operation(summary = "Submit inquiry", description = "Submit a contact/inquiry form")
    public ResponseEntity<ApiResponse<InquiryResponseDto>> submitInquiry(@RequestBody @jakarta.validation.Valid InquiryRequest request) {
        ContactEnquiry enquiry = new ContactEnquiry();
        enquiry.setReferenceNumber("INQ-" + System.currentTimeMillis() + "-"
            + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        String fullName = (request.getFirstName() + " " + request.getLastName()).trim();
        enquiry.setName(fullName);
        enquiry.setEmail(request.getEmail());
        enquiry.setPhone(request.getPhone());
        enquiry.setEnquiryType(
            request.getInquiryType() == null || request.getInquiryType().isBlank()
                ? "GENERAL"
                : request.getInquiryType());
        enquiry.setSubject(request.getSubject());
        enquiry.setMessage(request.getMessage());
        enquiry.setConsentGiven(true);

        ContactEnquiry saved = contactEnquiryRepository.save(enquiry);
        log.info("Stored public inquiry {}", saved.getReferenceNumber());

        InquiryResponseDto response = InquiryResponseDto.builder()
            .referenceId(saved.getReferenceNumber())
            .status("RECEIVED")
            .message("Thank you for your inquiry. We will respond within 2 business days.")
            .build();

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // ============================================================================
    // Career Opportunities
    // ============================================================================

    @GetMapping("/careers")
    @Operation(summary = "List job openings", description = "Get public job openings")
    public ResponseEntity<ApiResponse<PageResponse<CareerDto>>> listCareers(
            @RequestParam(required = false) String tenantCode,
            @RequestParam(required = false) String countryCode,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String jobType,
            @PageableDefault(size = 20) Pageable pageable) {
        List<CareerVacancy> vacancies = careerVacancyRepository
            .findByPublishingStatusOrderByPublishedAtDesc(PublishingStatus.PUBLISHED);

        List<CareerDto> filtered = vacancies.stream()
            .filter(v -> countryCode == null || countryCode.isBlank()
                || countryCode.equalsIgnoreCase(v.getCountryCode()))
            .filter(v -> department == null || department.isBlank()
                || department.equalsIgnoreCase(v.getDepartment()))
            .filter(v -> jobType == null || jobType.isBlank()
                || jobType.equalsIgnoreCase(v.getEmploymentType()))
            .map(this::mapToCareerDto)
            .toList();

        int pageNumber = Math.max(pageable.getPageNumber(), 0);
        int pageSize = pageable.getPageSize() > 0 ? pageable.getPageSize() : 20;
        int fromIndex = Math.min(pageNumber * pageSize, filtered.size());
        int toIndex = Math.min(fromIndex + pageSize, filtered.size());
        List<CareerDto> content = filtered.subList(fromIndex, toIndex);
        int totalPages = pageSize == 0 ? 0 : (int) Math.ceil((double) filtered.size() / pageSize);

        PageResponse<CareerDto> response = PageResponse.<CareerDto>builder()
            .content(content)
            .page(pageNumber)
            .size(pageSize)
            .totalElements(filtered.size())
            .totalPages(totalPages)
            .first(pageNumber == 0)
            .last(toIndex >= filtered.size())
            .build();

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    private CareerDto mapToCareerDto(CareerVacancy vacancy) {
        return CareerDto.builder()
            .id(vacancy.getId())
            .title(vacancy.getTitleEn())
            .department(vacancy.getDepartment())
            .location(vacancy.getLocationEn())
            .jobType(vacancy.getEmploymentType())
            .description(vacancy.getDescriptionEn())
            .requirements(vacancy.getRequirementsEn())
            .postedAt(vacancy.getPublishedAt())
            .expiresAt(vacancy.getExpiresAt())
            .build();
    }

    // ============================================================================
    // DTOs
    // ============================================================================

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class TenantDto {
        private UUID id;
        private String code;
        private String name;
        private String displayName;
        private String description;
        private Map<String, Object> branding;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class LegalEntityDto {
        private UUID id;
        private String code;
        private String name;
        private String legalName;
        private String registrationNumber;
        private String vatNumber;
        private AddressDto address;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class CountryDto {
        private UUID id;
        private String code;
        private String name;
        private String currencyCode;
        private String locale;
        private String timezone;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class StoreLocatorDto {
        private UUID id;
        private String code;
        private String name;
        private String displayName;
        private String storeType;
        private AddressDto address;
        private String phone;
        private String email;
        private Map<String, Object> openingHours;
        private Double latitude;
        private Double longitude;
        private Double distanceKm;
        private List<String> features;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class AddressDto {
        private String line1;
        private String line2;
        private String city;
        private String stateProvince;
        private String postalCode;
        private String countryCode;
        private String formattedAddress;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class InquiryRequest {
        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(max = 100)
        private String firstName;

        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(max = 100)
        private String lastName;

        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Email
        @jakarta.validation.constraints.Size(max = 255)
        private String email;

        @jakarta.validation.constraints.Size(max = 50)
        private String phone;

        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(max = 200)
        private String subject;

        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(max = 5000)
        private String message;

        @jakarta.validation.constraints.Size(max = 50)
        private String tenantCode;

        @jakarta.validation.constraints.Size(max = 50)
        private String storeCode;

        @jakarta.validation.constraints.Size(max = 50)
        private String inquiryType; // GENERAL, SUPPORT, SALES, PARTNERSHIP, CAREERS, COMPLIANCE
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class InquiryResponseDto {
        private String referenceId;
        private String status;
        private String message;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class CareerDto {
        private UUID id;
        private String title;
        private String department;
        private String location;
        private String jobType; // FULL_TIME, PART_TIME, CONTRACT, INTERN
        private String description;
        private String requirements;
        private String tenantCode;
        private String tenantName;
        private java.time.Instant postedAt;
        private java.time.Instant expiresAt;
    }

    // ============================================================================
    // Mapping Helpers
    // ============================================================================

    private TenantDto mapToTenantDto(Tenant tenant) {
        return TenantDto.builder()
            .id(tenant.getId())
            .code(tenant.getCode())
            .name(tenant.getName())
            .displayName(tenant.getDisplayName())
            .description(tenant.getDescription())
            .branding(tenant.getBranding())
            .build();
    }

    private LegalEntityDto mapToLegalEntityDto(LegalEntity entity) {
        AddressDto address = null;
        if (entity.getAddressLine1() != null) {
            address = AddressDto.builder()
                .line1(entity.getAddressLine1())
                .line2(entity.getAddressLine2())
                .city(entity.getCity())
                .stateProvince(entity.getStateProvince())
                .postalCode(entity.getPostalCode())
                .countryCode(entity.getCountry() != null ? entity.getCountry().getCode() : null)
                .formattedAddress(formatAddress(entity))
                .build();
        }

        return LegalEntityDto.builder()
            .id(entity.getId())
            .code(entity.getCode())
            .name(entity.getLegalName())
            .legalName(entity.getLegalName())
            .registrationNumber(entity.getRegistrationNumber())
            .vatNumber(entity.getVatNumber())
            .address(address)
            .build();
    }

    private CountryDto mapToCountryDto(Country country) {
        return CountryDto.builder()
            .id(country.getId())
            .code(country.getCode())
            .name(country.getName())
            .currencyCode(country.getCurrencyCode())
            .locale(country.getLanguageCode())
            .timezone(country.getTimezone())
            .build();
    }

    private StoreLocatorDto mapToStoreLocatorDto(Store store) {
        AddressDto address = null;
        if (store.getAddressLine1() != null) {
            address = AddressDto.builder()
                .line1(store.getAddressLine1())
                .line2(store.getAddressLine2())
                .city(store.getCity())
                .stateProvince(store.getStateProvince())
                .postalCode(store.getPostalCode())
                .countryCode(store.getCountryCode())
                .formattedAddress(formatAddress(store))
                .build();
        }

        List<String> features = new java.util.ArrayList<>();
        if (store.getAiAssistantEnabled()) features.add("AI Assistant");
        if (store.getForecastingEnabled()) features.add("Demand Forecasting");
        if (store.getInventoryIntelligenceEnabled()) features.add("Smart Inventory");
        if (store.getStoreOpsEnabled()) features.add("Store Operations");

        return StoreLocatorDto.builder()
            .id(store.getId())
            .code(store.getCode())
            .name(store.getName())
            .displayName(store.getDisplayNameOrName())
            .storeType(store.getStoreType().name())
            .address(address)
            .phone(store.getPhone())
            .email(store.getEmail())
            .openingHours(store.getOpeningHours())
            .latitude(store.getLatitude() != null ? store.getLatitude().doubleValue() : null)
            .longitude(store.getLongitude() != null ? store.getLongitude().doubleValue() : null)
            .features(features)
            .build();
    }

    private String formatAddress(LegalEntity entity) {
        StringBuilder sb = new StringBuilder();
        if (entity.getAddressLine1() != null) sb.append(entity.getAddressLine1());
        if (entity.getAddressLine2() != null) { if (sb.length() > 0) sb.append(", "); sb.append(entity.getAddressLine2()); }
        if (entity.getCity() != null) { if (sb.length() > 0) sb.append(", "); sb.append(entity.getCity()); }
        if (entity.getStateProvince() != null) { if (sb.length() > 0) sb.append(", "); sb.append(entity.getStateProvince()); }
        if (entity.getPostalCode() != null) { if (sb.length() > 0) sb.append(" "); sb.append(entity.getPostalCode()); }
        if (entity.getCountry() != null && entity.getCountry().getCode() != null) { if (sb.length() > 0) sb.append(", "); sb.append(entity.getCountry().getCode()); }
        return sb.toString();
    }

    private String formatAddress(Store store) {
        StringBuilder sb = new StringBuilder();
        if (store.getAddressLine1() != null) sb.append(store.getAddressLine1());
        if (store.getAddressLine2() != null) { if (sb.length() > 0) sb.append(", "); sb.append(store.getAddressLine2()); }
        if (store.getCity() != null) { if (sb.length() > 0) sb.append(", "); sb.append(store.getCity()); }
        if (store.getStateProvince() != null) { if (sb.length() > 0) sb.append(", "); sb.append(store.getStateProvince()); }
        if (store.getPostalCode() != null) { if (sb.length() > 0) sb.append(" "); sb.append(store.getPostalCode()); }
        if (store.getCountryCode() != null) { if (sb.length() > 0) sb.append(", "); sb.append(store.getCountryCode()); }
        return sb.toString();
    }
}