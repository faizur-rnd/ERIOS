package com.retail.platform.tenancy;

import com.retail.platform.identity.*;
import com.retail.platform.organization.Country;
import com.retail.platform.organization.CountryRepository;
import com.retail.platform.organization.LegalEntity;
import com.retail.platform.organization.LegalEntityRepository;
import com.retail.platform.organization.Region;
import com.retail.platform.organization.RegionRepository;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.tenancy.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.UUID;

/**
 * Tenant onboarding service. Handles self-service tenant registration and
 * initial provisioning of default roles, permissions, and configuration.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TenantOnboardingService {

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserRoleRepository userRoleRepository;
    private final CountryRepository countryRepository;
    private final LegalEntityRepository legalEntityRepository;
    private final RegionRepository regionRepository;
    private final AuthorizationService authorizationService;

    @Transactional
    public OnboardingResponse onboardTenant(OnboardingRequest request) {
        // Check if tenant code already exists
        if (tenantRepository.existsByCode(request.getTenantCode())) {
            throw new IllegalArgumentException("Tenant with code " + request.getTenantCode() + " already exists");
        }

        // Create tenant with defaults
        Tenant tenant = new Tenant();
        tenant.setCode(request.getTenantCode());
        tenant.setName(request.getTenantName());
        tenant.setDisplayName(request.getTenantDisplayName());
        tenant.setDescription(request.getDescription());
        tenant.setStatus("PENDING"); // Will be activated after setup

        // Set default settings based on requested features
        Map<String, Object> settings = buildDefaultSettings(request.getEnabledFeatures());
        tenant.setSettings(settings);

        // Set default branding
        Map<String, Object> branding = buildDefaultBranding(request.getBranding());
        tenant.setBranding(branding);

        tenant = tenantRepository.save(tenant);

        // Create default roles and permissions for the tenant
        provisionDefaultRolesAndPermissions(tenant);

        // Create default country if provided
        if (request.getDefaultCountry() != null) {
            createDefaultCountry(tenant, request.getDefaultCountry());
        }

        // Create default legal entity if provided
        if (request.getDefaultLegalEntity() != null) {
            createDefaultLegalEntity(tenant, request.getDefaultLegalEntity());
        }

        // Activate tenant
        tenant.setStatus("ACTIVE");
        tenant = tenantRepository.save(tenant);

        log.info("Successfully onboarded tenant: {} ({})", tenant.getName(), tenant.getCode());

        return new OnboardingResponse(
            tenant.getId(),
            tenant.getCode(),
            tenant.getName(),
            tenant.getStatus(),
            "Tenant onboarded successfully. Default roles and permissions provisioned."
        );
    }

    private Map<String, Object> buildDefaultSettings(Set<String> enabledFeatures) {
        Map<String, Object> settings = new HashMap<>();

        // AI Assistant
        settings.put("ai_assistant_enabled", enabledFeatures.contains("ai_assistant"));
        settings.put("ai_assistant_model", "gpt-4");
        settings.put("ai_assistant_temperature", 0.7);
        settings.put("ai_assistant_max_tokens", 2000);

        // Knowledge Hub
        settings.put("knowledge_hub_enabled", enabledFeatures.contains("knowledge_hub"));
        settings.put("knowledge_embedding_model", "text-embedding-3-large");
        settings.put("knowledge_chunk_size", 1000);
        settings.put("knowledge_chunk_overlap", 200);
        settings.put("knowledge_similarity_threshold", 0.75);
        settings.put("knowledge_max_results", 10);

        // Demand Forecasting
        settings.put("forecasting_enabled", enabledFeatures.contains("forecasting"));
        settings.put("forecasting_model", "prophet");
        settings.put("forecasting_horizon_days", 30);
        settings.put("forecasting_frequency", "daily");
        settings.put("forecasting_seasonality_mode", "multiplicative");
        settings.put("forecasting_confidence_interval", 0.95);
        settings.put("forecasting_auto_retrain", true);
        settings.put("forecasting_retrain_frequency_days", 7);

        // Inventory Intelligence
        settings.put("inventory_intelligence_enabled", enabledFeatures.contains("inventory_intelligence"));
        settings.put("inventory_reorder_point_method", "ml");
        settings.put("inventory_safety_stock_method", "ml");
        settings.put("inventory_transfer_optimization", true);
        settings.put("inventory_cross_store_balancing", false);

        // Procurement Intelligence
        settings.put("procurement_intelligence_enabled", enabledFeatures.contains("procurement_intelligence"));
        settings.put("procurement_auto_po_generation", false);
        settings.put("procurement_supplier_risk_scoring", true);
        settings.put("procurement_price_optimization", true);
        settings.put("procurement_lead_time_prediction", true);

        // Executive Intelligence
        settings.put("executive_intelligence_enabled", enabledFeatures.contains("executive_intelligence"));
        settings.put("executive_kpi_refresh_interval_minutes", 60);
        settings.put("executive_anomaly_detection", true);
        settings.put("executive_alert_threshold", 2.0);

        // Store Operations
        settings.put("store_ops_enabled", enabledFeatures.contains("store_ops"));
        settings.put("store_ops_task_auto_assignment", true);
        settings.put("store_ops_shift_optimization", false);
        settings.put("store_ops_ai_scheduling", false);

        // AI Agents
        settings.put("ai_agents_enabled", enabledFeatures.contains("ai_agents"));
        settings.put("ai_agents_autonomy_level", "supervised");
        settings.put("ai_agents_max_concurrent", 5);
        settings.put("ai_agents_approval_required", true);

        // Integrations
        settings.put("integrations_enabled", enabledFeatures.contains("integrations"));
        settings.put("integrations_erp_enabled", false);
        settings.put("integrations_pos_enabled", false);
        settings.put("integrations_ecommerce_enabled", false);
        settings.put("integrations_wms_enabled", false);
        settings.put("integrations_sync_frequency_minutes", 30);

        // Audit & Compliance
        settings.put("audit_retention_years", 7);
        settings.put("audit_real_time_alerts", true);
        settings.put("audit_sensitive_data_detection", true);
        settings.put("audit_gdpr_compliance", true);
        settings.put("audit_sox_compliance", false);
        settings.put("audit_pci_compliance", false);

        return settings;
    }

    private Map<String, Object> buildDefaultBranding(Map<String, Object> customBranding) {
        Map<String, Object> branding = new HashMap<>();
        branding.put("primary_color", "#1E40AF");
        branding.put("secondary_color", "#64748B");
        branding.put("accent_color", "#F59E0B");
        branding.put("logo_url", "");
        branding.put("favicon_url", "");
        branding.put("company_name", "");
        branding.put("tagline", "");

        if (customBranding != null) {
            branding.putAll(customBranding);
        }
        return branding;
    }

    private void provisionDefaultRolesAndPermissions(Tenant tenant) {
        UUID tenantId = tenant.getId();

        // Create default roles
        Map<String, Role> roleMap = new HashMap<>();

        String[] roleCodes = {"TENANT_ADMIN", "STORE_MANAGER", "REGIONAL_MANAGER", "COUNTRY_MANAGER",
            "INVENTORY_MANAGER", "PROCUREMENT_MANAGER", "FINANCE_MANAGER", "ANALYST", "VIEWER"};

        for (String code : roleCodes) {
            Role role = new Role();
            role.setTenant(tenant);
            role.setCode(code);
            role.setName(formatRoleName(code));
            role.setDescription("Default " + formatRoleName(code) + " role");
            role.setIsSystem(true);
            role = roleRepository.save(role);
            roleMap.put(code, role);
        }

        // Assign permissions to roles based on role type
        assignPermissionsToRoles(tenantId, roleMap);

        // Create default admin user role assignment for the tenant owner
        // This will be linked when the first user logs in via Keycloak sync
    }

    private void assignPermissionsToRoles(UUID tenantId, Map<String, Role> roleMap) {
        // Get all permissions
        List<Permission> allPermissions = permissionRepository.findAll();
        Map<String, Permission> permMap = new HashMap<>();
        for (Permission p : allPermissions) {
            permMap.put(p.getCode(), p);
        }

        // Define permission sets for each role
        Map<String, List<String>> rolePermissions = Map.of(
            "TENANT_ADMIN", Arrays.asList(
                "tenants:read", "tenants:write",
                "users:read", "users:write",
                "stores:read", "stores:write",
                "products:read", "products:write",
                "inventory:read", "inventory:write",
                "procurement:read", "procurement:write",
                "suppliers:read", "suppliers:write",
                "analytics:read", "analytics:write",
                "ai:read", "ai:write",
                "documents:read", "documents:write",
                "workflows:read", "workflows:write",
                "admin:read", "admin:write",
                "ai_assistant:admin", "knowledge:admin", "forecasting:admin",
                "inventory:intelligence:admin", "procurement:intelligence:admin",
                "executive:configure", "store_ops:admin", "agents:admin",
                "integrations:admin", "audit:admin"
            ),
            "STORE_MANAGER", Arrays.asList(
                "stores:read", "stores:write",
                "products:read",
                "inventory:read", "inventory:write",
                "analytics:read",
                "store_ops:view", "store_ops:manage_tasks", "store_ops:manage_shifts"
            ),
            "REGIONAL_MANAGER", Arrays.asList(
                "stores:read",
                "products:read",
                "inventory:read",
                "analytics:read",
                "store_ops:view"
            ),
            "COUNTRY_MANAGER", Arrays.asList(
                "stores:read",
                "products:read",
                "inventory:read",
                "analytics:read",
                "procurement:read"
            ),
            "INVENTORY_MANAGER", Arrays.asList(
                "products:read", "products:write",
                "inventory:read", "inventory:write",
                "analytics:read",
                "inventory:intelligence:view", "inventory:intelligence:adjust", "inventory:intelligence:transfer"
            ),
            "PROCUREMENT_MANAGER", Arrays.asList(
                "suppliers:read", "suppliers:write",
                "procurement:read", "procurement:write",
                "analytics:read",
                "procurement:intelligence:view", "procurement:intelligence:create_po", "procurement:intelligence:approve_po"
            ),
            "FINANCE_MANAGER", Arrays.asList(
                "analytics:read", "analytics:write",
                "procurement:read",
                "inventory:read"
            ),
            "ANALYST", Arrays.asList(
                "analytics:read",
                "products:read",
                "inventory:read",
                "procurement:read"
            ),
            "VIEWER", Arrays.asList(
                "stores:read",
                "products:read",
                "inventory:read",
                "analytics:read"
            )
        );

        // Assign permissions to roles with TENANT scope
        for (Map.Entry<String, List<String>> entry : rolePermissions.entrySet()) {
            Role role = roleMap.get(entry.getKey());
            if (role == null) continue;

            for (String permCode : entry.getValue()) {
                Permission permission = permMap.get(permCode);
                if (permission == null) continue;

                RolePermission rp = new RolePermission();
                rp.setRole(role);
                rp.setPermission(permission);
                rp.setScopeType(AuthorizationService.ScopeType.TENANT);
                rp.setScopeId(null);
                rolePermissionRepository.save(rp);
            }
        }
    }

    private String formatRoleName(String code) {
        return Arrays.stream(code.split("_"))
            .map(s -> s.charAt(0) + s.substring(1).toLowerCase())
            .reduce((a, b) -> a + " " + b)
            .orElse(code);
    }

    private void createDefaultCountry(Tenant tenant, OnboardingRequest.CountryInfo countryInfo) {
        Country country = new Country();
        country.setTenant(tenant);
        country.setCode(countryInfo.getCode());
        country.setName(countryInfo.getName());
        country.setNativeName(countryInfo.getNativeName());
        country.setCurrencyCode(countryInfo.getCurrencyCode());
        country.setCurrencySymbol(countryInfo.getCurrencySymbol());
        country.setLanguageCode(countryInfo.getLanguageCode());
        country.setTimezone(countryInfo.getTimezone());
        country.setIsActive(true);
        countryRepository.save(country);
    }

    private void createDefaultLegalEntity(Tenant tenant, OnboardingRequest.LegalEntityInfo leInfo) {
        LegalEntity le = new LegalEntity();
        le.setTenant(tenant);
        le.setCode(leInfo.getCode());
        le.setLegalName(leInfo.getLegalName());
        le.setTradeName(leInfo.getTradeName());
        le.setRegistrationNumber(leInfo.getRegistrationNumber());
        le.setTaxId(leInfo.getTaxId());
        le.setVatNumber(leInfo.getVatNumber());
        le.setAddressLine1(leInfo.getAddressLine1());
        le.setCity(leInfo.getCity());
        le.setStateProvince(leInfo.getStateProvince());
        le.setPostalCode(leInfo.getPostalCode());
        le.setPhone(leInfo.getPhone());
        le.setEmail(leInfo.getEmail());
        le.setIsActive(true);
        legalEntityRepository.save(le);
    }

    // ============================================================================
    // DTOs
    // ============================================================================

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class OnboardingRequest {
        private String tenantCode;
        private String tenantName;
        private String tenantDisplayName;
        private String description;
        private Set<String> enabledFeatures;
        private Map<String, Object> branding;
        private CountryInfo defaultCountry;
        private LegalEntityInfo defaultLegalEntity;

        @lombok.Data
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class CountryInfo {
            private String code;
            private String name;
            private String nativeName;
            private String currencyCode;
            private String currencySymbol;
            private String languageCode;
            private String timezone;
        }

        @lombok.Data
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class LegalEntityInfo {
            private String code;
            private String legalName;
            private String tradeName;
            private String registrationNumber;
            private String taxId;
            private String vatNumber;
            private String addressLine1;
            private String city;
            private String stateProvince;
            private String postalCode;
            private String phone;
            private String email;
        }
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class OnboardingResponse {
        private UUID tenantId;
        private String tenantCode;
        private String tenantName;
        private String status;
        private String message;
    }
}