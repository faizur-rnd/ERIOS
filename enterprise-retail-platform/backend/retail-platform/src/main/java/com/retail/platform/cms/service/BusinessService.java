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
public class BusinessService {

    private final BusinessDivisionRepository businessRepository;
    private final BusinessCapabilityRepository capabilityRepository;
    private final BusinessServiceRepository serviceRepository;
    private final BusinessLocationRepository locationRepository;
    private final BusinessBrandRepository businessBrandRepository;
    private final PublishingService publishingService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public List<BusinessDivision> listForAdmin(Authentication auth) {
        if (isGlobalCmsUser(auth)) {
            return businessRepository.findAll();
        }
        UUID userId = parseUserId(auth);
        return userId != null ? businessRepository.findByAssignedManagerId(userId) : List.of();
    }

    public BusinessDivision getForAdmin(UUID id, Authentication auth) {
        BusinessDivision division = businessRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Business division not found: " + id));
        assertCanManage(division, auth);
        return division;
    }

    @Transactional
    public BusinessDivision create(BusinessDivision payload, Authentication auth) {
        payload.setPublishingStatus(PublishingStatus.DRAFT);
        if (!isGlobalCmsUser(auth)) {
            payload.setAssignedManagerId(parseUserId(auth));
        }
        BusinessDivision saved = businessRepository.save(payload);
        saveRevision(saved, "Created business division", auth);
        auditService.log(auth, "CREATE_BUSINESS", "BUSINESS_DIVISION", saved.getId(), Map.of("slug", saved.getSlug()));
        return saved;
    }

    @Transactional
    public BusinessDivision update(UUID id, BusinessDivision payload, Authentication auth) {
        BusinessDivision existing = getForAdmin(id, auth);
        existing.setSlug(payload.getSlug());
        existing.setCategoryId(payload.getCategoryId());
        existing.setNameEn(payload.getNameEn());
        existing.setNameAr(payload.getNameAr());
        existing.setTaglineEn(payload.getTaglineEn());
        existing.setTaglineAr(payload.getTaglineAr());
        existing.setIntroEn(payload.getIntroEn());
        existing.setIntroAr(payload.getIntroAr());
        existing.setOverviewEn(payload.getOverviewEn());
        existing.setOverviewAr(payload.getOverviewAr());
        existing.setLogoUrl(payload.getLogoUrl());
        existing.setBannerUrl(payload.getBannerUrl());
        existing.setContactEmail(payload.getContactEmail());
        existing.setContactPhone(payload.getContactPhone());
        existing.setWhatsappNumber(payload.getWhatsappNumber());
        existing.setSeoTitleEn(payload.getSeoTitleEn());
        existing.setSeoTitleAr(payload.getSeoTitleAr());
        existing.setSeoDescriptionEn(payload.getSeoDescriptionEn());
        existing.setSeoDescriptionAr(payload.getSeoDescriptionAr());
        if (payload.getDisplayOrder() != null) existing.setDisplayOrder(payload.getDisplayOrder());
        if (payload.getTranslationStatusAr() != null) existing.setTranslationStatusAr(payload.getTranslationStatusAr());
        if (isGlobalCmsUser(auth) && payload.getAssignedManagerId() != null) {
            existing.setAssignedManagerId(payload.getAssignedManagerId());
        }
        BusinessDivision saved = businessRepository.save(existing);
        saveRevision(saved, "Updated business division", auth);
        auditService.log(auth, "UPDATE_BUSINESS", "BUSINESS_DIVISION", saved.getId(), Map.of("slug", saved.getSlug()));
        return saved;
    }

    @Transactional
    public void delete(UUID id, Authentication auth) {
        BusinessDivision existing = businessRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Business division not found: " + id));
        businessRepository.delete(existing);
        auditService.log(auth, "DELETE_BUSINESS", "BUSINESS_DIVISION", id, Map.of("slug", existing.getSlug()));
    }

