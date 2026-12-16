package com.retail.platform.config;

import com.retail.platform.identity.KeycloakRoleMapping;
import com.retail.platform.identity.KeycloakRoleMappingRepository;
import com.retail.platform.identity.Permission;
import com.retail.platform.identity.PermissionRepository;
import com.retail.platform.identity.Role;
import com.retail.platform.identity.RolePermission;
import com.retail.platform.identity.RolePermissionRepository;
import com.retail.platform.identity.RoleRepository;
import com.retail.platform.identity.User;
import com.retail.platform.identity.UserRepository;
import com.retail.platform.identity.UserRole;
import com.retail.platform.identity.UserRoleRepository;
import com.retail.platform.identity.UserStoreAssignment;
import com.retail.platform.identity.UserStoreAssignmentRepository;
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
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Idempotent development bootstrap that provisions the minimum tenant, store,
 * role, permission, and Native IAM admin data required for local login and E2E tests.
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
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserStoreAssignmentRepository userStoreAssignmentRepository;
    private final KeycloakRoleMappingRepository keycloakRoleMappingRepository;
    private final PasswordEncoder passwordEncoder;
    private final PlatformTransactionManager transactionManager;

    @Value("${app.bootstrap.admin-username:${app.auth.dev-fallback.username:admin}}")
    private String bootstrapAdminUsername;

    @Value("${app.bootstrap.admin-password:${app.auth.dev-fallback.password:admin}}")
    private String bootstrapAdminPassword;

    @Override
    public void run(ApplicationArguments args) {
        TenantContext.setBootstrapMode(true);
        try {
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> runBootstrap());
        } finally {
            TenantContext.clear();
        }
    }

    private void runBootstrap() {
        Tenant tenant = tenantRepository.findByCode("default").orElseGet(() -> {
            Tenant created = new Tenant();
            created.setCode("default");
            created.setName("Default Tenant");
            created.setStatus("ACTIVE");
            return tenantRepository.save(created);
        });

        TenantContext.setCurrentTenantId(tenant.getId().toString());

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

        Store primaryStore = upsertStore(tenant, legalEntity, region, "DXB-MALL-01", "Dubai Mall Store");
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
        Role analyst = upsertRole(tenant, "ANALYST", "Analyst");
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
        upsertMapping(tenant, "ANALYST", analyst, AuthorizationService.ScopeType.TENANT);
        upsertMapping(tenant, "VIEWER", viewer, AuthorizationService.ScopeType.TENANT);

        seedRolePermissions(superAdmin, tenantAdmin, storeManager, analyst, viewer);
        seedLocalAdminUser(tenant, primaryStore, superAdmin, tenantAdmin);

        log.info("Development bootstrap completed (tenant={}, stores=2, roles=12)", tenant.getCode());
    }

    private void seedRolePermissions(Role superAdmin, Role tenantAdmin, Role storeManager, Role analyst, Role viewer) {
        List<Permission> allPermissions = permissionRepository.findAll();
        if (allPermissions.isEmpty()) {
            return;
        }

        grantMissingPermissions(superAdmin, AuthorizationService.ScopeType.PLATFORM, allPermissions);
        grantMissingPermissions(tenantAdmin, AuthorizationService.ScopeType.TENANT,
            allPermissions.stream().filter(p -> !"platform:admin".equals(p.getCode())).toList());

        List<Permission> storeOpsPerms = allPermissions.stream()
            .filter(p -> p.getCode().startsWith("stores:") || p.getCode().startsWith("pos:")
                || p.getCode().startsWith("inventory:") || p.getCode().startsWith("orders:")
                || p.getCode().startsWith("customers:") || p.getCode().equals("analytics:read"))
            .toList();
        grantMissingPermissions(storeManager, AuthorizationService.ScopeType.TENANT, storeOpsPerms);

        List<Permission> analystPerms = allPermissions.stream()
            .filter(p -> p.getAction().equals("read") || p.getAction().equals("view"))
            .toList();
        grantMissingPermissions(analyst, AuthorizationService.ScopeType.TENANT, analystPerms);

        List<Permission> viewerPerms = allPermissions.stream()
            .filter(p -> p.getCode().equals("stores:read") || p.getCode().equals("products:read"))
            .toList();
        grantMissingPermissions(viewer, AuthorizationService.ScopeType.TENANT, viewerPerms);
    }

    private void grantMissingPermissions(Role role, AuthorizationService.ScopeType scopeType, List<Permission> permissions) {
        Set<String> existingCodes = rolePermissionRepository.findByRoleId(role.getId()).stream()
            .map(rp -> rp.getPermission().getCode())
            .collect(Collectors.toSet());

        for (Permission permission : permissions) {
            if (existingCodes.contains(permission.getCode())) {
                continue;
            }
            RolePermission rp = new RolePermission();
            rp.setRole(role);
            rp.setPermission(permission);
            rp.setScopeType(scopeType);
            rolePermissionRepository.save(rp);
        }
    }

    private void seedLocalAdminUser(Tenant tenant, Store primaryStore, Role superAdmin, Role tenantAdmin) {
        if (bootstrapAdminPassword == null || bootstrapAdminPassword.isBlank()) {
            return;
        }

        User admin = userRepository.findByUsername(bootstrapAdminUsername)
            .orElseGet(() -> {
                User u = new User();
                u.setTenant(tenant);
                u.setExternalId("native-" + bootstrapAdminUsername);
                u.setUsername(bootstrapAdminUsername);
                u.setEmail(bootstrapAdminUsername + "@retail-platform.local");
                u.setFirstName("Platform");
                u.setLastName("Administrator");
                u.setStatus("ACTIVE");
                u.setPasswordHash(passwordEncoder.encode(bootstrapAdminPassword));
                return userRepository.save(u);
            });

        if (admin.getPasswordHash() == null || admin.getPasswordHash().isBlank()) {
            admin.setPasswordHash(passwordEncoder.encode(bootstrapAdminPassword));
            admin = userRepository.save(admin);
        }

        assignRoleIfMissing(admin, superAdmin, AuthorizationService.ScopeType.PLATFORM);
        assignRoleIfMissing(admin, tenantAdmin, AuthorizationService.ScopeType.TENANT);

        if (userStoreAssignmentRepository.findByUserIdAndStoreId(admin.getId(), primaryStore.getId()).isEmpty()) {
            UserStoreAssignment assignment = new UserStoreAssignment();
            assignment.setTenant(tenant);
            assignment.setStore(primaryStore);
            assignment.setUser(admin);
            assignment.setRoleCode("TENANT_ADMIN");
            assignment.setActive(true);
            assignment.setIsDefault(true);
            userStoreAssignmentRepository.save(assignment);
        }
    }

    private void assignRoleIfMissing(User user, Role role, AuthorizationService.ScopeType scopeType) {
        if (userRoleRepository.findByUserIdAndRoleIdAndScope(user.getId(), role.getId(), scopeType, null).isEmpty()) {
            UserRole userRole = new UserRole();
            userRole.setUser(user);
            userRole.setRole(role);
            userRole.setScopeType(scopeType);
            userRole.setActive(true);
            userRole.setAssignmentSource(UserRole.AssignmentSource.SYSTEM);
            userRoleRepository.save(userRole);
        }
    }

    private Store upsertStore(Tenant tenant, LegalEntity legalEntity, Region region, String code, String name) {
        return storeRepository.findByTenantIdAndCode(tenant.getId(), code).orElseGet(() -> {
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
            return storeRepository.save(store);
        });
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
