package com.retail.platform.config;

import com.retail.platform.identity.KeycloakRoleMapping;
import com.retail.platform.identity.KeycloakRoleMappingRepository;
import com.retail.platform.identity.Role;
import com.retail.platform.identity.RoleRepository;
import com.retail.platform.organization.Country;
import com.retail.platform.organization.CountryRepository;
import com.retail.platform.organization.LegalEntity;
import com.retail.platform.organization.LegalEntityRepository;
import com.retail.platform.organization.Region;
import com.retail.platform.organization.RegionRepository;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.stores.Store;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Idempotent development bootstrap that provisions the minimum tenant, store,
 * role, and Keycloak role-mapping data required for local login and E2E tests.
 *
 * <p>Disabled by default. Enable only for local/dev profiles via
 * {@code app.bootstrap.enabled=true}. Never enable in production.</p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.bootstrap.enabled", havingValue = "true")
public class DevDataBootstrap implements ApplicationRunner {

    private final TenantRepository tenantRepository;
    private final CountryRepository countryRepository;
    private final LegalEntityRepository legalEntityRepository;
    private final RegionRepository regionRepository;
    private final StoreRepository storeRepository;
    private final RoleRepository roleRepository;
    private final KeycloakRoleMappingRepository keycloakRoleMappingRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Tenant tenant = tenantRepository.findByCode("default").orElseGet(() -> {
            Tenant created = new Tenant();
            created.setCode("default");
            created.setName("Default Tenant");
            created.setStatus("ACTIVE");
            return tenantRepository.save(created);
        });

        Country country = countryRepository.findByTenantIdAndCode(tenant.getId(), "AE").orElseGet(() -> {
            Country created = new Country();
            created.setTenant(tenant);
            created.setCode("AE");
            created.setName("United Arab Emirates");
            created.setCurrencyCode("AED");
            created.setLanguageCode("en");
            created.setTimezone("Asia/Dubai");
            created.setIsActive(true);
            return countryRepository.save(created);
        });

        LegalEntity legalEntity = legalEntityRepository.findByTenantIdAndCode(tenant.getId(), "DXB-RETAIL").orElseGet(() -> {
            LegalEntity created = new LegalEntity();
            created.setTenant(tenant);
            created.setCountry(country);
            created.setCode("DXB-RETAIL");
            created.setLegalName("Dubai Retail LLC");
            created.setIsActive(true);
            return legalEntityRepository.save(created);
        });

        Region region = regionRepository.findByTenantIdAndCode(tenant.getId(), "DXB").orElseGet(() -> {
            Region created = new Region();
            created.setTenant(tenant);
            created.setCountry(country);
            created.setLegalEntity(legalEntity);
            created.setCode("DXB");
            created.setName("Dubai");
            created.setTimezone("Asia/Dubai");
            created.setCurrency("AED");
            created.setIsActive(true);
            return regionRepository.save(created);
        });

        upsertStore(tenant, legalEntity, region, "DXB-MALL-01", "Dubai Mall Store");
        upsertStore(tenant, legalEntity, region, "DXB-MOE-02", "Mall of the Emirates Store");

        Role superAdmin = upsertRole(tenant, "PLATFORM_SUPER_ADMIN", "Platform Super Administrator");
        Role tenantAdmin = upsertRole(tenant, "TENANT_ADMIN", "Tenant Administrator");
        Role cmsAdmin = upsertRole(tenant, "CMS_ADMIN", "CMS Administrator");
        Role cmsEditor = upsertRole(tenant, "CMS_EDITOR", "CMS Editor");
        Role cmsPublisher = upsertRole(tenant, "CMS_PUBLISHER", "CMS Publisher");
        Role cmsReviewer = upsertRole(tenant, "CMS_REVIEWER", "CMS Reviewer");
        Role cmsViewer = upsertRole(tenant, "CMS_VIEWER", "CMS Viewer");
        Role storeManager = upsertRole(tenant, "STORE_MANAGER", "Store Manager");
        Role businessManager = upsertRole(tenant, "BUSINESS_MANAGER", "Business Manager");
        Role brandManager = upsertRole(tenant, "BRAND_MANAGER", "Brand Manager");
        Role viewer = upsertRole(tenant, "VIEWER", "Viewer");

        upsertMapping(tenant, "PLATFORM_SUPER_ADMIN", superAdmin, AuthorizationService.ScopeType.PLATFORM);
        upsertMapping(tenant, "TENANT_ADMIN", tenantAdmin, AuthorizationService.ScopeType.TENANT);
        upsertMapping(tenant, "CMS_ADMIN", cmsAdmin, AuthorizationService.ScopeType.TENANT);
        upsertMapping(tenant, "CMS_EDITOR", cmsEditor, AuthorizationService.ScopeType.TENANT);
        upsertMapping(tenant, "CMS_PUBLISHER", cmsPublisher, AuthorizationService.ScopeType.TENANT);
        upsertMapping(tenant, "CMS_REVIEWER", cmsReviewer, AuthorizationService.ScopeType.TENANT);
        upsertMapping(tenant, "CMS_VIEWER", cmsViewer, AuthorizationService.ScopeType.TENANT);
        upsertMapping(tenant, "STORE_MANAGER", storeManager, AuthorizationService.ScopeType.TENANT);
        upsertMapping(tenant, "BUSINESS_MANAGER", businessManager, AuthorizationService.ScopeType.TENANT);
        upsertMapping(tenant, "BRAND_MANAGER", brandManager, AuthorizationService.ScopeType.TENANT);
        upsertMapping(tenant, "VIEWER", viewer, AuthorizationService.ScopeType.TENANT);

        log.info("Development bootstrap completed (tenant={}, stores=2, roles=11)", tenant.getCode());
    }

    private void upsertStore(Tenant tenant, LegalEntity legalEntity, Region region, String code, String name) {
        if (storeRepository.existsByTenantIdAndCode(tenant.getId(), code)) {
            return;
        }
        Store store = new Store();
        store.setTenant(tenant);
        store.setLegalEntity(legalEntity);
        store.setRegion(region);
        store.setCode(code);
        store.setName(name);
        store.setStoreType(Store.StoreType.PHYSICAL);
        store.setStatus(Store.StoreStatus.ACTIVE);
        store.setCountryCode("AE");
        store.setCity("Dubai");
        store.setCurrencyCode("AED");
        store.setTimezone("Asia/Dubai");
        storeRepository.save(store);
    }

    private Role upsertRole(Tenant tenant, String code, String name) {
        return roleRepository.findByTenantIdAndCode(tenant.getId(), code).orElseGet(() -> {
            Role role = new Role();
            role.setTenant(tenant);
            role.setCode(code);
            role.setName(name);
            role.setIsSystem(true);
            return roleRepository.save(role);
        });
    }

    private void upsertMapping(Tenant tenant, String keycloakRole, Role localRole,
                               AuthorizationService.ScopeType scopeType) {
        keycloakRoleMappingRepository.findByTenantAndKeycloakRole(tenant.getId(), keycloakRole, null)
            .orElseGet(() -> {
                KeycloakRoleMapping mapping = new KeycloakRoleMapping();
                mapping.setTenant(tenant);
                mapping.setKeycloakRoleCode(keycloakRole);
                mapping.setKeycloakClientId(null);
                mapping.setLocalRole(localRole);
                mapping.setScopeType(scopeType);
                mapping.setActive(true);
                mapping.setPriority(100);
                return keycloakRoleMappingRepository.save(mapping);
            });
    }
}