    @Transactional
    public BusinessDivision transitionStatus(UUID id, PublishingStatus target, Instant scheduledAt, String comment, Authentication auth) {
        BusinessDivision division = businessRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Business division not found: " + id));
        PublishingStatus from = division.getPublishingStatus();
        publishingService.validateTransition(from, target, auth);
        division.setPublishingStatus(target);
        if (target == PublishingStatus.PUBLISHED) {
            division.setPublishedAt(Instant.now());
        } else if (target == PublishingStatus.SCHEDULED) {
            if (scheduledAt == null || !scheduledAt.isAfter(Instant.now())) {
                throw new IllegalArgumentException("scheduledAt must be a future timestamp");
            }
            division.setScheduledAt(scheduledAt);
        }
        BusinessDivision saved = businessRepository.save(division);
        publishingService.recordTransition("BUSINESS_DIVISION", saved.getId(), from, target, comment, auth);
        saveRevision(saved, "Transition to " + target, auth);
        return saved;
    }

    public List<BusinessCapability> listCapabilities(UUID businessId) {
        return capabilityRepository.findByBusinessIdOrderByDisplayOrderAsc(businessId);
    }

    @Transactional
    public BusinessCapability addCapability(UUID businessId, BusinessCapability capability, Authentication auth) {
        getForAdmin(businessId, auth);
        capability.setBusinessId(businessId);
        return capabilityRepository.save(capability);
    }

    @Transactional
    public void deleteCapability(UUID businessId, UUID capabilityId, Authentication auth) {
        getForAdmin(businessId, auth);
        capabilityRepository.deleteById(capabilityId);
    }

    public List<BusinessServiceEntity> listServices(UUID businessId) {
        return serviceRepository.findByBusinessIdOrderByDisplayOrderAsc(businessId);
    }

    @Transactional
    public BusinessServiceEntity addService(UUID businessId, BusinessServiceEntity service, Authentication auth) {
        getForAdmin(businessId, auth);
        service.setBusinessId(businessId);
        return serviceRepository.save(service);
    }

    @Transactional
    public void deleteService(UUID businessId, UUID serviceId, Authentication auth) {
        getForAdmin(businessId, auth);
        serviceRepository.deleteById(serviceId);
    }

    public List<BusinessLocation> listLocations(UUID businessId) {
        return locationRepository.findByBusinessId(businessId);
    }

    @Transactional
    public BusinessLocation addLocation(UUID businessId, BusinessLocation location, Authentication auth) {
        getForAdmin(businessId, auth);
        location.setBusinessId(businessId);
        return locationRepository.save(location);
    }

    @Transactional
    public void deleteLocation(UUID businessId, UUID locationId, Authentication auth) {
        getForAdmin(businessId, auth);
        locationRepository.deleteById(locationId);
    }

    @Transactional
    public List<BusinessBrand> setBrands(UUID businessId, List<UUID> brandIds, String relationshipType, Authentication auth) {
        getForAdmin(businessId, auth);
        businessBrandRepository.deleteByBusinessId(businessId);
        List<BusinessBrand> links = new ArrayList<>();
        int order = 0;
        for (UUID brandId : brandIds) {
            BusinessBrand link = new BusinessBrand();
            link.setBusinessId(businessId);
            link.setBrandId(brandId);
            link.setRelationshipType(relationshipType != null ? relationshipType : "OWNED");
            link.setDisplayOrder(order++);
            links.add(businessBrandRepository.save(link));
        }
        auditService.log(auth, "SET_BUSINESS_BRANDS", "BUSINESS_DIVISION", businessId, Map.of("brandCount", brandIds.size()));
        return links;
    }

    private void assertCanManage(BusinessDivision division, Authentication auth) {
        if (isGlobalCmsUser(auth)) return;
        UUID userId = parseUserId(auth);
        if (userId == null || !userId.equals(division.getAssignedManagerId())) {
            throw new AccessDeniedException("Not authorized to manage this business division");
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
    private void saveRevision(BusinessDivision division, String note, Authentication auth) {
        Map<String, Object> snapshot = objectMapper.convertValue(division, Map.class);
        publishingService.createRevision("BUSINESS_DIVISION", division.getId(), snapshot, note, auth);
    }
}
